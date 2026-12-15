import { useEffect, useRef, useState } from 'react'

const reduced = () =>
  typeof window !== 'undefined' && window.matchMedia?.('(prefers-reduced-motion: reduce)').matches

/** Número que cuenta desde su valor anterior hasta el nuevo (ease-out, ~700ms). */
export default function CountUp({ value, format = (n) => Math.round(n).toLocaleString('es-PE'), duration = 700 }) {
  const target = Number(value) || 0
  const [shown, setShown] = useState(reduced() ? target : 0)
  const from = useRef(shown)

  useEffect(() => {
    if (reduced()) {
      from.current = target
      setShown(target)
      return undefined
    }
    const start = performance.now()
    const origin = from.current
    let raf = 0
    const step = (now) => {
      const t = Math.min(1, (now - start) / duration)
      const eased = 1 - Math.pow(1 - t, 4)
      const v = origin + (target - origin) * eased
      from.current = v
      setShown(v)
      if (t < 1) raf = requestAnimationFrame(step)
    }
    raf = requestAnimationFrame(step)
    return () => cancelAnimationFrame(raf)
  }, [target, duration])

  return (
    <span className="sys-countup" aria-label={format(target)}>
      <span aria-hidden="true">{format(shown)}</span>
    </span>
  )
}
