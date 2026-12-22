-- SYSGAS · Fase 3: rendimiento de RLS, índices y Realtime para la app.
-- Idempotente: se puede ejecutar más de una vez. Todo va en una transacción: si algo falla, no cambia nada.
--
-- 1) Políticas RLS: envuelve auth.uid()/auth.jwt()/auth.role() en (select ...).
--    Postgres los evalúa UNA vez por consulta en lugar de una vez por fila. No cambia qué filas ve cada
--    usuario (misma condición), solo la velocidad. Se toma la definición REAL de cada política desde
--    pg_policies, así que respeta lo que hoy está en producción aunque difiera de los .sql del repo.
-- 2) Índices en llaves foráneas que no tienen uno (JOINs, políticas y borrados en cascada más rápidos).
-- 3) Índice para la consulta de la app: "mis pedidos, del más reciente al más antiguo".
-- 4) Publica la tabla pedidos en Realtime: la app recibe al instante los cambios de estado.
--    Realtime respeta RLS: cada cliente solo recibe cambios de sus propios pedidos.

begin;

-- ─────────────────────────────────────────────────────────────────────────────
-- 1) RLS: (select auth.uid())
-- ─────────────────────────────────────────────────────────────────────────────
create or replace function pg_temp.sysgas_wrap_auth(expr text) returns text language plpgsql as $f$
declare
  r text := expr;
begin
  if r is null then return null; end if;
  -- Proteger lo que ya está envuelto (así se ve en pg_policies) para no envolverlo dos veces.
  r := replace(r, '( SELECT auth.uid() AS uid)',   '§UID§');
  r := replace(r, '( SELECT auth.jwt() AS jwt)',   '§JWT§');
  r := replace(r, '( SELECT auth.role() AS role)', '§ROLE§');
  r := replace(r, 'auth.uid()',  '(select auth.uid())');
  r := replace(r, 'auth.jwt()',  '(select auth.jwt())');
  r := replace(r, 'auth.role()', '(select auth.role())');
  r := replace(r, '§UID§',  '(select auth.uid())');
  r := replace(r, '§JWT§',  '(select auth.jwt())');
  r := replace(r, '§ROLE§', '(select auth.role())');
  return r;
end $f$;

do $$
declare
  p record;
  new_qual text;
  new_check text;
  changed int := 0;
begin
  for p in
    select schemaname, tablename, policyname, qual, with_check
    from pg_policies
    where schemaname = 'public'
      and (coalesce(qual, '') ~ 'auth\.(uid|jwt|role)\(\)' or coalesce(with_check, '') ~ 'auth\.(uid|jwt|role)\(\)')
  loop
    new_qual  := pg_temp.sysgas_wrap_auth(p.qual);
    new_check := pg_temp.sysgas_wrap_auth(p.with_check);
    if new_qual is distinct from p.qual or new_check is distinct from p.with_check then
      if new_qual is not null and new_check is not null then
        execute format('alter policy %I on %I.%I using (%s) with check (%s)', p.policyname, p.schemaname, p.tablename, new_qual, new_check);
      elsif new_qual is not null then
        execute format('alter policy %I on %I.%I using (%s)', p.policyname, p.schemaname, p.tablename, new_qual);
      else
        execute format('alter policy %I on %I.%I with check (%s)', p.policyname, p.schemaname, p.tablename, new_check);
      end if;
      changed := changed + 1;
    end if;
  end loop;
  raise notice 'SYSGAS: políticas optimizadas: %', changed;
end $$;

-- ─────────────────────────────────────────────────────────────────────────────
-- 2) Índices en llaves foráneas sin índice (solo FKs de una columna en public)
-- ─────────────────────────────────────────────────────────────────────────────
do $$
declare
  fk record;
  idx_name text;
  created int := 0;
begin
  for fk in
    select c.conrelid::regclass as tbl, cls.relname as table_name, a.attname as col
    from pg_constraint c
    join pg_class cls on cls.oid = c.conrelid
    join pg_namespace n on n.oid = cls.relnamespace
    join pg_attribute a on a.attrelid = c.conrelid and a.attnum = c.conkey[1]
    where c.contype = 'f'
      and n.nspname = 'public'
      and array_length(c.conkey, 1) = 1
      and not exists (
        select 1 from pg_index i
        where i.indrelid = c.conrelid and i.indkey[0] = c.conkey[1]
      )
  loop
    idx_name := left(format('idx_%s_%s', fk.table_name, fk.col), 63);
    execute format('create index if not exists %I on %s (%I)', idx_name, fk.tbl, fk.col);
    created := created + 1;
  end loop;
  raise notice 'SYSGAS: índices de llaves foráneas creados: %', created;
end $$;

-- ─────────────────────────────────────────────────────────────────────────────
-- 3) Consulta de la app: pedidos del cliente ordenados por fecha
-- ─────────────────────────────────────────────────────────────────────────────
create index if not exists idx_pedidos_cliente_fecha on public.pedidos (cliente_id, created_at desc);

-- ─────────────────────────────────────────────────────────────────────────────
-- 4) Realtime para pedidos
-- ─────────────────────────────────────────────────────────────────────────────
do $$
begin
  if exists (select 1 from pg_publication where pubname = 'supabase_realtime')
     and not exists (
       select 1 from pg_publication_tables
       where pubname = 'supabase_realtime' and schemaname = 'public' and tablename = 'pedidos'
     ) then
    execute 'alter publication supabase_realtime add table public.pedidos';
    raise notice 'SYSGAS: pedidos publicado en Realtime';
  end if;
end $$;

commit;

-- ─────────────────────────────────────────────────────────────────────────────
-- Comprobaciones (solo lectura). Ejecutar después para ver el resultado.
-- ─────────────────────────────────────────────────────────────────────────────
-- Políticas que todavía llaman auth.uid() sin envolver (debería salir vacío):
-- select tablename, policyname from pg_policies
-- where schemaname = 'public'
--   and (replace(coalesce(qual,'') || coalesce(with_check,''), '( SELECT auth.uid() AS uid)', '') like '%auth.uid()%');
--
-- Funciones SECURITY DEFINER que cualquiera (anon) puede ejecutar, para revisarlas una por una:
-- select p.proname, pg_get_function_identity_arguments(p.oid) as args
-- from pg_proc p join pg_namespace n on n.oid = p.pronamespace
-- where n.nspname = 'public' and p.prosecdef
--   and has_function_privilege('anon', p.oid, 'execute')
-- order by 1;
