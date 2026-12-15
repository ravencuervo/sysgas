import { lazy, useRef, useState } from 'react'
import AffiliationModal from './AffiliationModal.jsx'
import Lazy3DStage from './Lazy3DStage.jsx'
import MorphIcon from './MorphIcon.jsx'
import { JourneySlot } from './CylinderJourney.jsx'
import { plateau, useStickyProgress } from '../hooks/useStickyProgress'
import './EnterpriseSection.css'

const EnterpriseTruck3D = lazy(() => import('./EnterpriseTruck3D.jsx'))

const ENTERPRISE_MODULES = [
  {
    base: 'bi-truck',
    active: 'bi-truck-front-fill',
    title: 'Despacho y telemetría en ruta',
    desc: 'Asigna pedidos a tus repartidores y controla vehículos, zonas y entregas activas en tiempo real.',
    bullets: ['Asignación de repartidor y vehículo', 'Ubicación durante la entrega', 'Registro de vehículos y fotos'],
    tag: 'FLOTA B2B',
    telemetry: 'Unidad en ruta · 10 kg despachado',
    shape: 1,
    zoom: 0,
  },
  {
    base: 'bi-qr-code',
    active: 'bi-qr-code-scan',
    title: 'Trazabilidad anti-pérdidas',
    desc: 'Cada balón tiene serie y QR único para auditar lotes, tara de fábrica y retorno de envases vacíos.',
    bullets: ['Registro de balones vacíos recuperados', 'Fecha de prueba y tara de fábrica', 'Auditoría de inventario'],
    tag: 'AUDITORÍA QR',
    telemetry: 'Lote trazado · Vacío recuperado',
    shape: 1,
    zoom: 0.5,
  },
  {
    base: 'bi-receipt',
    active: 'bi-receipt-cutoff',
    title: 'Panel web de reparto y cobros',
    desc: 'Gestiona cargas domésticas e industriales (45 kg), valida el peso en puerta y emite notas de venta.',
    bullets: ['Validación de peso antes de cobrar', 'Nota de venta interna', 'Reporte de cobros registrados'],
    tag: 'INDUSTRIAL 45 KG',
    telemetry: 'Balón 45 kg · Cobro y nota validados',
    shape: 2,
    zoom: 0,
  },
]

function EnterpriseScrolly({ onOpenModal }) {
  const trackRef = useRef(null)
  const slotRef = useRef(null)
  const [active, setActive] = useState(0)
  const [progress, setProgress] = useState(0)
  const last = ENTERPRISE_MODULES.length - 1

  useStickyProgress(trackRef, (p) => {
    const s = plateau(p * last, 0.52)
    const idx = Math.min(last, Math.max(0, Math.round(s)))
    if (slotRef.current) {
      const m = ENTERPRISE_MODULES[idx]
      slotRef.current.dataset.shape = String(m.shape)
      slotRef.current.dataset.zoom = String(m.zoom)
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

  const current = ENTERPRISE_MODULES[active] || ENTERPRISE_MODULES[0]

  return (
    <>
      <div className="sj-track" ref={trackRef}>
        <div className="sj-sticky">
          <div className="container sj-stage sj-stage--flip">
            <div className="sj-slot-col">
              <JourneySlot
                slotRef={slotRef}
                className="sj-slot journey-slot--block"
                label="Control de flota y lotes"
                data-shape="1"
                data-zoom="0"
              />
              <div className="sj-telemetry sj-telemetry--on-dark">
                <span className="sj-telemetry__left">
                  <span className="sj-telemetry__dot" />
                  <span className="sj-telemetry__tag">{current.tag}</span>
                  <span className="sj-telemetry__text">{current.telemetry}</span>
                </span>
                <span className="sj-telemetry__step">0{active + 1}/03</span>
              </div>
              <div className="sj-bar sj-bar--on-dark">
                <div className="sj-bar__fill" style={{ transform: `scaleX(${Math.max(0.08, progress)})` }} />
              </div>
            </div>

            <div className="sj-copy">
              <div>
                <h2 className="section-title">Impulsa tu distribuidora de gas con SYSGAS.</h2>
                <p className="section-desc">
                  Sistema operativo para distribuidoras, envasadoras y flotas de GLP. Controla entregas, lotes QR y cobros en puerta desde un solo panel.
                </p>
              </div>

              <div className="sj-list">
                {ENTERPRISE_MODULES.map((m, idx) => (
                  <button
                    key={m.title}
                    type="button"
                    className={`sj-item ${idx === active ? 'is-active' : idx < active ? 'is-done' : ''}`}
                    onClick={() => jumpTo(idx)}
                  >
                    <span className="sj-item__icon">
                      <MorphIcon base={m.base} active={m.active} />
                    </span>
                    <span className="sj-item__body">
                      <span className="sj-item__head">
                        <strong className="sj-item__title">{m.title}</strong>
                      </span>
                      <span className="sj-item__desc">{m.desc}</span>
                    </span>
                  </button>
                ))}
              </div>

              <div className="sj-actions">
                <button type="button" className="btn px-enterprise__btn-affiliate" onClick={onOpenModal}>
                  <span>Afiliar mi distribuidora</span>
                  <i className="bi bi-arrow-right" />
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div className="container sj-extra">
        <div className="px-enterprise__pilot-row">
          <div className="px-enterprise__truck-stage">
            <Lazy3DStage minHeight={360}>
              <EnterpriseTruck3D />
            </Lazy3DStage>
            <div className="px-enterprise__3d-hint">
              <i className="bi bi-arrow-repeat" />
              <span>Gira el camión de flota en 3D</span>
            </div>
          </div>

          <div className="px-enterprise__pilot-info">
            <h3 className="px-enterprise__calc-title">Afilia tu distribuidora a la red SYSGAS</h3>
            <p className="px-enterprise__calc-desc">
              Conecta tu flota al sistema para gestionar pedidos por zona, controlar el retorno de cilindros vacíos y emitir comprobantes internos desde un solo panel.
            </p>
            <div className="px-enterprise__cta-wrap">
              <button type="button" className="btn px-enterprise__btn-affiliate" onClick={onOpenModal}>
                <span>Solicitar afiliación</span>
                <i className="bi bi-arrow-right" />
              </button>
            </div>
          </div>
        </div>
      </div>
    </>
  )
}

export default function EnterpriseSection({ journey = false }) {
  const [modalOpen, setModalOpen] = useState(false)

  return (
    <section className={`section px-enterprise section--jade ${journey ? 'sj-section' : ''}`} id="empresas">
      {journey ? (
        <EnterpriseScrolly onOpenModal={() => setModalOpen(true)} />
      ) : (
        <div className="container">
          <div className="journey-intro">
            <div className="px-enterprise__header reveal">
              <h2 className="section-title">Impulsa tu distribuidora de gas con SYSGAS.</h2>
              <p className="section-desc">
                Sistema operativo para distribuidoras, envasadoras y flotas de GLP en Puno y el sur del país. Controla entregas, elimina pérdidas de cilindros con pasaporte QR y registra cobros en puerta.
              </p>
            </div>
            <JourneySlot className="journey-slot--side journey-slot--block journey-slot--first" label="Red de distribuidoras" />
          </div>

          <div className="px-enterprise__grid">
            {ENTERPRISE_MODULES.map((m, idx) => (
              <div key={m.title} className={`px-enterprise__module reveal reveal-delay-${idx + 1}`}>
                <MorphIcon base={m.base} active={m.active} className="px-enterprise__icon" />
                <h3 className="px-enterprise__card-title">{m.title}</h3>
                <p className="px-enterprise__card-desc">{m.desc}</p>
                <ul className="px-enterprise__bullet-list">
                  {m.bullets.map((b) => (
                    <li key={b}><i className="bi bi-check2" /> {b}</li>
                  ))}
                </ul>
              </div>
            ))}
          </div>

          <div className="px-enterprise__pilot-row reveal">
            <div className="px-enterprise__truck-stage">
              <Lazy3DStage minHeight={360}>
                <EnterpriseTruck3D />
              </Lazy3DStage>
              <div className="px-enterprise__3d-hint">
                <i className="bi bi-arrow-repeat" />
                <span>Gira el camión de flota en 3D</span>
              </div>
            </div>

            <div className="px-enterprise__pilot-info">
              <h3 className="px-enterprise__calc-title">Afilia tu distribuidora a la red SYSGAS</h3>
              <p className="px-enterprise__calc-desc">
                Conecta tu flota al sistema para gestionar pedidos por zona, controlar el retorno de cilindros vacíos y emitir comprobantes internos desde un solo panel.
              </p>

              <div className="px-enterprise__cta-wrap">
                <button
                  type="button"
                  className="btn px-enterprise__btn-affiliate"
                  onClick={() => setModalOpen(true)}
                >
                  <span>Afiliar mi distribuidora</span>
                  <i className="bi bi-arrow-right" />
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {modalOpen && (
        <AffiliationModal onClose={() => setModalOpen(false)} />
      )}
    </section>
  )
}
