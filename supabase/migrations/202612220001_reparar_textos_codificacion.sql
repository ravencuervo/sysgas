-- Repara textos guardados con doble codificación ("BalÃ³n PortÃ¡til" → "Balón Portátil").
-- Origen: INSTALAR_NUEVA_BD.sql se ejecutó con los acentos ya mal codificados.
-- Es idempotente: solo cambia valores que contienen Ã/Â y que se decodifican limpio como UTF-8.

create or replace function public.reparar_mojibake(t text)
returns text
language plpgsql
immutable
set search_path = ''
as $$
declare
  -- Cada letra latina (U+00A0..U+00FF) y cómo queda al leer sus bytes UTF-8 como Windows-1252.
  malos text[] := array['Â ','Â¡','Â¢','Â£','Â¤','Â¥','Â¦','Â§','Â¨','Â©','Âª','Â«','Â¬','Â­','Â®','Â¯','Â°','Â±','Â²','Â³','Â´','Âµ','Â¶','Â·','Â¸','Â¹','Âº','Â»','Â¼','Â½','Â¾','Â¿','Ã€','Ã','Ã‚','Ãƒ','Ã„','Ã…','Ã†','Ã‡','Ãˆ','Ã‰','ÃŠ','Ã‹','ÃŒ','Ã','ÃŽ','Ã','Ã','Ã‘','Ã’','Ã“','Ã”','Ã•','Ã–','Ã—','Ã˜','Ã™','Ãš','Ã›','Ãœ','Ã','Ãž','ÃŸ','Ã ','Ã¡','Ã¢','Ã£','Ã¤','Ã¥','Ã¦','Ã§','Ã¨','Ã©','Ãª','Ã«','Ã¬','Ã­','Ã®','Ã¯','Ã°','Ã±','Ã²','Ã³','Ã´','Ãµ','Ã¶','Ã·','Ã¸','Ã¹','Ãº','Ã»','Ã¼','Ã½','Ã¾','Ã¿'];
  buenos text[] := array[' ','¡','¢','£','¤','¥','¦','§','¨','©','ª','«','¬','­','®','¯','°','±','²','³','´','µ','¶','·','¸','¹','º','»','¼','½','¾','¿','À','Á','Â','Ã','Ä','Å','Æ','Ç','È','É','Ê','Ë','Ì','Í','Î','Ï','Ð','Ñ','Ò','Ó','Ô','Õ','Ö','×','Ø','Ù','Ú','Û','Ü','Ý','Þ','ß','à','á','â','ã','ä','å','æ','ç','è','é','ê','ë','ì','í','î','ï','ð','ñ','ò','ó','ô','õ','ö','÷','ø','ù','ú','û','ü','ý','þ','ÿ'];
  r text := t;
  i int;
begin
  if t is null or t !~ '[ÃÂ]' then
    return t;
  end if;
  -- Dos pasadas por si el texto se codificó dos veces.
  for pasada in 1..2 loop
    exit when r !~ '[ÃÂ]';
    for i in 1..array_length(malos, 1) loop
      r := replace(r, malos[i], buenos[i]);
    end loop;
  end loop;
  return r;
end;
$$;

-- Recorre todas las columnas de texto del esquema public y repara las filas afectadas.
-- Cada tabla va en su propio bloque: si un trigger rechaza una fila, se avisa y se sigue.
do $$
declare
  c record;
  n bigint;
begin
  for c in
    select col.table_name, col.column_name
    from information_schema.columns col
    join information_schema.tables tab
      on tab.table_schema = col.table_schema and tab.table_name = col.table_name
    where col.table_schema = 'public'
      and tab.table_type = 'BASE TABLE'
      and col.data_type in ('text', 'character varying')
  loop
    begin
      execute format(
        'update public.%I set %I = public.reparar_mojibake(%I) where %I ~ ''[ÃÂ]'' and public.reparar_mojibake(%I) is distinct from %I',
        c.table_name, c.column_name, c.column_name, c.column_name, c.column_name, c.column_name
      );
      get diagnostics n = row_count;
      if n > 0 then
        raise notice 'Reparado %.%: % filas', c.table_name, c.column_name, n;
      end if;
    exception when others then
      raise notice 'No se pudo reparar %.%: %', c.table_name, c.column_name, sqlerrm;
    end;
  end loop;
end;
$$;

-- La restricción de calidad de lotes pudo quedar creada como 'En inspecciÃ³n'.
alter table public.lotes_balones drop constraint if exists lotes_balones_calidad_check;
alter table public.lotes_balones
  add constraint lotes_balones_calidad_check
  check (calidad in ('Apto', 'En inspección', 'Mantenimiento'));
