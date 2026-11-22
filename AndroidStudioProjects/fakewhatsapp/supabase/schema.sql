-- WhatsApp 2 — schema para Supabase (PostgreSQL + Realtime)
-- 1) Crea un proyecto en https://supabase.com
-- 2) SQL Editor → pega este archivo → Run
-- 3) Authentication → Providers → Email (habilitado)
-- 4) Database → Publications → supabase_realtime → agrega la tabla mensajes
-- 5) Copia Project URL y anon key a local.properties:
--    SUPABASE_URL=https://xxxx.supabase.co
--    SUPABASE_ANON_KEY=eyJhbGciOi...

create extension if not exists "pgcrypto";

create table if not exists public.perfiles (
    id uuid primary key references auth.users (id) on delete cascade,
    correo text not null unique,
    nombre text not null default '',
    foto_url text,
    estado text not null default '',
    ultima_conexion timestamptz,
    escribiendo_conversacion_id uuid,
    creado_en timestamptz not null default now()
);

create table if not exists public.dispositivos (
    id uuid primary key default gen_random_uuid(),
    perfil_id uuid not null references public.perfiles (id) on delete cascade,
    token_jwt text,
    plataforma text not null default '',
    ultimo_acceso timestamptz not null default now(),
    activo boolean not null default true
);

create table if not exists public.conversaciones (
    id uuid primary key default gen_random_uuid(),
    tipo text not null default 'individual',
    titulo text,
    creado_en timestamptz not null default now(),
    actualizado_en timestamptz not null default now()
);

create table if not exists public.conversaciones_miembros (
    id uuid primary key default gen_random_uuid(),
    conversacion_id uuid not null references public.conversaciones (id) on delete cascade,
    perfil_id uuid not null references public.perfiles (id) on delete cascade,
    rol text not null default 'miembro',
    unido_en timestamptz not null default now(),
    unique (conversacion_id, perfil_id)
);

-- Tabla de mensajes (Realtime se suscribe aquí)
create table if not exists public.mensajes (
    id uuid primary key default gen_random_uuid(),
    conversacion_id uuid not null references public.conversaciones (id) on delete cascade,
    emisor_id uuid not null references public.perfiles (id) on delete cascade,
    contenido text not null,
    tipo text not null default 'texto',
    -- enviado | recibido | leido
    estado text not null default 'enviado'
        check (estado in ('enviado', 'recibido', 'leido')),
    enviado_en timestamptz not null default now(),
    reaccion text not null default '',
    eliminado boolean not null default false
);

create index if not exists idx_mensajes_conversacion on public.mensajes (conversacion_id, enviado_en);
create index if not exists idx_miembros_perfil on public.conversaciones_miembros (perfil_id);
create index if not exists idx_dispositivos_perfil on public.dispositivos (perfil_id);

alter table public.perfiles
    add constraint perfiles_escribiendo_fk
    foreign key (escribiendo_conversacion_id)
    references public.conversaciones (id)
    on delete set null;

-- Perfil automático al registrarse
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    insert into public.perfiles (id, correo, nombre, estado, creado_en)
    values (
        new.id,
        lower(new.email),
        coalesce(new.raw_user_meta_data->>'nombre', ''),
        '',
        now()
    )
    on conflict (id) do nothing;
    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

-- ¿El usuario es miembro de la conversación?
create or replace function public.es_miembro(conv uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1
        from public.conversaciones_miembros m
        where m.conversacion_id = conv
          and m.perfil_id = auth.uid()
    );
$$;

alter table public.perfiles enable row level security;
alter table public.dispositivos enable row level security;
alter table public.conversaciones enable row level security;
alter table public.conversaciones_miembros enable row level security;
alter table public.mensajes enable row level security;

drop policy if exists perfiles_select on public.perfiles;
create policy perfiles_select on public.perfiles
    for select to authenticated using (true);

drop policy if exists perfiles_update on public.perfiles;
create policy perfiles_update on public.perfiles
    for update to authenticated using (id = auth.uid()) with check (id = auth.uid());

drop policy if exists perfiles_insert on public.perfiles;
create policy perfiles_insert on public.perfiles
    for insert to authenticated with check (id = auth.uid());

drop policy if exists dispositivos_all on public.dispositivos;
create policy dispositivos_all on public.dispositivos
    for all to authenticated
    using (perfil_id = auth.uid())
    with check (perfil_id = auth.uid());

drop policy if exists conversaciones_select on public.conversaciones;
create policy conversaciones_select on public.conversaciones
    for select to authenticated using (public.es_miembro(id));

drop policy if exists conversaciones_insert on public.conversaciones;
create policy conversaciones_insert on public.conversaciones
    for insert to authenticated with check (true);

drop policy if exists conversaciones_update on public.conversaciones;
create policy conversaciones_update on public.conversaciones
    for update to authenticated using (public.es_miembro(id));

drop policy if exists conversaciones_delete on public.conversaciones;
create policy conversaciones_delete on public.conversaciones
    for delete to authenticated using (public.es_miembro(id));

drop policy if exists miembros_select on public.conversaciones_miembros;
create policy miembros_select on public.conversaciones_miembros
    for select to authenticated using (public.es_miembro(conversacion_id) or perfil_id = auth.uid());

drop policy if exists miembros_insert on public.conversaciones_miembros;
create policy miembros_insert on public.conversaciones_miembros
    for insert to authenticated with check (perfil_id = auth.uid() or public.es_miembro(conversacion_id));

drop policy if exists miembros_delete on public.conversaciones_miembros;
create policy miembros_delete on public.conversaciones_miembros
    for delete to authenticated using (public.es_miembro(conversacion_id));

drop policy if exists mensajes_select on public.mensajes;
create policy mensajes_select on public.mensajes
    for select to authenticated using (public.es_miembro(conversacion_id));

drop policy if exists mensajes_insert on public.mensajes;
create policy mensajes_insert on public.mensajes
    for insert to authenticated
    with check (emisor_id = auth.uid() and public.es_miembro(conversacion_id));

drop policy if exists mensajes_update on public.mensajes;
create policy mensajes_update on public.mensajes
    for update to authenticated using (public.es_miembro(conversacion_id));

drop policy if exists mensajes_delete on public.mensajes;
create policy mensajes_delete on public.mensajes
    for delete to authenticated using (public.es_miembro(conversacion_id));

-- Realtime: cambios en mensajes (y tipado vía perfiles)
alter publication supabase_realtime add table public.mensajes;
alter publication supabase_realtime add table public.perfiles;

-- RPC: abrir o reutilizar chat individual
create or replace function public.abrir_conversacion(otro uuid)
returns uuid
language plpgsql
security definer
set search_path = public
as $$
declare
    yo uuid := auth.uid();
    existente uuid;
    nueva uuid;
begin
    if yo is null then
        raise exception 'no autenticado';
    end if;
    if otro is null or otro = yo then
        raise exception 'destinatario invalido';
    end if;

    select c.id into existente
    from public.conversaciones c
    join public.conversaciones_miembros a on a.conversacion_id = c.id and a.perfil_id = yo
    join public.conversaciones_miembros b on b.conversacion_id = c.id and b.perfil_id = otro
    where c.tipo = 'individual'
    limit 1;

    if existente is not null then
        return existente;
    end if;

    insert into public.conversaciones (tipo) values ('individual') returning id into nueva;
    insert into public.conversaciones_miembros (conversacion_id, perfil_id) values (nueva, yo);
    insert into public.conversaciones_miembros (conversacion_id, perfil_id) values (nueva, otro);
    return nueva;
end;
$$;

grant execute on function public.abrir_conversacion(uuid) to authenticated;
grant execute on function public.es_miembro(uuid) to authenticated;
