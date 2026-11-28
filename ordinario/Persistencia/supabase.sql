create table if not exists public.productos (
  id bigint generated always as identity primary key,
  producto text not null,
  descripcion text,
  precio numeric(12, 2) not null default 0,
  created_at timestamptz default now()
);

alter table public.productos enable row level security;

create policy "Permitir select anon"
  on public.productos for select to anon using (true);

create policy "Permitir insert anon"
  on public.productos for insert to anon with check (true);

create policy "Permitir update anon"
  on public.productos for update to anon using (true) with check (true);

create policy "Permitir delete anon"
  on public.productos for delete to anon using (true);

grant select, insert, update, delete on public.productos to anon, authenticated;
