import { useRef, useState } from 'react'
import { JourneySlot } from './CylinderJourney.jsx'
import { plateau, useStickyProgress } from '../hooks/useStickyProgress'
import './LifecycleTimeline.css'

const STEPS = [
  {
    num: '01',
    title: 'Elige tu balón en segundos',
    desc: 'Selecciona la capacidad que necesitas (5 kg, 10 kg o 45 kg) e ingresa tu dirección sin registros complicados.',
    meta: '30 segundos',
    tag: 'PASO 01',
    telemetry: 'Seleccionando capacidad · 5 kg / 10 kg',
    shape: 0,
    zoom: 0,
  },
  {
    num: '02',
    title: 'Tu repartidor va en camino',
    desc: 'El sistema asigna de inmediato el pedido a la unidad en ruta más cercana a tu hogar con seguimiento activo.',
    meta: '~25 minutos',
    tag: 'PASO 02',
    telemetry: 'Balón 10 kg asignado · En camino',
    shape: 1,
    zoom: 0,
  },
  {
    num: '03',
    title: 'Pesaje y prueba en tu puerta',
    desc: 'El despachador pesa el cilindro con balanza digital frente a ti y escaneas el QR para verificar el sello hermético.',
    meta: 'Peso registrado',
    tag: 'PASO 03',
    telemetry: 'Sello QR y peso exacto verificados',
    shape: 1,
    zoom: 0.55,
  },
]

function StepsScrolly() {
  const trackRef = useRef(null)
  const slotRef = useRef(null)
  const [active, setActive] = useState(0)
  const [progress, setProgress] = useState(0)
  const last = STEPS.length - 1

  useStickyProgress(trackRef, (p) => {
    const s = plateau(p * last, 0.52)
    const idx = Math.min(last, Math.max(0, Math.round(s)))
    if (slotRef.current) {
      const st = STEPS[idx]
      slotRef.current.dataset.shape = String(st.shape)
      slotRef.current.dataset.zoom = String(st.zoom)
    }
    setActive((a) => (a === idx ? a : idx))
    setProgress(p)
  })

  const jumpTo = (idx) => {
    const el = trackRef.current
    if (!el) return
    const span = el.offsetHeight - window.innerHeight
    const top = el.getBoundingClientRect().top + window.scrollY
    window.scrollTo({ top: top + (span * idx) / last, behavior: 'smooth' })
  }

  const current = STEPS[active] || STEPS[0]

  return (
    <div className="sj-track" ref={trackRef}>
      <div className="sj-sticky">
        <div className="container sj-stage">
          <div className="sj-copy">
            <div>
              <h2 className="section-title">Tu gas en casa en 3 simples pasos.</h2>
              <p className="section-desc">
                Sin formularios interminables ni incertidumbre. Transparencia total desde que haces tu pedido hasta que lo instalamos en tu cocina.
              </p>
            </div>

            <div className="sj-list">
              {STEPS.map((step, idx) => (
                <button
                  key={step.num}
                  type="button"
                  className={`sj-item ${idx === active ? 'is-active' : idx < active ? 'is-done' : ''}`}
                  onClick={() => jumpTo(idx)}
                >
                  <span className="sj-item__num">{step.num}</span>
                  <span className="sj-item__body">
                    <span className="sj-item__head">
                      <strong className="sj-item__title">{step.title}</strong>
                      <span className="sj-item__meta">{step.meta}</span>
                    </span>
                    <span className="sj-item__desc">{step.desc}</span>
                  </span>
                </button>
              ))}
            </div>

            <div className="sj-actions">
              <a href="#app-movil" className="btn btn-primary">
                <span>Pedir Mi Balón Ahora</span>
                <i className="bi bi-arrow-right" />
              </a>
            </div>
          </div>

          <div className="sj-slot-col">
            <JourneySlot
              slotRef={slotRef}
              className="sj-slot"
              label="Recorrido de entrega"
              data-shape="0"
              data-zoom="0"
            />
            <div className="sj-telemetry">
              <span className="sj-telemetry__left">
                <span className="sj-telemetry__dot" />
                <span className="sj-telemetry__tag">{current.tag}</span>
                <span className="sj-telemetry__text">{current.telemetry}</span>
              </span>
              <span className="sj-telemetry__step">{current.num}/03</span>
            </div>
            <div className="sj-bar">
              <div className="sj-bar__fill" style={{ transform: `scaleX(${Math.max(0.08, progress)})` }} />
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}

export default function LifecycleTimeline({ journey = false }) {
  return (
    <section className={`section px-steps section--smoke ${journey ? 'sj-section' : ''}`} id="como-funciona">
      {journey ? (
        <StepsScrolly />
      ) : (
        <div className="container">
          <div className="px-steps__intro">
            <div className="px-steps__header reveal">
              <h2 className="section-title">Tu gas en casa en 3 simples pasos.</h2>
              <p className="section-desc">
                Sin formularios interminables ni incertidumbre. Transparencia total desde que haces tu pedido hasta que lo instalamos en tu cocina.
              </p>
            </div>
            <JourneySlot className="px-steps__slot" label="En camino a tu casa" />
          </div>

          <div className="px-steps__grid">
            {STEPS.map((step, idx) => (
              <div
                key={step.num}
                className={`px-steps__item reveal reveal-delay-${idx + 1}`}
              >
                <div className="px-steps__top">
                  <span className="px-steps__num">{step.num}</span>
                  <span className="px-steps__meta">{step.meta}</span>
                </div>
                <h3 className="px-steps__title">{step.title}</h3>
                <p className="px-steps__desc">{step.desc}</p>
              </div>
            ))}
          </div>

          <div className="px-steps__cta reveal reveal-delay-4">
            <a href="#app-movil" className="btn btn-primary">
              <span>Pedir Mi Balón Ahora</span>
              <i className="bi bi-arrow-right" />
            </a>
          </div>
        </div>
      )}
    </section>
  )
}
