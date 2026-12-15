// Store global de notificaciones flotantes (estilo Sonner).
// Uso: import { toast } from '../lib/toast'
//      toast.success('Pedido creado') · toast.error('Falló') · toast('Texto')

const listeners = new Set()
let toasts = []
let seq = 0

const DEFAULT_DURATION = { success: 4000, info: 4000, warning: 5500, error: 6500, loading: Infinity }

function emit() {
  for (const fn of listeners) fn(toasts)
}

function push(type, message, opts = {}) {
  const id = opts.id ?? `t${++seq}`
  const item = {
    id,
    type,
    message,
    description: opts.description,
    action: opts.action,
    duration: opts.duration ?? DEFAULT_DURATION[type] ?? 4000,
    createdAt: Date.now(),
  }
  const exists = toasts.some((t) => t.id === id)
  toasts = exists ? toasts.map((t) => (t.id === id ? item : t)) : [...toasts, item].slice(-5)
  emit()
  return id
}

/** Clasifica un texto heredado ("Error: …") para elegir el tipo de toast. */
function auto(message, opts) {
  const isError = /^error\b/i.test(String(message))
  return push(isError ? 'error' : 'success', message, opts)
}

export function toast(message, opts) {
  return push('info', message, opts)
}
toast.success = (m, o) => push('success', m, o)
toast.error = (m, o) => push('error', m, o)
toast.warning = (m, o) => push('warning', m, o)
toast.info = (m, o) => push('info', m, o)
toast.loading = (m, o) => push('loading', m, o)
toast.auto = auto
toast.dismiss = (id) => {
  toasts = id == null ? [] : toasts.filter((t) => t.id !== id)
  emit()
}
/** Muestra "cargando" mientras la promesa corre y lo cambia a éxito o error. */
toast.promise = async (promise, { loading, success, error }) => {
  const id = push('loading', loading)
  try {
    const result = await promise
    push('success', typeof success === 'function' ? success(result) : success, { id })
    return result
  } catch (err) {
    push('error', typeof error === 'function' ? error(err) : error || err.message, { id })
    throw err
  }
}

export function subscribe(fn) {
  listeners.add(fn)
  fn(toasts)
  return () => listeners.delete(fn)
}
