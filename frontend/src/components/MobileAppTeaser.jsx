import { lazy, useRef, useState } from 'react'
import Lazy3DStage from './Lazy3DStage.jsx'
import MorphIcon from './MorphIcon.jsx'
import { JourneySlot } from './CylinderJourney.jsx'
import { plateau, useStickyProgress } from '../hooks/useStickyProgress'
import './MobileAppTeaser.css'

const Phone3DModel = lazy(() => import('./Phone3DModel.jsx'))

const APP_FEATURES = [
  {
    base: 'bi-geo-alt',
    active: 'bi-geo-alt-fill',
    title: 'Seguimiento del pedido',
    desc: 'Consulta en la app la ubicación de tu pedido y el tiempo estimado hasta tu puerta.',
    tag: 'GPS EN VIVO',
    telemetry: 'Repartidor en ruta · 1.2 km',
    shape: 1,
    zoom: 0,
  },
  {
    base: 'bi-clock-history',
    active: 'bi-journal-check',
    title: 'Historial de pedidos',
    desc: 'Regístrate y consulta todos tus pedidos, consumos y distribuidoras desde tu cuenta.',
    tag: 'HISTORIAL',
    telemetry: 'Pedido #TK-2026 guardado en cuenta',
    shape: 1,
    zoom: 0.25,
  },
  {
    base: 'bi-patch-check',
    active: 'bi-patch-check-fill',
    title: 'Registro de pesaje y QR',
    desc: 'Escanea el QR del balón en tu celular para verificar tara, peso neto y sello certificado.',
    tag: 'PESAJE QR',
    telemetry: '21.2 kg bruto · 10.0 kg neto verificado',
    shape: 1,
    zoom: 0.55,
  },
]

function MobileScrolly() {
  const trackRef = useRef(null)
  const slotRef = useRef(null)
  const [active, setActive] = useState(0)
  const [progress, setProgress] = useState(0)
  const last = APP_FEATURES.length - 1

  useStickyProgress(trackRef, (p) => {
    const s = plateau(p * last, 0.52)
    const idx = Math.min(last, Math.max(0, Math.round(s)))
    if (slotRef.current) {
      const f = APP_FEATURES[idx]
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

  const current = APP_FEATURES[active] || APP_FEATURES[0]

  return (
    <>
      <div className="sj-track" ref={trackRef}>
        <div className="sj-sticky">
          <div className="container sj-stage">
            <div className="sj-copy">
              <div>
                <h2 className="section-title">SYSGAS también en tu celular.</h2>
                <p className="section-desc">
                  Descarga el aplicativo oficial para Android (APK), pide tu balón en 1 toque y verifica su peso y QR desde tu teléfono.
                </p>
              </div>

              <div className="sj-list">
                {APP_FEATURES.map((item, idx) => (
                  <button
                    key={item.title}
                    type="button"
                    className={`sj-item ${idx === active ? 'is-active' : idx < active ? 'is-done' : ''}`}
                    onClick={() => jumpTo(idx)}
                  >
                    <span className="sj-item__icon">
                      <MorphIcon base={item.base} active={item.active} />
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
                <a href="/downloads/sysgas-app.apk" download="SYSGAS.apk" className="btn btn-primary">
                  <i className="bi bi-android2" />
                  <span>Descargar APK</span>
                  <i className="bi bi-download" />
                </a>
                <a href="#como-funciona" className="px-app__secondary-link">
                  Cómo funciona el pedido
                </a>
              </div>
            </div>

            <div className="sj-slot-col">
              <JourneySlot
                slotRef={slotRef}
                className="sj-slot"
                label="Sincronizado con la app"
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
          </div>
        </div>
      </div>

      <div className="container sj-extra">
        <div className="px-app__phone-col">
          <div className="px-app__3d-container">
            <Lazy3DStage minHeight={520}>
              <Phone3DModel />
            </Lazy3DStage>
            <div className="px-app__3d-hint">
              <i className="bi bi-arrow-repeat" />
              <span>Gira el teléfono en 3D</span>
            </div>
          </div>
        </div>
      </div>
    </>
  )
}

export default function MobileAppTeaser({ journey = false }) {
  return (
    <section className={`section px-app section--white ${journey ? 'sj-section' : ''}`} id="app-movil">
      {journey ? (
        <MobileScrolly />
      ) : (
        <div className="container">
          <div className="journey-intro">
            <div className="px-app__header reveal">
              <h2 className="section-title">SYSGAS también en tu celular.</h2>
              <p className="section-desc">
                Descarga el aplicativo oficial para Android (APK) y realiza pedidos, escanea el QR de tu balón y sigue tu entrega desde tu teléfono.
              </p>
            </div>
            <JourneySlot className="journey-slot--side" label="Pide desde tu celular" />
          </div>

          <div className="px-app__layout">
            <div className="px-app__info reveal reveal-delay-1">
              <div className="px-app__feature-list">
                {APP_FEATURES.map((item) => (
                  <div key={item.title} className="px-app__feature-item">
                    <MorphIcon base={item.base} active={item.active} className="px-app__feature-icon" />
                    <div>
                      <h3 className="px-app__feature-title">{item.title}</h3>
                      <p className="px-app__feature-desc">{item.desc}</p>
                    </div>
                  </div>
                ))}
              </div>

              <div className="px-app__web-cta">
                <h3 className="px-app__download-title">Descargar aplicativo Android (APK)</h3>
                <p className="px-app__download-desc">
                  Instalación directa sin Play Store. Descarga el archivo APK oficial de SYSGAS para Android: los pedidos de clientes se hacen solo desde la app.
                </p>
                <div className="px-app__download-actions">
                  <a href="/downloads/sysgas-app.apk" download="SYSGAS.apk" className="btn btn-primary">
                    <i className="bi bi-android2" />
                    <span>Descargar APK</span>
                    <i className="bi bi-download" />
                  </a>
                  <a href="#como-funciona" className="px-app__secondary-link">
                    Cómo funciona el pedido
                  </a>
                </div>
              </div>
            </div>

            <div className="px-app__phone-col reveal reveal-delay-2">
              <div className="px-app__3d-container">
                <Lazy3DStage minHeight={520}>
                  <Phone3DModel />
                </Lazy3DStage>
                <div className="px-app__3d-hint">
                  <i className="bi bi-arrow-repeat" />
                  <span>Gira el teléfono en 3D</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}
    </section>
  )
}
