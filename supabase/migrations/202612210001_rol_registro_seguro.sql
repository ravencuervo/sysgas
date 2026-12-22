-- SYSGAS · Seguridad: el rol de un usuario nuevo NUNCA se toma de los metadatos del registro.
-- raw_user_meta_data lo escribe el propio usuario al registrarse (signUp), así que cualquiera
-- podría enviar {"rol": "administrador"}. Esta función fija siempre 'cliente_comun';
-- los roles de personal se asignan después desde el panel de administración.
-- Es idempotente: se puede ejecutar varias veces sin problema.

create or replace function public.handle_new_auth_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  insert into public.perfiles (id, correo, nombres, apellidos, rol)
  values (
    new.id,
    coalesce(new.email, ''),
    coalesce(new.raw_user_meta_data->>'nombres', 'Usuario'),
    coalesce(new.raw_user_meta_data->>'apellidos', 'SYSGAS'),
    'cliente_comun'
  );
  return new;
end;
$$;

-- La función solo la ejecuta el trigger; nadie debe llamarla por la API.
revoke execute on function public.handle_new_auth_user() from public, anon, authenticated;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_auth_user();

-- Revisión: ¿alguien obtuvo un rol distinto de cliente al registrarse? (solo lectura)
-- select p.id, p.correo, p.rol, u.raw_user_meta_data->>'rol' as rol_pedido
-- from public.perfiles p join auth.users u on u.id = p.id
-- where u.raw_user_meta_data ? 'rol' and p.rol <> 'cliente_comun';
