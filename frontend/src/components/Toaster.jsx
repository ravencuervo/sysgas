import { useEffect, useRef, useState } from 'react'
import { subscribe, toast as toastApi } from '../lib/toast'
import './Toaster.css'

const ICONS = {
  success: 'bi-check-circle-fill',
  error: 'bi-x-octagon-fill',
  warning: 'bi-exclamation-triangle-fill',
  info: 'bi-info-circle-fill',
  loading: 'bi-arrow-repeat',
}

const EXIT_MS = 180

function ToastItem({ item, index, total, expanded }) {
  const [leaving, setLeaving] = useState(false)
  const [drag, setDrag] = useState(0)
  const remaining = useRef(item.duration)
  const startedAt = useRef(0)
  const timer = useRef(null)
  const dragStart = useRef(null)

  const close = () => {
    if (leaving) return
    setLeaving(true)
    window.setTimeout(() => toastApi.dismiss(item.id), EXIT_MS)
  }

  useEffect(() => {
    remaining.current = item.duration
  }, [item.duration, item.type, item.message])

  useEffect(() => {
    if (!Number.isFinite(item.duration)) return undefined
    if (expanded) return undefined
    startedAt.current = Date.now()
    timer.current = window.setTimeout(close, remaining.current)
    return () => {
      window.clearTimeout(timer.current)
      remaining.current -= Date.now() - startedAt.current
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [expanded, item.duration, item.type, item.message])

  // Posición desde el frente (0 = más reciente) para apilamiento estilo Sonner
  const fromFront = total - 1 - index
  const style = {
    '--drag': `${drag}px`,
    '--stack-index': fromFront,
    '--z': index + 1,
  }

  const onPointerDown = (e) => {
    if (e.button !== 0 || e.target.closest('button')) return
    dragStart.current = { x: e.clientX, t: Date.now() }
    e.currentTarget.setPointerCapture(e.pointerId)
  }
  const onPointerMove = (e) => {
    if (!dragStart.current) return
    const dx = e.clientX - dragStart.current.x
    setDrag(dx < 0 ? dx * 0.2 : dx)
  }
  const onPointerUp = (e) => {
    if (!dragStart.current) return
    const dx = e.clientX - dragStart.current.x
    const velocity = Math.abs(dx) / Math.max(1, Date.now() - dragStart.current.t)
    dragStart.current = null
    if (dx > 84 || (dx > 10 && velocity > 0.11)) close()
    else setDrag(0)
  }

  return (
    <li
      className="sys-toast"
      data-type={item.type}
      data-front={fromFront === 0 || undefined}
      data-behind={fromFront > 0 || undefined}
      data-hidden-stack={fromFront > 2 || undefined}
      data-leaving={leaving || undefined}
      data-dragging={drag !== 0 || undefined}
      style={style}
      role={item.type === 'error' ? 'alert' : 'status'}
      onPointerDown={onPointerDown}
      onPointerMove={onPointerMove}
      onPointerUp={onPointerUp}
      onPointerCancel={onPointerUp}
    >
      <span className="sys-toast__icon" aria-hidden="true">
        <i className={`bi ${ICONS[item.type] || ICONS.info}`} />
      </span>
      <div className="sys-toast__body">
        <p className="sys-toast__title">{item.message}</p>
        {item.description && <p className="sys-toast__desc">{item.description}</p>}
        {!expanded && fromFront === 0 && total > 1 && (
          <span className="sys-toast__stack-hint">
            +{total - 1} {total - 1 === 1 ? 'alerta más' : 'alertas más'} · pasa el cursor
          </span>
        )}
      </div>
      {item.action && (
        <button
          type="button"
          className="sys-toast__action"
          onClick={() => {
            item.action.onClick?.()
            close()
          }}
        >
          {item.action.label}
        </button>
      )}
      <button type="button" className="sys-toast__close" onClick={close} aria-label="Cerrar notificación">
        <i className="bi bi-x" />
      </button>
      {Number.isFinite(item.duration) && (
        <span
          key={`${item.type}-${item.message}`}
          className="sys-toast__timer"
          style={{ animationDuration: `${item.duration}ms`, animationPlayState: expanded ? 'paused' : 'running' }}
        />
      )}
    </li>
  )
}

export default function Toaster() {
  const [items, setItems] = useState([])
  const [hovered, setExpanded] = useState(false)
  const [hidden, setHidden] = useState(() => typeof document !== 'undefined' && document.hidden)
  const expanded = hovered || hidden

  useEffect(() => subscribe(setItems), [])

  useEffect(() => {
    const onVis = () => setHidden(document.hidden)
    document.addEventListener('visibilitychange', onVis)
    return () => document.removeEventListener('visibilitychange', onVis)
  }, [])

  // Cerrar la notificación más reciente con Escape
  useEffect(() => {
    if (items.length === 0) return undefined
    const onKey = (e) => {
      if (e.key === 'Escape') {
        const latest = items[items.length - 1]
        if (latest) toastApi.dismiss(latest.id)
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [items])

  if (items.length === 0) return null

  return (
    <section aria-label="Alertas y notificaciones flotantes" className="sys-toaster-region">
      <ol
        className="sys-toaster"
        data-expanded={expanded || undefined}
        data-stacked={items.length > 1 && !expanded ? 'true' : undefined}
        onMouseEnter={() => setExpanded(true)}
        onMouseLeave={() => setExpanded(false)}
        onFocus={() => setExpanded(true)}
        onBlur={(e) => {
          if (!e.currentTarget.contains(e.relatedTarget)) setExpanded(false)
        }}
      >
        {items.map((item, idx) => (
          <ToastItem
            key={item.id}
            item={item}
            index={idx}
            total={items.length}
            expanded={expanded}
          />
        ))}
      </ol>
    </section>
  )
}
