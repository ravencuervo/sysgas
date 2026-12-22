/**
 * Repara texto UTF-8 que se guardó leído como Windows-1252 ("BalÃ³n" → "Balón").
 * Si el texto no tiene ese patrón, o no se decodifica limpio, se devuelve igual.
 */
const CP1252 = '€\u0081‚ƒ„…†‡ˆ‰Š‹Œ\u008DŽ\u008F\u0090‘’“”•–—˜™š›œ\u009DžŸ'
const decoder = new TextDecoder('utf-8', { fatal: true })

function decodeOnce(value: string): string | null {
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

export function repairText(value: string): string {
  let out = value
  for (let pass = 0; pass < 2 && /[ÃÂ]/.test(out); pass++) {
    const next = decodeOnce(out)
    if (next === null) break
    out = next
  }
  return out
}

/** Aplica repairText a todos los textos de un valor JSON (objetos y listas anidados). */
export function deepRepair<T>(value: T): T {
  if (typeof value === 'string') return repairText(value) as T
  if (Array.isArray(value)) return value.map((v) => deepRepair(v)) as T
  if (value && typeof value === 'object') {
    const out: Record<string, unknown> = {}
    for (const [k, v] of Object.entries(value as Record<string, unknown>)) out[k] = deepRepair(v)
    return out as T
  }
  return value
}
