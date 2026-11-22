-- Extras opcionales (reacciones / soft-delete). Ejecuta después de schema.sql
alter table public.mensajes
    add column if not exists reaccion text not null default '';

alter table public.mensajes
    add column if not exists eliminado boolean not null default false;
