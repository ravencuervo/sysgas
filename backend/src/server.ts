import { randomBytes } from 'node:crypto'
import http, { type IncomingMessage, type ServerResponse } from 'node:http'
import { type AuthProfile, sb, verifyUserToken } from './supabase.js'
import {
  HttpError,
  normalizeCapacidad,
  optionalString,
  requireEnum,
  requireNumber,
  requireString,
} from './types.js'

const PORT = Number(process.env.PORT ?? 4000)
const ALLOWED_ORIGINS = (process.env.CORS_ORIGIN ?? '*')
  .split(',')
  .map((s) => s.trim().replace(/\/+$/, ''))
  .filter(Boolean)
const MAX_BODY_BYTES = 64 * 1024

const ADMIN_AND_STAFF: ReadonlyArray<AuthProfile['rol']> = [
  'super_admin',
  'empresa_admin',
  'chofer_repartidor',
  'planta_operador',
  'supervisor_calidad',
]
const MANAGERS: ReadonlyArray<AuthProfile['rol']> = ['super_admin', 'empresa_admin']

const ESTADOS_PEDIDO = [
  'pendiente',
  'confirmado',
  'asignado_chofer',
  'en_camino',
  'en_puerta_pesaje',
  'entregado',
  'cancelado',
] as const

async function requireAuth(req: IncomingMessage, allowedRoles: ReadonlyArray<AuthProfile['rol']>): Promise<AuthProfile> {
  const auth = req.headers.authorization ?? ''
  const token = auth.startsWith('Bearer ') ? auth.slice(7).trim() : ''
  const profile = await verifyUserToken(token)
  if (!allowedRoles.includes(profile.rol)) {
    throw new HttpError(403, 'No tienes permisos para realizar esta acción.')
  }
  return profile
}

async function resolveEmpresaId(profile: AuthProfile, candidate?: unknown): Promise<string> {
  // Solo el super admin puede operar sobre otra empresa; los demás quedan en la suya.
  const explicit = profile.rol === 'super_admin' ? optionalString(candidate, 64) : ''
  if (explicit) return explicit
  if (profile.empresa_id) return profile.empresa_id
  const emps = await sb<Array<{ id: string }>>('empresas_distribuidoras?select=id&estado=eq.activo&limit=1')
  if (!emps[0]?.id) {
    throw new HttpError(400, 'No hay una empresa distribuidora activa registrada.')
  }
  return emps[0].id
}

/** null = super admin (sin filtro); en otro caso, la empresa a la que pertenece el usuario. */
async function empresaScope(profile: AuthProfile): Promise<string | null> {
  if (profile.rol === 'super_admin') return null
  return resolveEmpresaId(profile)
}

/** Ruta PostgREST de un registro por id, limitada a la empresa del usuario. */
async function scopedById(profile: AuthProfile, table: string, id: string): Promise<string> {
  const emp = await empresaScope(profile)
  const base = `${table}?id=eq.${encodeURIComponent(id)}`
  return emp ? `${base}&empresa_id=eq.${encodeURIComponent(emp)}` : base
}

/** Código de ticket único: TK-AAMMDD-XXXXXX (aleatorio, sin choques por milisegundo). */
function newTicketCode(): string {
  const d = new Date()
  const ymd = `${String(d.getUTCFullYear()).slice(-2)}${String(d.getUTCMonth() + 1).padStart(2, '0')}${String(d.getUTCDate()).padStart(2, '0')}`
  const rand = randomBytes(4).readUInt32BE(0).toString(36).toUpperCase().padStart(6, '0').slice(-6)
  return `TK-${ymd}-${rand}`
}

/**
 * Precio unitario oficial: primero el inventario activo de la empresa, si no el catálogo.
 * El teléfono nunca decide el precio.
 */
async function resolveUnitPrice(empresaId: string, capacidad: string): Promise<number> {
  const inv = await sb<Array<{ precio_pen: number | string }>>(
    `inventario_empresa?select=precio_pen&empresa_id=eq.${encodeURIComponent(empresaId)}&capacidad=eq.${encodeURIComponent(capacidad)}&activo=eq.true&limit=1`,
  )
  const fromInventory = Number(inv[0]?.precio_pen)
  if (Number.isFinite(fromInventory) && fromInventory > 0) return fromInventory

  const cat = await sb<Array<{ precio_venta_pen: number | string }>>(
    `productos_catalogo?select=precio_venta_pen&capacidad=eq.${encodeURIComponent(capacidad)}&disponible_en_puno=eq.true&limit=1`,
  )
  const fromCatalog = Number(cat[0]?.precio_venta_pen)
  if (Number.isFinite(fromCatalog) && fromCatalog > 0) return fromCatalog

  throw new HttpError(400, `No hay precio vigente para el balón de ${capacidad}.`)
}

function normalizeMetodoPago(value: unknown): 'efectivo' | 'yape' | 'plin' | 'tarjeta_pos' {
  // Valores del enum public.metodo_pago en la BD.
  const raw = String(value ?? 'efectivo').trim().toLowerCase()
  if (raw === 'yape' || raw === 'plin' || raw === 'efectivo') return raw
  if (raw === 'tarjeta' || raw === 'tarjeta_pos' || raw === 'pos') return 'tarjeta_pos'
  return 'efectivo'
}

function normalizeEstadoPedido(value: unknown): (typeof ESTADOS_PEDIDO)[number] {
  const raw = String(value ?? 'pendiente').trim().toLowerCase()
  if (raw === 'en_ruta') return 'en_camino'
  if (raw === 'asignado') return 'asignado_chofer'
  if (raw === 'en_puerta') return 'en_puerta_pesaje'
  return requireEnum(raw, 'estado', ESTADOS_PEDIDO)
}

function parseCoords(coords: string): { latitud?: number; longitud?: number } {
  const parts = coords.split(',').map((s) => Number(s.trim()))
  if (parts.length === 2 && Number.isFinite(parts[0]) && Number.isFinite(parts[1])) {
    return { latitud: parts[0], longitud: parts[1] }
  }
  return {}
}

function resolveCorsOrigin(req: IncomingMessage): string {
  if (ALLOWED_ORIGINS.includes('*')) return '*'
  const reqOrigin = (req.headers.origin ?? '').replace(/\/+$/, '')
  if (reqOrigin && ALLOWED_ORIGINS.includes(reqOrigin)) return reqOrigin
  return ALLOWED_ORIGINS[0] ?? '*'
}

function send(req: IncomingMessage, res: ServerResponse, status: number, payload: unknown): void {
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Access-Control-Allow-Origin': resolveCorsOrigin(req),
    'Access-Control-Allow-Methods': 'GET,POST,PATCH,DELETE,OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type,Authorization',
    'X-Content-Type-Options': 'nosniff',
    'X-Frame-Options': 'DENY',
  })
  res.end(JSON.stringify(payload))
}

async function readJson(req: IncomingMessage): Promise<Record<string, unknown>> {
  const chunks: Buffer[] = []
  let size = 0
  for await (const chunk of req) {
    const buf = Buffer.isBuffer(chunk) ? chunk : Buffer.from(chunk)
    size += buf.length
    if (size > MAX_BODY_BYTES) {
      throw new HttpError(413, 'El cuerpo de la solicitud excede el límite permitido.')
    }
    chunks.push(buf)
  }
  const raw = Buffer.concat(chunks).toString('utf8').trim()
  if (!raw) return {}
  try {
    const parsed = JSON.parse(raw) as unknown
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      throw new HttpError(400, 'JSON inválido: se esperaba un objeto.')
    }
    return parsed as Record<string, unknown>
  } catch (err) {
    if (err instanceof HttpError) throw err
    throw new HttpError(400, 'JSON malformado.')
  }
}

const server = http.createServer(async (req, res) => {
  if (req.method === 'OPTIONS') {
    send(req, res, 204, {})
    return
  }

  const url = new URL(req.url ?? '/', `http://localhost:${PORT}`)
  const { pathname } = url

  try {
    if (req.method === 'GET' && pathname === '/health') {
      const catalog = await sb<Array<{ capacidad: string }>>('productos_catalogo?select=capacidad&limit=3')
      send(req, res, 200, { ok: true, runtime: 'node-ts', productos: catalog.length })
      return
    }

    // ─── Solicitudes públicas de afiliación ───
    if (req.method === 'POST' && pathname === '/api/afiliaciones') {
      const b = await readJson(req)
      const rows = await sb<unknown[]>('solicitudes_afiliacion', {
        method: 'POST',
        body: {
          nombre_empresa: requireString(b.nombre_empresa, 'nombre_empresa', 2, 150),
          representante_nombre: requireString(b.representante_nombre, 'representante_nombre', 2, 120),
          ciudad: requireString(b.ciudad ?? 'Puno', 'ciudad', 2, 80),
          telefono: requireString(b.telefono, 'telefono', 7, 20),
          correo: requireString(b.correo, 'correo', 5, 120),
          volumen_mensual_balones: Math.round(requireNumber(b.volumen_mensual_balones ?? 1000, 'volumen', 1, 500000)),
        },
      })
      send(req, res, 201, rows[0] ?? null)
      return
    }

    // ─── Resumen operativo (/admin, /panel, /gasero) ───
    if (req.method === 'GET' && pathname === '/api/admin/resumen') {
      const user = await requireAuth(req, ADMIN_AND_STAFF)
      // Cada usuario ve solo su empresa; el super admin ve todas.
      const emp = await empresaScope(user)
      const f = emp ? `&empresa_id=eq.${encodeURIComponent(emp)}` : ''
      const [afiliaciones, locales, lotes, pedidos, vehiculos, catalog, incidencias, notificaciones] = await Promise.all([
        emp ? Promise.resolve([]) : sb('solicitudes_afiliacion?select=*&order=created_at.desc&limit=100'),
        sb(`locales_dispensa?select=*${f}&order=created_at.desc&limit=100`),
        sb(`lotes_balones?select=*${f}&order=created_at.desc&limit=100`),
        sb(`pedidos?select=*,pedido_items(capacidad,cantidad,precio_unitario_pen,subtotal_pen)${f}&order=created_at.desc&limit=200`),
        sb(`vehiculos_reparto?select=*${f}&order=placa.asc&limit=100`),
        sb('productos_catalogo?select=*&order=capacidad.asc'),
        sb(`incidencias?select=*${f}&order=created_at.desc&limit=50`),
        sb(emp ? `notificaciones?select=*&usuario_id=eq.${encodeURIComponent(user.id)}&order=created_at.desc&limit=30` : 'notificaciones?select=*&order=created_at.desc&limit=30'),
      ])
      send(req, res, 200, { afiliaciones, locales, lotes, pedidos, vehiculos, catalog, incidencias, notificaciones })
      return
    }

    // ─── Gestión de afiliaciones (Super Admin) ───
    const matchAff = pathname.match(/^\/api\/admin\/afiliaciones\/([^/]+)$/)
    if (matchAff?.[1]) {
      await requireAuth(req, ['super_admin'])
      const id = matchAff[1]
      if (req.method === 'PATCH') {
        const b = await readJson(req)
        const estado = requireEnum(b.estado, 'estado', ['pendiente_revision', 'contactado', 'aprobada_activa', 'rechazada'])
        const rows = await sb<Array<Record<string, unknown>>>(`solicitudes_afiliacion?id=eq.${encodeURIComponent(id)}`, {
          method: 'PATCH',
          body: {
            estado,
            notas_internas: optionalString(b.notas_internas, 2000),
          },
        })
        const updated = rows[0]
        if (updated && estado === 'aprobada_activa' && b.ruc && b.direccion) {
          const ruc = requireString(b.ruc, 'ruc', 11, 11)
          const direccion = requireString(b.direccion, 'direccion', 5, 300)
          const emps = await sb<Array<{ id: string }>>('empresas_distribuidoras', {
            method: 'POST',
            body: {
              ruc,
              razon_social: updated.nombre_empresa,
              nombre_comercial: updated.nombre_empresa,
              ciudad: updated.ciudad,
              direccion,
              telefono_contacto: updated.telefono,
              correo_contacto: updated.correo,
              volumen_estimado_mensual: updated.volumen_mensual_balones,
              estado: 'activo',
            },
          })
          const emp = emps[0]
          if (emp) {
            await Promise.all([
              sb('locales_dispensa', {
                method: 'POST',
                body: {
                  empresa_id: emp.id,
                  nombre_local: `Sede ${String(updated.ciudad)} — ${String(updated.nombre_empresa)}`,
                  tipo: 'Distribuidora afiliada',
                  ruc,
                  ciudad: updated.ciudad,
                  direccion,
                  estado: 'activo',
                },
              }),
              sb('suscripciones_empresas', {
                method: 'POST',
                body: {
                  empresa_id: emp.id,
                  estado: 'activa',
                  vigente_hasta: new Date(Date.now() + 365 * 86400000).toISOString(),
                },
              }).catch(() => {}),
            ])
          }
        }
        send(req, res, 200, updated ?? null)
        return
      }
      if (req.method === 'DELETE') {
        await sb(`solicitudes_afiliacion?id=eq.${encodeURIComponent(id)}`, { method: 'DELETE', prefer: 'return=minimal' })
        send(req, res, 200, { ok: true })
        return
      }
    }

    // ─── Locales de dispensa ───
    const matchLoc = pathname.match(/^\/api\/admin\/locales(?:\/([^/]+))?$/)
    if (matchLoc) {
      const user = await requireAuth(req, MANAGERS)
      const id = matchLoc[1]
      if (req.method === 'POST' && !id) {
        const b = await readJson(req)
        const empresaId = await resolveEmpresaId(user, b.empresa_id)
        const coordsStr = optionalString(b.coordenadas, 120)
        const parsed = parseCoords(coordsStr)
        const rows = await sb<unknown[]>('locales_dispensa', {
          method: 'POST',
          body: {
            empresa_id: empresaId,
            nombre_local: requireString(b.nombre_local, 'nombre_local', 2, 160),
            tipo: requireEnum(b.tipo ?? 'Distribuidora afiliada', 'tipo', ['Sede propia', 'Distribuidora afiliada', 'Centro de dispensa']),
            ruc: optionalString(b.ruc, 11) || null,
            ciudad: requireString(b.ciudad ?? 'Puno', 'ciudad', 2, 80),
            zona: optionalString(b.zona, 120),
            direccion: requireString(b.direccion, 'direccion', 4, 300),
            coordenadas: coordsStr,
            ...(parsed.latitud !== undefined ? { latitud: parsed.latitud } : {}),
            ...(parsed.longitud !== undefined ? { longitud: parsed.longitud } : {}),
            estado: requireEnum(b.estado ?? 'activo', 'estado', ['activo', 'piloto', 'suspendido', 'inactivo']),
          },
        })
        send(req, res, 201, rows[0] ?? null)
        return
      }
      if (req.method === 'PATCH' && id) {
        const b = await readJson(req)
        const patch: Record<string, unknown> = {}
        if (b.nombre_local !== undefined) patch.nombre_local = requireString(b.nombre_local, 'nombre_local', 2, 160)
        if (b.tipo !== undefined) patch.tipo = requireEnum(b.tipo, 'tipo', ['Sede propia', 'Distribuidora afiliada', 'Centro de dispensa'])
        if (b.ruc !== undefined) patch.ruc = optionalString(b.ruc, 11) || null
        if (b.ciudad !== undefined) patch.ciudad = requireString(b.ciudad, 'ciudad', 2, 80)
        if (b.zona !== undefined) patch.zona = optionalString(b.zona, 120)
        if (b.direccion !== undefined) patch.direccion = requireString(b.direccion, 'direccion', 4, 300)
        if (b.coordenadas !== undefined) {
          const coordsStr = optionalString(b.coordenadas, 120)
          patch.coordenadas = coordsStr
          const parsed = parseCoords(coordsStr)
          if (parsed.latitud !== undefined) patch.latitud = parsed.latitud
          if (parsed.longitud !== undefined) patch.longitud = parsed.longitud
        }
        if (b.estado !== undefined) patch.estado = requireEnum(b.estado, 'estado', ['activo', 'piloto', 'suspendido', 'inactivo'])
        const rows = await sb<unknown[]>(await scopedById(user, 'locales_dispensa', id), { method: 'PATCH', body: patch })
        send(req, res, 200, rows[0] ?? null)
        return
      }
      if (req.method === 'DELETE' && id) {
        await sb(await scopedById(user, 'locales_dispensa', id), { method: 'DELETE', prefer: 'return=minimal' })
        send(req, res, 200, { ok: true })
        return
      }
    }

    // ─── Lotes de balones + generación QR individual ───
    const matchLote = pathname.match(/^\/api\/admin\/lotes(?:\/([^/]+))?$/)
    if (matchLote) {
      const user = await requireAuth(req, MANAGERS)
      const id = matchLote[1]
      if (req.method === 'POST' && !id) {
        const b = await readJson(req)
        const empresaId = await resolveEmpresaId(user, b.empresa_id)
        const cantidad = Math.round(requireNumber(b.cantidad, 'cantidad', 1, 5000))
        const tara = requireNumber(b.tara_unitaria_kg, 'tara_unitaria_kg', 0, 200)
        const neto = requireNumber(b.peso_neto_unitario_kg, 'peso_neto_unitario_kg', 0, 200)
        const codigoLote = requireString(b.codigo_lote, 'codigo_lote', 2, 60)
        const capacidadNorm = normalizeCapacidad(b.capacidad)
        const calidadVal = requireEnum(b.calidad ?? 'Apto', 'calidad', ['Apto', 'En inspección', 'Mantenimiento'])
        const rawCodes = optionalString(b.codigos_qr, 2000)
        const qrList = rawCodes
          ? rawCodes.split(/[\s,;]+/).map((s) => s.trim()).filter(Boolean)
          : Array.from({ length: Math.min(cantidad, 100) }, (_, idx) => `${codigoLote}-${String(idx + 1).padStart(3, '0')}`)

        const rows = await sb<unknown[]>('lotes_balones', {
          method: 'POST',
          body: {
            empresa_id: empresaId,
            local_id: b.local_id || null,
            codigo_lote: codigoLote,
            capacidad: capacidadNorm,
            cantidad,
            movimiento: requireEnum(b.movimiento, 'movimiento', ['Entrada', 'Salida']),
            tara_unitaria_kg: tara,
            peso_neto_unitario_kg: neto,
            peso_total_kg: Number((cantidad * (tara + neto)).toFixed(2)),
            calidad: calidadVal,
            codigos_qr: qrList.join(', ').slice(0, 300),
            ultima_prueba: optionalString(b.ultima_prueba, 20) || undefined,
            registrado_por: user.id,
          },
        })

        if (qrList.length > 0) {
          const bruto = Number((tara + neto).toFixed(2))
          const cilPayloads = qrList.map((qr) => ({
            empresa_duena_id: empresaId,
            codigo_qr: qr,
            numero_serie_fabricacion: qr,
            capacidad: capacidadNorm,
            tara_calibrada_kg: tara,
            peso_bruto_actual_kg: bruto,
            estado: 'en_almacen',
            aprobado_calidad: calidadVal === 'Apto',
          }))
          const insertedCils = await sb<Array<{ id: string }>>('cilindros', {
            method: 'POST',
            body: cilPayloads,
          }).catch(() => [])

          if (insertedCils.length > 0) {
            await sb('cilindros_trazabilidad', {
              method: 'POST',
              body: insertedCils.map((c) => ({
                cilindro_id: c.id,
                tipo_evento: 'Llenado y Control de Tara',
                descripcion: `Lote ${codigoLote} · Tara ${tara} kg · Neto ${neto} kg · Calidad: ${calidadVal}`,
                es_conforme: calidadVal === 'Apto',
                peso_registrado_kg: bruto,
              })),
            }).catch(() => {})
          }
        }

        send(req, res, 201, rows[0] ?? null)
        return
      }
      if (req.method === 'PATCH' && id) {
        const b = await readJson(req)
        const patch: Record<string, unknown> = {}
        if (b.codigo_lote !== undefined) patch.codigo_lote = requireString(b.codigo_lote, 'codigo_lote', 2, 60)
        if (b.local_id !== undefined) patch.local_id = b.local_id || null
        if (b.capacidad !== undefined) patch.capacidad = normalizeCapacidad(b.capacidad)
        if (b.cantidad !== undefined) patch.cantidad = Math.round(requireNumber(b.cantidad, 'cantidad', 1, 5000))
        if (b.movimiento !== undefined) patch.movimiento = requireEnum(b.movimiento, 'movimiento', ['Entrada', 'Salida'])
        if (b.tara_unitaria_kg !== undefined) patch.tara_unitaria_kg = requireNumber(b.tara_unitaria_kg, 'tara_unitaria_kg', 0, 200)
        if (b.peso_neto_unitario_kg !== undefined) patch.peso_neto_unitario_kg = requireNumber(b.peso_neto_unitario_kg, 'peso_neto_unitario_kg', 0, 200)
        if (b.peso_total_kg !== undefined) patch.peso_total_kg = requireNumber(b.peso_total_kg, 'peso_total_kg', 0, 1000000)
        if (b.calidad !== undefined) patch.calidad = requireEnum(b.calidad, 'calidad', ['Apto', 'En inspección', 'Mantenimiento'])
        if (b.codigos_qr !== undefined) patch.codigos_qr = optionalString(b.codigos_qr, 300)
        if (b.ultima_prueba) patch.ultima_prueba = optionalString(b.ultima_prueba, 20)

        const rows = await sb<unknown[]>(await scopedById(user, 'lotes_balones', id), {
          method: 'PATCH',
          body: patch,
        })
        send(req, res, 200, rows[0] ?? null)
        return
      }
      if (req.method === 'DELETE' && id) {
        await sb(await scopedById(user, 'lotes_balones', id), { method: 'DELETE', prefer: 'return=minimal' })
        send(req, res, 200, { ok: true })
        return
      }
    }

    // ─── Pedidos (/admin, /panel, /gasero) ───
    const matchPed = pathname.match(/^\/api\/admin\/pedidos(?:\/([^/]+))?$/)
    if (matchPed) {
      const user = await requireAuth(req, req.method === 'PATCH' ? ADMIN_AND_STAFF : MANAGERS)
      const id = matchPed[1]
      if (req.method === 'POST' && !id) {
        const b = await readJson(req)
        const empresaId = await resolveEmpresaId(user, b.empresa_id)
        const total = requireNumber(b.total_pedido_pen ?? 46, 'total_pedido_pen', 1, 100000)
        const cantidad = Math.round(requireNumber(b.cantidad ?? 1, 'cantidad', 1, 100))
        const ticket = optionalString(b.codigo_ticket, 30) || newTicketCode()
        const rows = await sb<Array<{ id: string }>>('pedidos', {
          method: 'POST',
          body: {
            codigo_ticket: ticket,
            empresa_id: empresaId,
            nombre_destinatario: requireString(b.nombre_destinatario, 'nombre_destinatario', 2, 120),
            telefono_contacto: requireString(b.telefono_contacto, 'telefono_contacto', 6, 20),
            ciudad: requireString(b.ciudad ?? 'Puno', 'ciudad', 2, 80),
            direccion_entrega: requireString(b.direccion_entrega, 'direccion_entrega', 4, 300),
            coordenadas: optionalString(b.coordenadas, 120),
            estado: normalizeEstadoPedido(b.estado),
            total_pedido_pen: total,
            metodo_pago: normalizeMetodoPago(b.metodo_pago),
            vacio_recuperado: Boolean(b.vacio_recuperado),
            ...(b.peso_bruto_entrega_kg != null ? { peso_bruto_entrega_kg: requireNumber(b.peso_bruto_entrega_kg, 'peso_bruto_entrega_kg', 0, 500) } : {}),
          },
        })
        const row = rows[0]
        if (row && b.capacidad) {
          await sb('pedido_items', {
            method: 'POST',
            body: {
              pedido_id: row.id,
              capacidad: normalizeCapacidad(b.capacidad),
              cantidad,
              precio_unitario_pen: Number((total / cantidad).toFixed(2)),
              subtotal_pen: total,
            },
          })
        }
        send(req, res, 201, row ?? null)
        return
      }
      if (req.method === 'PATCH' && id) {
        const b = await readJson(req)
        const patch: Record<string, unknown> = {}
        if (b.nombre_destinatario !== undefined) patch.nombre_destinatario = requireString(b.nombre_destinatario, 'nombre_destinatario', 2, 120)
        if (b.telefono_contacto !== undefined) patch.telefono_contacto = requireString(b.telefono_contacto, 'telefono_contacto', 6, 20)
        if (b.ciudad !== undefined) patch.ciudad = requireString(b.ciudad, 'ciudad', 2, 80)
        if (b.direccion_entrega !== undefined) patch.direccion_entrega = requireString(b.direccion_entrega, 'direccion_entrega', 4, 300)
        if (b.coordenadas !== undefined) patch.coordenadas = optionalString(b.coordenadas, 120)
        if (b.estado !== undefined) {
          const est = normalizeEstadoPedido(b.estado)
          patch.estado = est
          if (est === 'entregado') {
            patch.fecha_hora_entrega = new Date().toISOString()
            patch.estado_pago = 'completado' // enum public.estado_pago
          }
        }
        if (b.total_pedido_pen !== undefined) patch.total_pedido_pen = requireNumber(b.total_pedido_pen, 'total_pedido_pen', 1, 100000)
        if (b.metodo_pago !== undefined) patch.metodo_pago = normalizeMetodoPago(b.metodo_pago)
        if (b.vacio_recuperado !== undefined) patch.vacio_recuperado = Boolean(b.vacio_recuperado)
        if (b.tara_entrega_kg !== undefined && b.tara_entrega_kg !== null) patch.tara_entrega_kg = requireNumber(b.tara_entrega_kg, 'tara_entrega_kg', 0, 200)
        if (b.peso_bruto_entrega_kg !== undefined && b.peso_bruto_entrega_kg !== null) patch.peso_bruto_entrega_kg = requireNumber(b.peso_bruto_entrega_kg, 'peso_bruto_entrega_kg', 0, 500)
        if (b.peso_neto_entrega_kg !== undefined && b.peso_neto_entrega_kg !== null) patch.peso_neto_entrega_kg = requireNumber(b.peso_neto_entrega_kg, 'peso_neto_entrega_kg', 0, 500)

        const rows = await sb<unknown[]>(await scopedById(user, 'pedidos', id), { method: 'PATCH', body: patch })
        if (!rows.length) throw new HttpError(404, 'Pedido no encontrado en tu empresa.')

        if (b.capacidad !== undefined || b.cantidad !== undefined) {
          const itemPatch: Record<string, unknown> = {}
          if (b.capacidad !== undefined) itemPatch.capacidad = normalizeCapacidad(b.capacidad)
          if (b.cantidad !== undefined) itemPatch.cantidad = Math.round(requireNumber(b.cantidad, 'cantidad', 1, 100))
          if (b.total_pedido_pen !== undefined) {
            const qty = (itemPatch.cantidad as number) || 1
            const tot = requireNumber(b.total_pedido_pen, 'total_pedido_pen', 1, 100000)
            itemPatch.subtotal_pen = tot
            itemPatch.precio_unitario_pen = Number((tot / qty).toFixed(2))
          }
          await sb(`pedido_items?pedido_id=eq.${encodeURIComponent(id)}`, { method: 'PATCH', body: itemPatch }).catch(() => {})
        }

        send(req, res, 200, rows[0] ?? null)
        return
      }
      if (req.method === 'DELETE' && id) {
        await sb(await scopedById(user, 'pedidos', id), { method: 'DELETE', prefer: 'return=minimal' })
        send(req, res, 200, { ok: true })
        return
      }
    }

    // ─── Endpoints Móvil ───
    if (req.method === 'GET' && pathname === '/api/mobile/empresas') {
      const [empresas, locales, inventario, catalogo] = await Promise.all([
        sb<Array<Record<string, unknown>>>('empresas_distribuidoras?select=id,razon_social,nombre_comercial,ciudad,direccion,telefono_contacto,estado&estado=eq.activo'),
        sb<Array<Record<string, unknown>>>('locales_dispensa?select=id,empresa_id,nombre_local,ciudad,direccion,latitud,longitud,coordenadas,estado&estado=eq.activo'),
        sb<Array<Record<string, unknown>>>('inventario_empresa?select=empresa_id,capacidad,precio_pen,stock'),
        sb<Array<Record<string, unknown>>>('productos_catalogo?select=capacidad,nombre_comercial,precio_venta_pen,peso_neto_gas_kg,tara_promedio_kg,disponible_en_puno&disponible_en_puno=eq.true&order=peso_neto_gas_kg.asc'),
      ])
      send(req, res, 200, { empresas, locales, inventario, catalogo })
      return
    }

    if (req.method === 'POST' && pathname === '/api/mobile/pedidos') {
      const user = await requireAuth(req, ['cliente_comun', ...ADMIN_AND_STAFF])
      const b = await readJson(req)
      const cantidad = Math.round(requireNumber(b.cantidad ?? 1, 'cantidad', 1, 10))
      const capacidad = normalizeCapacidad(b.capacidad ?? '10kg')
      const ticket = newTicketCode()
      const metodoPago = normalizeMetodoPago(b.metodo_pago)
      const empresaId = await resolveEmpresaId(user, b.empresa_id)
      // El total lo calcula el servidor; se ignora cualquier total enviado por el teléfono.
      const precioUnitario = await resolveUnitPrice(empresaId, capacidad)
      const total = Number((precioUnitario * cantidad).toFixed(2))

      const rows = await sb<Array<{ id: string; codigo_ticket: string }>>('pedidos', {
        method: 'POST',
        body: {
          codigo_ticket: ticket,
          cliente_id: user.id,
          empresa_id: empresaId,
          nombre_destinatario: requireString(b.nombre_destinatario, 'nombre_destinatario', 2, 120),
          telefono_contacto: requireString(b.telefono_contacto, 'telefono_contacto', 6, 20),
          ciudad: requireString(b.ciudad ?? 'Puno', 'ciudad', 2, 80),
          direccion_entrega: requireString(b.direccion_entrega, 'direccion_entrega', 4, 300),
          referencia_direccion: optionalString(b.referencia_direccion, 300),
          ...(typeof b.latitud_entrega === 'number' ? { latitud_entrega: b.latitud_entrega } : {}),
          ...(typeof b.longitud_entrega === 'number' ? { longitud_entrega: b.longitud_entrega } : {}),
          ...(typeof b.tiempo_estimado_minutos === 'number' ? { tiempo_estimado_minutos: Math.round(b.tiempo_estimado_minutos) } : {}),
          estado: 'pendiente',
          total_pedido_pen: total,
          metodo_pago: metodoPago,
        },
      })
      const row = rows[0]
      if (row) {
        await sb('pedido_items', {
          method: 'POST',
          body: {
            pedido_id: row.id,
            capacidad,
            cantidad,
            precio_unitario_pen: precioUnitario,
            subtotal_pen: total,
          },
        })
      }
      send(req, res, 201, {
        id: row?.id ?? '',
        codigo_ticket: row?.codigo_ticket ?? ticket,
        total_pedido_pen: total,
        precio_unitario_pen: precioUnitario,
        capacidad,
        cantidad,
      })
      return
    }

    // ─── Vehículos de reparto (mapeado a columnas reales de vehiculos_reparto) ───
    const matchVeh = pathname.match(/^\/api\/admin\/vehiculos(?:\/([^/]+))?$/)
    if (matchVeh) {
      const user = await requireAuth(req, MANAGERS)
      const id = matchVeh[1]
      if (req.method === 'POST' && !id) {
        const b = await readJson(req)
        const empresaId = await resolveEmpresaId(user, b.empresa_id)
        const placa = requireString(b.placa, 'placa', 5, 10).toUpperCase()
        const descParts = [
          optionalString(b.descripcion, 120),
          optionalString(b.nombre_unidad, 80),
          optionalString(b.chofer_asignado, 80),
          optionalString(b.telefono_conductor, 20),
        ].filter(Boolean)
        const uniqueParts = [...new Set(descParts)]
        const descripcion = uniqueParts.join(' · ') || `Unidad ${placa}`

        const rows = await sb<unknown[]>('vehiculos_reparto', {
          method: 'POST',
          body: {
            empresa_id: empresaId,
            placa,
            descripcion,
            activo: b.activo !== undefined ? Boolean(b.activo) : true,
          },
        })
        send(req, res, 201, rows[0] ?? null)
        return
      }
      if (req.method === 'PATCH' && id) {
        const b = await readJson(req)
        const patch: Record<string, unknown> = {}
        if (b.placa !== undefined) patch.placa = requireString(b.placa, 'placa', 5, 10).toUpperCase()
        if (b.descripcion !== undefined || b.nombre_unidad !== undefined || b.chofer_asignado !== undefined) {
          const descParts = [
            optionalString(b.descripcion, 120),
            optionalString(b.nombre_unidad, 80),
            optionalString(b.chofer_asignado, 80),
            optionalString(b.telefono_conductor, 20),
          ].filter(Boolean)
          const uniqueParts = [...new Set(descParts)]
          if (uniqueParts.length > 0) patch.descripcion = uniqueParts.join(' · ')
        }
        if (b.activo !== undefined) patch.activo = Boolean(b.activo)
        const rows = await sb<unknown[]>(await scopedById(user, 'vehiculos_reparto', id), { method: 'PATCH', body: patch })
        send(req, res, 200, rows[0] ?? null)
        return
      }
      if (req.method === 'DELETE' && id) {
        await sb(await scopedById(user, 'vehiculos_reparto', id), { method: 'DELETE', prefer: 'return=minimal' })
        send(req, res, 200, { ok: true })
        return
      }
    }

    // ─── Catálogo de productos ───
    const matchCat = pathname.match(/^\/api\/admin\/catalogo\/([^/]+)$/)
    if (matchCat?.[1]) {
      await requireAuth(req, MANAGERS)
      const id = matchCat[1]
      if (req.method === 'PATCH') {
        const b = await readJson(req)
        const patch: Record<string, unknown> = {}
        if (b.precio_venta_pen !== undefined) patch.precio_venta_pen = requireNumber(b.precio_venta_pen, 'precio_venta_pen', 1, 10000)
        if (b.nombre_comercial !== undefined) patch.nombre_comercial = requireString(b.nombre_comercial, 'nombre_comercial', 2, 80)
        if (b.disponible_en_puno !== undefined) patch.disponible_en_puno = Boolean(b.disponible_en_puno)
        const rows = await sb<unknown[]>(`productos_catalogo?id=eq.${encodeURIComponent(id)}`, { method: 'PATCH', body: patch })
        send(req, res, 200, rows[0] ?? null)
        return
      }
    }

    // ─── Incidencias (/gasero, /panel, /admin) ───
    const matchInc = pathname.match(/^\/api\/incidencias(?:\/([^/]+))?$/)
    if (matchInc) {
      const user = await requireAuth(req, ADMIN_AND_STAFF)
      const id = matchInc[1]
      if (req.method === 'POST' && !id) {
        const b = await readJson(req)
        const empresaId = await resolveEmpresaId(user, b.empresa_id)
        const tipo = optionalString(b.tipo, 60)
        const descRaw = requireString(b.descripcion, 'descripcion', 3, 1900)
        const descripcion = tipo ? `[${tipo}] ${descRaw}` : descRaw
        const finalDesc = descripcion.length < 5 ? `${descripcion} (reportado)` : descripcion

        const rows = await sb<unknown[]>('incidencias', {
          method: 'POST',
          body: {
            empresa_id: empresaId,
            responsable_id: user.id,
            descripcion: finalDesc,
            estado: requireEnum(b.estado ?? 'abierta', 'estado', ['abierta', 'resuelta']),
          },
        })
        send(req, res, 201, rows[0] ?? null)
        return
      }
      if (req.method === 'PATCH' && id) {
        const b = await readJson(req)
        const patch: Record<string, unknown> = {}
        if (b.estado !== undefined) patch.estado = requireEnum(b.estado, 'estado', ['abierta', 'resuelta'])
        if (b.descripcion !== undefined) patch.descripcion = requireString(b.descripcion, 'descripcion', 5, 2000)
        const rows = await sb<unknown[]>(await scopedById(user, 'incidencias', id), { method: 'PATCH', body: patch })
        send(req, res, 200, rows[0] ?? null)
        return
      }
      if (req.method === 'DELETE' && id) {
        await sb(await scopedById(user, 'incidencias', id), { method: 'DELETE', prefer: 'return=minimal' })
        send(req, res, 200, { ok: true })
        return
      }
    }

    send(req, res, 404, { error: 'Ruta no encontrada' })
  } catch (err) {
    const status = err instanceof HttpError ? err.status : 500
    const message = err instanceof Error ? err.message : 'Error interno del servidor'
    send(req, res, status, { error: message })
  }
})

server.listen(PORT, () => {
  console.log(`SYSGAS Backend (TypeScript) escuchando en http://localhost:${PORT}`)
})
