/**
 * Repara texto UTF-8 que se guardó leído como Windows-1252 ("BalÃ³n" → "Balón").
 * Si el texto no tiene ese patrón, o no se decodifica limpio, se devuelve igual.
 */
const CP1252 = '€\u0081‚ƒ„…†‡ˆ‰Š‹Œ\u008DŽ\u008F\u0090‘’“”•–—˜™š›œ\u009DžŸ'
const decoder = new TextDecoder('utf-8', { fatal: true })
const BROKEN = /[ÃÂ]/

function decodeOnce(value) {
  const bytes = new Uint8Array(value.length)
  for (let i = 0; i < value.length; i++) {
    const code = value.charCodeAt(i)
    if (code < 0x100) {
      bytes[i] = code
      continue
    }
    const idx = CP1252.indexOf(value.charAt(i))
    if (idx < 0) return null
    bytes[i] = 0x80 + idx
  }
  try {
    return decoder.decode(bytes)
  } catch {
    return null
  }
}

export function repairText(value) {
  if (typeof value !== 'string') return value
  let out = value
  for (let pass = 0; pass < 2 && BROKEN.test(out); pass++) {
    const next = decodeOnce(out)
    if (next === null) break
    out = next
  }
  return out
}

/** Aplica repairText a todos los textos de un valor JSON (objetos y listas anidados). */
export function deepRepair(value) {
  if (typeof value === 'string') return repairText(value)
  if (Array.isArray(value)) return value.map(deepRepair)
  if (value && typeof value === 'object') {
    const out = {}
    for (const [k, v] of Object.entries(value)) out[k] = deepRepair(v)
    return out
  }
  return value
}

/**
 * fetch para el cliente de Supabase: si una respuesta JSON trae acentos mal codificados,
 * la devuelve reparada. Las demás respuestas pasan intactas.
 */
export async function repairingFetch(input, init) {
  const res = await fetch(input, init)
  const type = res.headers.get('content-type') || ''
  if (!type.includes('json')) return res
  const text = await res.clone().text()
  if (!BROKEN.test(text)) return res
  try {
    const fixed = JSON.stringify(deepRepair(JSON.parse(text)))
    return new Response(fixed, { status: res.status, statusText: res.statusText, headers: res.headers })
  } catch {
    return res
  }
}
