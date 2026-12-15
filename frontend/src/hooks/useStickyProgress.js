import { useEffect, useRef } from 'react'

/**
 * Avance (0..1) del scroll a través de una pista con contenido sticky.
 * Llama a onProgress en cada frame en que cambia; sin estado de React para no re-renderizar.
 */
export function useStickyProgress(trackRef, onProgress, enabled = true) {
  const cb = useRef(onProgress)
  useEffect(() => {
    cb.current = onProgress
  }, [onProgress])

  useEffect(() => {
    if (!enabled) return undefined
    let raf = 0
    let last = -1
    const tick = () => {
      const el = trackRef.current
      if (el) {
        const r = el.getBoundingClientRect()
        const span = Math.max(1, r.height - window.innerHeight)
        const p = Math.min(1, Math.max(0, -r.top / span))
        if (Math.abs(p - last) > 0.0005) {
          last = p
          cb.current(p)
        }
      }
      raf = requestAnimationFrame(tick)
    }
    raf = requestAnimationFrame(tick)
    return () => cancelAnimationFrame(raf)
  }, [trackRef, enabled])
}

/** Mantiene cada valor entero un rato antes de pasar al siguiente (mesetas). */
export function plateau(v, hold = 0.5) {
  const i = Math.floor(v)
  const t = v - i
  const a = hold / 2
  const k = Math.min(1, Math.max(0, (t - a) / (1 - hold)))
  const eased = k < 0.5 ? 4 * k * k * k : 1 - Math.pow(-2 * k + 2, 3) / 2
  return i + eased
}
