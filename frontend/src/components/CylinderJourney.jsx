import { lazy, Suspense, useEffect, useRef, useState } from 'react'
import { createPortal } from 'react-dom'
import Lenis from 'lenis'
import './CylinderJourney.css'
import './ScrollyJourney.css'

const GasCylinderModel = lazy(() => import('./GasCylinderModel.jsx'))

const clamp = (v) => Math.min(1, Math.max(0, v))
const lerp = (a, b, t) => a + (b - a) * t
const easeInOut = (t) => (t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2)
const HOLD = 0.2 // fracción del tramo en que el balón se queda "aterrizado" en cada puerto

/** Puerto donde aterriza el balón dentro de una sección. */
export function JourneySlot({ className = '', label, slotRef, children, ...rest }) {
  return (
    <div ref={slotRef} className={`journey-slot ${className}`} data-journey-slot aria-hidden="true" {...rest}>
      <span className="journey-slot__corner journey-slot__corner--tl" />
      <span className="journey-slot__corner journey-slot__corner--tr" />
      <span className="journey-slot__corner journey-slot__corner--bl" />
      <span className="journey-slot__corner journey-slot__corner--br" />
      {label ? <span className="journey-slot__label">{label}</span> : null}
      {children}
    </div>
  )
}

/**
 * Balón 3D que acompaña el scroll: viaja de un puerto [data-journey-slot] al siguiente,
 * bajando con la página, girando según la velocidad de scroll y aterrizando en cada sección.
 */
export default function CylinderJourney() {
  const layerRef = useRef(null)
  const spinRef = useRef(0)
  const shapeRef = useRef(1)
  const zoomRef = useRef(0)
  const [base, setBase] = useState(0)

  useEffect(() => {
    const lenis = new Lenis({ lerp: 0.09, anchors: { offset: -80 } })
    document.documentElement.classList.add('has-journey')
    let raf = 0
    let lastY = window.scrollY
    let landed = null

    const measureBase = () => {
      const first = document.querySelector('[data-journey-slot]')
      if (first) setBase(Math.round(first.getBoundingClientRect().height))
    }
    measureBase()
    window.addEventListener('resize', measureBase)

    const update = () => {
      const layer = layerRef.current
      const els = [...document.querySelectorAll('[data-journey-slot]')]
      const rects = els.map((el) => el.getBoundingClientRect())
      const size0 = layer?.offsetHeight || 0
      if (!layer || !rects.length || !size0) return

      const vh = window.innerHeight
      const y = window.scrollY
      // Scroll en el que cada puerto queda centrado en pantalla
      const keys = rects.map((r) => Math.max(0, r.top + y + r.height / 2 - vh / 2))

      let i = 0
      while (i < keys.length - 1 && y > keys[i + 1]) i++
      const j = Math.min(i + 1, rects.length - 1)
      const raw = j === i ? 0 : clamp((y - keys[i]) / (keys[j] - keys[i] || 1))
      const e = easeInOut(clamp((raw - HOLD) / (1 - 2 * HOLD)))

      const a = rects[i]
      const b = rects[j]
      const cx = lerp(a.left + a.width / 2, b.left + b.width / 2, e)
      const cy = lerp(a.top + a.height / 2, b.top + b.height / 2, e)
      const size = lerp(a.height, b.height, e)
      const tilt = Math.sin(Math.PI * e) * (b.left > a.left ? 10 : -10)

      layer.style.transform =
        `translate3d(${cx - size0 / 2}px, ${cy - size0 / 2}px, 0) scale(${size / size0}) rotate(${tilt}deg)`

      // Forma (capacidad) y zoom al QR declarados por cada puerto
      const shapeOf = (el) => (el.dataset.shape !== undefined ? Number(el.dataset.shape) : 1)
      const zoomOf = (el) => Number(el.dataset.zoom || 0)
      shapeRef.current = lerp(shapeOf(els[i]), shapeOf(els[j]), e)
      zoomRef.current = lerp(zoomOf(els[i]), zoomOf(els[j]), e)

      // Giro proporcional a la velocidad de scroll
      spinRef.current += (y - lastY) * 0.00045
      lastY = y

      // Puerto activo (aterrizado)
      const now = e <= 0.001 ? els[i] : e >= 0.999 ? els[j] : null
      if (now !== landed) {
        landed?.removeAttribute('data-landed')
        now?.setAttribute('data-landed', '')
        landed = now
      }
    }

    const tick = (t) => {
      lenis.raf(t)
      update()
      raf = requestAnimationFrame(tick)
    }
    raf = requestAnimationFrame(tick)

    return () => {
      cancelAnimationFrame(raf)
      window.removeEventListener('resize', measureBase)
      landed?.removeAttribute('data-landed')
      lenis.destroy()
      document.documentElement.classList.remove('has-journey')
    }
  }, [])

  return createPortal(
    <div
      ref={layerRef}
      className="journey"
      style={{ width: base || 420, height: base || 420 }}
      aria-hidden="true"
    >
      <Suspense fallback={null}>
        <GasCylinderModel spinRef={spinRef} shapeRef={shapeRef} zoomRef={zoomRef} />
      </Suspense>
    </div>,
    document.body,
  )
}
