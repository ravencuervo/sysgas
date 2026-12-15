import { useRef, useState } from 'react'
import MorphIcon from './MorphIcon.jsx'
import { JourneySlot } from './CylinderJourney.jsx'
import { plateau, useStickyProgress } from '../hooks/useStickyProgress'
import './ValueProposition.css'

const FEATURES = [
  {
    baseIcon: 'bi-speedometer',
    activeIcon: 'bi-speedometer2',
    title: 'Registro de peso en la entrega',
    desc: 'Consulta la tara y el peso registrado por el repartidor al entregar tu balón.',
    highlight: 'Peso neto calculado',
    tag: 'BALANZA DIGITAL',
    telemetry: 'Tara 11.2 kg + Gas 10.0 kg = 21.2 kg',
    shape: 1,
    zoom: 0,
  },
  {
    baseIcon: 'bi-shield-check',
    activeIcon: 'bi-shield-fill-check',
    title: 'Historial del balón',
    desc: 'Consulta los eventos de llenado, inspección y entrega registrados por la distribuidora.',
    highlight: 'Consulta mediante QR',
    tag: 'PASAPORTE QR',
    telemetry: 'Prueba hidrostática vigente · Apto',
    shape: 1,
    zoom: 0.65,
  },
  {
    baseIcon: 'bi-lightning-charge',
    activeIcon: 'bi-lightning-charge-fill',
    title: 'Despacho rápido a tu zona',
    desc: 'La empresa recibe tu pedido y asigna un repartidor para coordinar la entrega.',
    highlight: 'Atención según cobertura',
    tag: 'COBERTURA LOCAL',
    telemetry: 'Distribuidora más cercana asignada',
    shape: 1,
    zoom: 0,
  },
]

function ValueScrolly() {
  const trackRef = useRef(null)
  const slotRef = useRef(null)
  const [active, setActive] = useState(0)
  const [progress, setProgress] = useState(0)
  const last = FEATURES.length - 1

  useStickyProgress(trackRef, (p) => {
    const s = plateau(p * last, 0.52)
    const idx = Math.min(last, Math.max(0, Math.round(s)))
    if (slotRef.current) {
      const f = FEATURES[idx]
      slotRef.current.dataset.shape = String(f.shape)
      slotRef.current.dataset.zoom = String(f.zoom)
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

  const current = FEATURES[active] || FEATURES[0]

  return (
    <div className="sj-track" ref={trackRef}>
      <div className="sj-sticky">
        <div className="container sj-stage sj-stage--flip">
          <div className="sj-slot-col">
            <JourneySlot
              slotRef={slotRef}
              className="sj-slot"
              label="Seguridad certificada"
              data-shape="1"
              data-zoom="0"
            />
            <div className="sj-telemetry">
              <span className="sj-telemetry__left">
                <span className="sj-telemetry__dot" />
                <span className="sj-telemetry__tag">{current.tag}</span>
                <span className="sj-telemetry__text">{current.telemetry}</span>
              </span>
              <span className="sj-telemetry__step">0{active + 1}/03</span>
            </div>
            <div className="sj-bar">
              <div className="sj-bar__fill" style={{ transform: `scaleX(${Math.max(0.08, progress)})` }} />
            </div>
          </div>

          <div className="sj-copy">
            <div>
              <h2 className="section-title">La diferencia está en la tranquilidad.</h2>
              <p className="section-desc">
                Diseñado desde cero para que nunca más tengas dudas sobre la duración de tu balón ni sobre la seguridad de tu familia.
              </p>
            </div>

            <div className="sj-list">
              {FEATURES.map((item, idx) => (
                <button
                  key={item.title}
                  type="button"
                  className={`sj-item ${idx === active ? 'is-active' : idx < active ? 'is-done' : ''}`}
                  onClick={() => jumpTo(idx)}
                >
                  <span className="sj-item__icon">
                    <MorphIcon base={item.baseIcon} active={item.activeIcon} />
                  </span>
                  <span className="sj-item__body">
                    <span className="sj-item__head">
                      <strong className="sj-item__title">{item.title}</strong>
                      <span className="sj-item__meta">{item.highlight}</span>
                    </span>
                    <span className="sj-item__desc">{item.desc}</span>
                  </span>
                </button>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}

export default function ValueProposition({ journey = false }) {
  return (
    <section className={`section px-value section--white ${journey ? 'sj-section' : ''}`} id="capacidades">
      {journey ? (
        <ValueScrolly />
      ) : (
        <div className="container">
          <div className="px-value__layout">
            <div className="px-value__header reveal">
              <h2 className="section-title">La diferencia está en la tranquilidad.</h2>
              <p className="section-desc">
                Diseñado desde cero para que nunca más tengas dudas sobre la duración de tu balón ni sobre la seguridad de tu familia.
              </p>
              <JourneySlot className="px-value__slot" label="Seguridad certificada" />
            </div>

            <div className="px-value__list">
              {FEATURES.map((item, idx) => (
                <div
                  key={item.title}
                  className={`px-value__row reveal reveal-delay-${idx + 1}`}
                >
                  <MorphIcon
                    base={item.baseIcon}
                    active={item.activeIcon}
                    className="px-value__icon"
                  />
                  <div className="px-value__content">
                    <div className="px-value__row-head">
                      <h3 className="px-value__title">{item.title}</h3>
                      <span className="px-value__highlight">{item.highlight}</span>
                    </div>
                    <p className="px-value__desc">{item.desc}</p>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </section>
  )
}
