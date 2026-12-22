import { useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { useSession } from '../hooks/useSession'
import { JourneySlot } from './CylinderJourney.jsx'
import { plateau, useStickyProgress } from '../hooks/useStickyProgress'
import './ContactCTA.css'

const CAPACITIES = [
  { label: '5 kg', shape: 0, note: 'Portátil · Ideal para espacios compactos' },
  { label: '10 kg', shape: 1, note: 'Familiar · El más pedido en hogar' },
  { label: '45 kg', shape: 2, note: 'Industrial · Negocios y restaurantes' },
]

const ORDER_CHANNELS = [
  {
    icon: 'bi-android2',
    title: 'Descarga la app para Android',
    desc: 'Instala la app oficial, crea tu cuenta y marca tu casa en el mapa para que el repartidor llegue al punto exacto.',
    tag: 'APP ANDROID',
  },
  {
    icon: 'bi-geo-alt-fill',
    title: 'Distribuidora asignada por zona',
    desc: 'La app te muestra las distribuidoras con stock disponible en tu ciudad y distrito.',
    tag: 'STOCK REAL',
  },
  {
    icon: 'bi-receipt',
    title: 'Seguimiento en tu celular',
    desc: 'Sigue tu entrega en vivo, revisa el peso registrado en tu puerta y consulta tu historial desde la app.',
    tag: 'TRAZABILIDAD',
  },
]

function shapeFromCapacity(cap) {
  const found = CAPACITIES.find((c) => c.label === cap)
  return found ? found.shape : 1
}

function ContactScrolly({ selectedCapacity, onSelectCapacity, session }) {
  const trackRef = useRef(null)
  const slotRef = useRef(null)
  const [active, setActive] = useState(0)
  const [progress, setProgress] = useState(0)
  const last = ORDER_CHANNELS.length - 1
  const capShape = shapeFromCapacity(selectedCapacity)

  useStickyProgress(trackRef, (p) => {
    const s = plateau(p * last, 0.52)
    const idx = Math.min(last, Math.max(0, Math.round(s)))
    if (slotRef.current) {
      slotRef.current.dataset.shape = String(shapeFromCapacity(selectedCapacity))
      slotRef.current.dataset.zoom = idx === 2 ? '0.35' : '0'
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

  const handleCapacity = (cap) => {
    if (onSelectCapacity) onSelectCapacity(cap.label)
    if (slotRef.current) slotRef.current.dataset.shape = String(cap.shape)
  }

  const current = ORDER_CHANNELS[active] || ORDER_CHANNELS[0]
  const currentCap = CAPACITIES.find((c) => c.label === selectedCapacity) || CAPACITIES[1]

  return (
    <div className="sj-track sj-track--short" ref={trackRef}>
      <div className="sj-sticky">
        <div className="container sj-stage">
          <div className="sj-copy">
            <div>
              <h2 className="section-title">Pide tu balón desde la app SYSGAS.</h2>
              <p className="section-desc">
                Los clientes piden su balón solo desde la app para Android. La web es para distribuidoras, repartidores y administración: allí se asignan los repartidores y se registra el peso en tu puerta.
              </p>
            </div>

            <div className="sj-cap-pills" role="group" aria-label="Elegir capacidad de balón">
              {CAPACITIES.map((cap) => (
                <button
                  key={cap.label}
                  type="button"
                  className={`sj-cap-pill ${selectedCapacity === cap.label ? 'is-active' : ''}`}
                  onClick={() => handleCapacity(cap)}
                >
                  Balón {cap.label}
                </button>
              ))}
            </div>

            <div className="sj-list">
              {ORDER_CHANNELS.map((item, idx) => (
                <button
                  key={item.title}
                  type="button"
                  className={`sj-item ${idx === active ? 'is-active' : idx < active ? 'is-done' : ''}`}
                  onClick={() => jumpTo(idx)}
                >
                  <span className="sj-item__icon">
                    <i className={`bi ${item.icon}`} />
                  </span>
                  <span className="sj-item__body">
                    <span className="sj-item__head">
                      <strong className="sj-item__title">{item.title}</strong>
                    </span>
                    <span className="sj-item__desc">{item.desc}</span>
                  </span>
                </button>
              ))}
            </div>

            <div className="sj-actions">
              {session ? (
                <Link to="/panel" className="btn btn-primary">
                  <span>Ir a mi panel</span>
                  <i className="bi bi-arrow-right" />
                </Link>
              ) : (
                <>
                  <a href="/downloads/sysgas-app.apk" download="SYSGAS.apk" className="btn btn-primary">
                    <i className="bi bi-android2" />
                    <span>Descargar la app</span>
                    <i className="bi bi-download" />
                  </a>
                  <Link to="/login" className="px-cta__secondary-link">
                    Acceso para distribuidoras y repartidores
                  </Link>
                </>
              )}
            </div>
          </div>

          <div className="sj-slot-col">
            <JourneySlot
              slotRef={slotRef}
              className="sj-slot"
              label={`Balón ${currentCap.label} · Listo para despacho`}
              data-shape={String(capShape)}
              data-zoom="0"
            />
            <div className="sj-telemetry">
              <span className="sj-telemetry__left">
                <span className="sj-telemetry__dot" />
                <span className="sj-telemetry__tag">{current.tag}</span>
                <span className="sj-telemetry__text">{currentCap.label} · {currentCap.note}</span>
              </span>
              <span className="sj-telemetry__step">0{active + 1}/03</span>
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

export default function ContactCTA({ selectedCapacity = '10 kg', onSelectCapacity, journey = false }) {
  const session = useSession()

  return (
    <section className={`section px-cta section--smoke ${journey ? 'sj-section' : ''}`} id="contacto">
      {journey ? (
        <ContactScrolly
          selectedCapacity={selectedCapacity}
          onSelectCapacity={onSelectCapacity}
          session={session}
        />
      ) : (
        <div className="container">
          <div className="px-cta__layout">
            <div className="px-cta__header reveal">
              <h2 className="section-title">Pide tu balón desde la app SYSGAS.</h2>
              <p className="section-desc">
                Los clientes piden su balón solo desde la app para Android. La web es para distribuidoras, repartidores y administración: allí se asignan los repartidores y se registra el peso en tu puerta.
              </p>
              {selectedCapacity && (
                <p className="px-cta__selected-note">
                  Capacidad seleccionada en catálogo: <strong>{selectedCapacity}</strong>
                </p>
              )}
              <div className="px-cta__actions">
                {session ? (
                  <Link to="/panel" className="btn btn-primary">
                    <span>Ir a mi panel</span>
                    <i className="bi bi-arrow-right" />
                  </Link>
                ) : (
                  <>
                    <a href="/downloads/sysgas-app.apk" download="SYSGAS.apk" className="btn btn-primary">
                      <i className="bi bi-android2" />
                      <span>Descargar la app</span>
                      <i className="bi bi-download" />
                    </a>
                    <Link to="/login" className="px-cta__secondary-link">
                      Acceso para distribuidoras y repartidores
                    </Link>
                  </>
                )}
              </div>
              <JourneySlot className="px-cta__slot" label="Listo para tu cocina" />
            </div>

            <div className="px-cta__list">
              {ORDER_CHANNELS.map((item, idx) => (
                <div key={item.title} className={`px-cta__item reveal reveal-delay-${idx + 1}`}>
                  <i className={`bi ${item.icon} px-cta__item-icon`} />
                  <div>
                    <h3 className="px-cta__item-title">{item.title}</h3>
                    <p className="px-cta__item-desc">{item.desc}</p>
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
