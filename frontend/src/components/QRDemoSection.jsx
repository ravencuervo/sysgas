import { useEffect, useRef, useState } from 'react'
import { createPortal } from 'react-dom'
import { JourneySlot } from './CylinderJourney.jsx'
import './QRDemoSection.css'

const PASSPORT_POINTS = [
  {
    icon: 'bi-speedometer2',
    title: 'Tara de fábrica y peso neto',
    desc: 'Cada cilindro registra su tara oficial y el peso medido al salir de planta y al entregarse en puerta.',
  },
  {
    icon: 'bi-clock-history',
    title: 'Historial de llenado e inspección',
    desc: 'Consulta la fecha de última prueba hidrostática, planta de envasado y movimientos registrados.',
  },
  {
    icon: 'bi-shield-check',
    title: 'Distribuidora y lote verificados',
    desc: 'Confirma qué empresa autorizada despachó el balón y el código de serie único grabado en el envase.',
  },
]

const SERIAL = 'SYS-10K-000245'
const clamp = (v) => Math.min(1, Math.max(0, v))
const smooth = (t) => t * t * (3 - 2 * t)

function Intro() {
  return (
    <>
      <h2 className="section-title">Cada cilindro tiene un pasaporte QR verificable.</h2>
      <p className="section-desc">
        El código QR impreso en el balón conecta directamente con el historial del sistema SYSGAS para que verifiques su origen, peso y seguridad antes de recibirlo.
      </p>
    </>
  )
}

function Point({ item, className = '' }) {
  return (
    <div className={`px-qr__point ${className}`}>
      <i className={`bi ${item.icon} px-qr__point-icon`} />
      <div>
        <h3 className="px-qr__point-title">{item.title}</h3>
        <p className="px-qr__point-desc">{item.desc}</p>
      </div>
    </div>
  )
}

/**
 * Escritorio: la sección queda fija; la cámara se acerca al balón hasta leer su QR.
 * El visor (HUD) se dibuja en una capa fija encima del balón 3D, alineada al puerto.
 */
function QRScrolly() {
  const trackRef = useRef(null)
  const slotRef = useRef(null)
  const hudRef = useRef(null)
  const zoomTextRef = useRef(null)
  const [progress, setProgress] = useState(0)

  useEffect(() => {
    let raf = 0
    let last = -1
    const tick = () => {
      const track = trackRef.current
      const slot = slotRef.current
      const hud = hudRef.current
      if (track && slot && hud) {
        const r = track.getBoundingClientRect()
        const span = Math.max(1, r.height - window.innerHeight)
        const p = clamp(-r.top / span)
        const zoom = smooth(clamp((p - 0.1) / 0.5))
        slot.dataset.zoom = zoom.toFixed(4)

        const s = slot.getBoundingClientRect()
        hud.style.transform = `translate3d(${s.left}px, ${s.top}px, 0)`
        hud.style.width = `${s.width}px`
        hud.style.height = `${s.height}px`
        hud.style.setProperty('--zoom', zoom.toFixed(4))
        hud.classList.toggle('is-on', slot.hasAttribute('data-landed'))
        const close = zoom > 0.45
        hud.classList.toggle('is-close', close)
        slot.classList.toggle('is-close', close)
        if (zoomTextRef.current) zoomTextRef.current.textContent = `${(1 + zoom * 3).toFixed(1)}x`

        if (Math.abs(p - last) > 0.002) {
          last = p
          setProgress(p)
        }
      }
      raf = requestAnimationFrame(tick)
    }
    raf = requestAnimationFrame(tick)
    return () => cancelAnimationFrame(raf)
  }, [])

  const verified = progress > 0.62
  const phase = progress < 0.1 ? 'aim' : verified ? 'ok' : 'focus'
  const active = Math.min(PASSPORT_POINTS.length - 1, Math.floor(progress * PASSPORT_POINTS.length))
  const status = {
    aim: 'Apunta al balón',
    focus: 'Enfocando código…',
    ok: `QR verificado · ${SERIAL}`,
  }[phase]

  return (
    <div className="px-qr__track" ref={trackRef}>
      <div className="px-qr__sticky">
        <div className="container px-qr__stage">
          <JourneySlot slotRef={slotRef} className="px-qr__viewfinder" data-zoom="0" />

          <div className="px-qr__copy">
            <Intro />
            <div className="px-qr__points">
              {PASSPORT_POINTS.map((item, idx) => (
                <Point
                  key={item.title}
                  item={item}
                  className={idx === active ? 'is-active' : idx < active ? 'is-done' : ''}
                />
              ))}
            </div>
          </div>
        </div>
      </div>

      {createPortal(
        <div ref={hudRef} className={`qr-hud qr-hud--${phase}`} aria-hidden="true">
          <span className="qr-hud__corner qr-hud__corner--tl" />
          <span className="qr-hud__corner qr-hud__corner--tr" />
          <span className="qr-hud__corner qr-hud__corner--bl" />
          <span className="qr-hud__corner qr-hud__corner--br" />
          <span className="qr-hud__rec">
            <i className="qr-hud__rec-dot" />
            REC
          </span>
          <span className="qr-hud__zoom">
            ZOOM <b ref={zoomTextRef}>1.0x</b>
          </span>
          <span className="qr-hud__reticle">
            <i className="qr-hud__scan" />
          </span>
          <span className="qr-hud__status">
            {verified ? <i className="bi bi-check2-square" /> : null}
            {status}
          </span>
        </div>,
        document.body,
      )}
    </div>
  )
}

export default function QRDemoSection({ journey = false }) {
  if (journey) {
    return (
      <section className="px-qr px-qr--scrolly section--smoke" id="qr-demo">
        <QRScrolly />
      </section>
    )
  }

  return (
    <section className="section px-qr section--smoke" id="qr-demo">
      <div className="container">
        <div className="px-qr__layout">
          <div className="px-qr__copy reveal">
            <Intro />
          </div>

          <div className="px-qr__points">
            {PASSPORT_POINTS.map((item, idx) => (
              <Point key={item.title} item={item} className={`reveal reveal-delay-${idx + 1}`} />
            ))}
          </div>
        </div>
      </div>
    </section>
  )
}
