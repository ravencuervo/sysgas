import { lazy, useRef, useState } from 'react'
import { useCatalog } from '../hooks/useCatalog'
import { plateau, useStickyProgress } from '../hooks/useStickyProgress'
import Lazy3DStage from './Lazy3DStage.jsx'
import { JourneySlot } from './CylinderJourney.jsx'
import './CatalogSection.css'

const CatalogCylinder3D = lazy(() => import('./CatalogCylinder3D.jsx'))

const TRUST = [
  { icon: 'bi-clock-history', title: 'Entrega coordinada con tu distribuidora', desc: 'Despachador más cercano a tu zona' },
  { icon: 'bi-speedometer', title: 'Pesaje en tu puerta', desc: 'Balanzas digitales calibradas' },
  { icon: 'bi-shield-check', title: 'Garantía de peso exacto', desc: 'Sello hermético 100% certificado' },
]

function TrustBar() {
  return (
    <div className="px-catalog__trust-bar reveal reveal-delay-4">
      {TRUST.map((t) => (
        <div key={t.title} className="px-catalog__trust-item">
          <i className={`bi ${t.icon} text-jade`} />
          <div>
            <strong>{t.title}</strong>
            <span>{t.desc}</span>
          </div>
        </div>
      ))}
    </div>
  )
}

const goToApp = (capacity, onSelectProduct) => {
  if (onSelectProduct) onSelectProduct(capacity)
  document.getElementById('app-movil')?.scrollIntoView({ behavior: 'smooth' })
}

/**
 * Escritorio: la sección queda fija mientras el balón viajero se transforma
 * 5 kg → 10 kg → 45 kg con el scroll, y la ficha cambia con él.
 */
function CatalogScrolly({ products, onSelectProduct }) {
  const trackRef = useRef(null)
  const slotRef = useRef(null)
  const [active, setActive] = useState(0)
  const [progress, setProgress] = useState(0)
  const last = Math.max(0, products.length - 1)

  useStickyProgress(trackRef, (p) => {
    const s = plateau(p * last, 0.55)
    if (slotRef.current) slotRef.current.dataset.shape = String(s)
    const idx = Math.round(s)
    setActive((a) => (a === idx ? a : idx))
    setProgress(p)
  })

  const jumpTo = (idx) => {
    const el = trackRef.current
    if (!el) return
    const span = el.offsetHeight - window.innerHeight
    const top = el.getBoundingClientRect().top + window.scrollY
    window.scrollTo({ top: top + (span * idx) / Math.max(1, last), behavior: 'smooth' })
  }

  const item = products[active] || products[0]

  return (
    <div className="px-catalog__track" ref={trackRef} style={{ height: `${products.length * 90 + 40}vh` }}>
      <div className="px-catalog__sticky">
        <div className="container px-catalog__stage">
          <div className="px-catalog__info">
            <h2 className="section-title">Elige tu cilindro y tu distribuidora.</h2>

            <div className="px-catalog__tabs" role="tablist" aria-label="Capacidad">
              {products.map((p, idx) => {
                const seg = last ? Math.min(1, Math.max(0, progress * last - idx + 0.5)) : 1
                return (
                  <button
                    key={p.capacity}
                    type="button"
                    role="tab"
                    aria-selected={active === idx}
                    className={`px-catalog__tab ${active === idx ? 'is-active' : ''}`}
                    onClick={() => jumpTo(idx)}
                  >
                    <span className="px-catalog__tab-cap">{p.capacity}</span>
                    <span className="px-catalog__tab-bar" style={{ transform: `scaleX(${seg})` }} />
                  </button>
                )
              })}
            </div>

            {item && (
              <div key={item.capacity} className="px-catalog__detail sys-stagger" role="tabpanel">
                <div className="px-catalog__detail-head">
                  <span className="px-catalog__capacity">{item.capacity}</span>
                  <span className="px-catalog__name">
                    {item.name}
                    {item.popular ? ' · Más pedido' : ''}
                  </span>
                </div>
                <div className="px-catalog__price-box">
                  <span className="px-catalog__price">{item.price}</span>
                  <span className="px-catalog__price-sub">precio de referencia · elige distribuidora al pedir</span>
                </div>
                <p className="px-catalog__ideal">{item.idealFor}</p>
                <ul className="px-catalog__specs-list">
                  {[`Medidas: ${item.dimensions}`, ...item.specs].map((spec) => (
                    <li key={spec} className="px-catalog__spec-item">
                      <i className="bi bi-check2 text-jade" />
                      <span>{spec}</span>
                    </li>
                  ))}
                </ul>
                <button
                  type="button"
                  onClick={() => goToApp(item.capacity, onSelectProduct)}
                  className="btn btn-primary px-catalog__btn"
                >
                  <span>Pedir {item.capacity} ahora</span>
                  <i className="bi bi-arrow-right" />
                </button>
              </div>
            )}
          </div>

          <JourneySlot
            slotRef={slotRef}
            className="px-catalog__slot"
            label={item ? `Balón de ${item.capacity}` : 'Elige tu capacidad'}
            data-shape="0"
          />
        </div>
      </div>
    </div>
  )
}

/** Móvil / sin recorrido: las tres tarjetas con su propio modelo 3D. */
function CatalogGrid({ products, onSelectProduct }) {
  return (
    <div className="px-catalog__grid">
      {products.map((item, idx) => (
        <article
          key={item.capacity}
          className={`px-catalog__item reveal reveal-delay-${idx + 1} ${item.popular ? 'px-catalog__item--popular' : ''}`}
        >
          <div className="px-catalog__item-head">
            <div>
              <span className="px-catalog__capacity">{item.capacity}</span>
              <span className="px-catalog__name">{item.name}</span>
            </div>
            {item.popular && <span className="px-catalog__popular-label">Más pedido</span>}
          </div>

          <div className="px-catalog__3d-stage">
            <div className="px-catalog__3d-canvas-wrap">
              <Lazy3DStage minHeight={240}>
                <CatalogCylinder3D capacity={item.capacity} />
              </Lazy3DStage>
            </div>
            <div className="px-catalog__3d-meta">
              <span title={`Medidas oficiales: ${item.dimensions}`}>
                <i className="bi bi-rulers" /> {item.dimensions}
              </span>
              <span>
                <i className="bi bi-arrow-repeat" /> 3D 360°
              </span>
            </div>
          </div>

          <div className="px-catalog__price-box">
            <span className="px-catalog__price">{item.price}</span>
            <span className="px-catalog__price-sub">precio de referencia · elige distribuidora al pedir</span>
          </div>

          <p className="px-catalog__ideal">{item.idealFor}</p>

          <ul className="px-catalog__specs-list">
            {item.specs.map((spec) => (
              <li key={spec} className="px-catalog__spec-item">
                <i className="bi bi-check2 text-jade" />
                <span>{spec}</span>
              </li>
            ))}
          </ul>

          <button
            type="button"
            onClick={() => goToApp(item.capacity, onSelectProduct)}
            className={`btn px-catalog__btn ${item.popular ? 'btn-primary' : 'btn-secondary'}`}
          >
            <span>Pedir {item.capacity} Ahora</span>
            <i className="bi bi-arrow-right" />
          </button>
        </article>
      ))}
    </div>
  )
}

export default function CatalogSection({ onSelectProduct, journey = false }) {
  const { products, error, loading } = useCatalog()
  const ready = !loading && !error && products.length > 0

  if (journey && ready) {
    return (
      <section className="px-catalog px-catalog--scrolly section--white" id="catalogo">
        <CatalogScrolly products={products} onSelectProduct={onSelectProduct} />
        <div className="container px-catalog__after">
          <TrustBar />
        </div>
      </section>
    )
  }

  return (
    <section className="section px-catalog section--white" id="catalogo">
      <div className="container">
        <div className="px-catalog__header reveal">
          <h2 className="section-title">Elige tu cilindro y tu distribuidora.</h2>
          <p className="section-desc">
            Cada balón incluye garantía de peso exacto, precinto inviolable y pasaporte QR escaneable desde tu celular.
            Gira e inspecciona cada modelo en 3D con sus medidas oficiales.
          </p>
        </div>

        {loading && <p role="status">Cargando catálogo…</p>}
        {error && <p role="alert">{error}</p>}
        {!loading && !error && !products.length && <p>No hay productos disponibles por el momento.</p>}

        {ready && <CatalogGrid products={products} onSelectProduct={onSelectProduct} />}
        <TrustBar />
      </div>
    </section>
  )
}
