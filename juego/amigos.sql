create table public.perfiles (
  id uuid primary key references auth.users(id) on delete cascade,
  apodo text not null check (char_length(apodo) between 1 and 12),
  codigo text not null unique,
  sala text check (sala ~ '^[A-Z]{4}$'),
  visto timestamptz not null default now()
);
create table public.amistades (
  de uuid not null references public.perfiles(id) on delete cascade,
  para uuid not null references public.perfiles(id) on delete cascade,
  lista boolean not null default false,
  hecha timestamptz not null default now(),
  primary key (de, para), check (de <> para)
);
create table public.bloqueos (
  quien uuid not null references public.perfiles(id) on delete cascade,
  a uuid not null references public.perfiles(id) on delete cascade,
  primary key (quien, a)
);
create table public.mensajes (
  id bigint generated always as identity primary key,
  de uuid not null references public.perfiles(id) on delete cascade,
  para uuid not null references public.perfiles(id) on delete cascade,
  txt text not null check (char_length(txt) between 1 and 240),
  sala text check (sala ~ '^[A-Z]{4}$'),
  hecho timestamptz not null default now()
);
create index mensajes_para on public.mensajes (para, id);
create index mensajes_de on public.mensajes (de, id);
create index amistades_para on public.amistades (para);
alter table public.perfiles enable row level security;
alter table public.amistades enable row level security;
alter table public.bloqueos enable row level security;
alter table public.mensajes enable row level security;
revoke all on public.perfiles, public.amistades, public.bloqueos, public.mensajes from anon, authenticated;

create function public.g_amigos(yo uuid, otro uuid) returns boolean language sql stable security definer set search_path = '' as $$
  select exists (select 1 from public.amistades t where t.lista and ((t.de = yo and t.para = otro) or (t.de = otro and t.para = yo)));
$$;

create function public.social(p_apodo text, p_sala text, p_desde bigint) returns json language plpgsql security definer set search_path = '' as $$
declare yo uuid := auth.uid(); ap text := left(btrim(regexp_replace(coalesce(p_apodo, ''), '[[:cntrl:]<>]', '', 'g')), 12); sa text := case when p_sala ~ '^[A-Z]{4}$' then p_sala end; co text;
begin
  if yo is null then raise exception 'sin cuenta' using errcode = '42501'; end if;
  if ap = '' then ap := 'Jugador'; end if;
  update public.perfiles q set apodo = ap, sala = sa, visto = now() where q.id = yo returning q.codigo into co;
  if co is null then
    for n in 1..8 loop
      begin
        co := (select string_agg(substr('ABCDEFGHJKLMNPQRSTUVWXYZ23456789', 1 + floor(random() * 32)::int, 1), '') from generate_series(1, 7));
        insert into public.perfiles (id, apodo, codigo, sala) values (yo, ap, co, sa);
        exit;
      exception when unique_violation then co := null;
      end;
    end loop;
  end if;
  if random() < 0.02 then delete from public.mensajes m where m.hecho < now() - interval '30 days'; end if;
  return json_build_object('yo', yo, 'codigo', co,
    'amigos', coalesce((select json_agg(json_build_object('id', q.id, 'n', q.apodo, 'en', q.visto > now() - interval '70 seconds', 'sala', case when q.visto > now() - interval '70 seconds' then q.sala end) order by (q.visto > now() - interval '70 seconds') desc, q.apodo)
      from public.amistades t join public.perfiles q on q.id = case when t.de = yo then t.para else t.de end where t.lista and yo in (t.de, t.para)), '[]'::json),
    'piden', coalesce((select json_agg(json_build_object('id', q.id, 'n', q.apodo) order by t.hecha desc) from public.amistades t join public.perfiles q on q.id = t.de where t.para = yo and not t.lista), '[]'::json),
    'pedi', coalesce((select json_agg(json_build_object('id', q.id, 'n', q.apodo) order by t.hecha desc) from public.amistades t join public.perfiles q on q.id = t.para where t.de = yo and not t.lista), '[]'::json),
    'msj', coalesce((select json_agg(json_build_object('i', x.id, 'de', x.de, 'para', x.para, 't', x.txt, 's', x.sala, 'h', extract(epoch from now() - x.hecho)::int) order by x.id)
      from (select m.* from public.mensajes m where m.id > coalesce(p_desde, 0) and yo in (m.de, m.para) order by m.id desc limit 80) x), '[]'::json));
end $$;

create function public.amigo_pide(p_codigo text) returns json language plpgsql security definer set search_path = '' as $$
declare yo uuid := auth.uid(); el public.perfiles;
begin
  if not exists (select 1 from public.perfiles q where q.id = yo) then raise exception 'sin cuenta' using errcode = '42501'; end if;
  if (select count(*) from public.amistades t where t.de = yo and not t.lista) >= 30 then return json_build_object('mal', 'Tienes muchas solicitudes sin respuesta. Cancela alguna.'); end if;
  if (select count(*) from public.amistades t where yo in (t.de, t.para) and t.lista) >= 100 then return json_build_object('mal', 'Llegaste al tope de 100 amigos.'); end if;
  select * into el from public.perfiles q where q.codigo = upper(btrim(p_codigo));
  if el.id is null then perform pg_sleep(0.4); return json_build_object('mal', 'Nadie tiene ese código. Revísalo.'); end if;
  if el.id = yo then return json_build_object('mal', 'Ese es tu propio código.'); end if;
  if public.g_amigos(yo, el.id) then return json_build_object('mal', 'Ya son amigos.'); end if;
  delete from public.bloqueos b where b.quien = yo and b.a = el.id;
  if exists (select 1 from public.bloqueos b where b.quien = el.id and b.a = yo) then return json_build_object('ok', true, 'n', el.apodo); end if;
  if exists (select 1 from public.amistades t where t.de = el.id and t.para = yo) then update public.amistades t set lista = true where t.de = el.id and t.para = yo; return json_build_object('ok', true, 'ya', true, 'n', el.apodo); end if;
  insert into public.amistades (de, para) values (yo, el.id) on conflict do nothing;
  return json_build_object('ok', true, 'n', el.apodo);
end $$;

create function public.amigo_responde(p_id uuid, p_si boolean) returns void language plpgsql security definer set search_path = '' as $$
begin
  if p_si then update public.amistades t set lista = true where t.de = p_id and t.para = auth.uid() and not t.lista;
  else delete from public.amistades t where t.de = p_id and t.para = auth.uid() and not t.lista; end if;
end $$;

create function public.amigo_quita(p_id uuid, p_bloquea boolean) returns void language plpgsql security definer set search_path = '' as $$
declare yo uuid := auth.uid();
begin
  delete from public.amistades t where (t.de = yo and t.para = p_id) or (t.de = p_id and t.para = yo);
  if p_bloquea then insert into public.bloqueos (quien, a) select yo, q.id from public.perfiles q where q.id = p_id and q.id <> yo and exists (select 1 from public.perfiles z where z.id = yo) on conflict do nothing; end if;
end $$;

create function public.mensaje(p_para uuid, p_txt text, p_sala text) returns json language plpgsql security definer set search_path = '' as $$
declare yo uuid := auth.uid(); tx text := left(btrim(regexp_replace(coalesce(p_txt, ''), '[[:cntrl:]]', ' ', 'g')), 240); n bigint;
begin
  if tx = '' then return json_build_object('mal', 'Escribe algo.'); end if;
  if yo is null or not public.g_amigos(yo, p_para) then return json_build_object('mal', 'Solo puedes escribirles a tus amigos.'); end if;
  if (select count(*) from public.mensajes m where m.de = yo and m.hecho > now() - interval '1 minute') >= 20 then return json_build_object('mal', 'Vas muy rápido. Espera un momento.'); end if;
  insert into public.mensajes (de, para, txt, sala) values (yo, p_para, tx, case when p_sala ~ '^[A-Z]{4}$' then p_sala end) returning id into n;
  return json_build_object('ok', true, 'i', n);
end $$;

revoke all on function public.g_amigos(uuid, uuid), public.social(text, text, bigint), public.amigo_pide(text), public.amigo_responde(uuid, boolean), public.amigo_quita(uuid, boolean), public.mensaje(uuid, text, text) from public, anon, authenticated;
grant execute on function public.social(text, text, bigint), public.amigo_pide(text), public.amigo_responde(uuid, boolean), public.amigo_quita(uuid, boolean), public.mensaje(uuid, text, text) to authenticated;
notify pgrst, 'reload schema';
