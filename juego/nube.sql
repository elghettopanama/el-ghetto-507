-- El Ghetto 507: progreso de cada jugador. Cada quien ve y cambia solo lo suyo.
create table if not exists public.progreso (
  user_id uuid primary key default auth.uid() references auth.users(id) on delete cascade,
  datos jsonb not null check (jsonb_typeof(datos) = 'object' and pg_column_size(datos) < 40000),
  rev integer not null default 1,
  cambio timestamptz not null default now()
);
alter table public.progreso enable row level security;
revoke all on public.progreso from anon, authenticated;
grant select, insert (datos, rev), update (datos, rev) on public.progreso to authenticated;
drop policy if exists "ver lo mio" on public.progreso;
drop policy if exists "crear lo mio" on public.progreso;
drop policy if exists "cambiar lo mio" on public.progreso;
create policy "ver lo mio" on public.progreso for select to authenticated using ((select auth.uid()) = user_id);
create policy "crear lo mio" on public.progreso for insert to authenticated with check ((select auth.uid()) = user_id);
create policy "cambiar lo mio" on public.progreso for update to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
create or replace function public.borrar_cuenta() returns void language sql security definer set search_path = '' as $$ delete from auth.users where id = (select auth.uid()); $$;
revoke all on function public.borrar_cuenta() from public, anon;
grant execute on function public.borrar_cuenta() to authenticated;
