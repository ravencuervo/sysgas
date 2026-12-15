import { useEffect, useMemo, useRef, useState } from 'react'
import './NotificationCenter.css'

function inferKind(text = '') {
  const t = String(text).toLowerCase()
  if (/incidencia|fuga|alerta|error|falla|rechaz/.test(t)) return 'warning'
  if (/entregad|aprobad|completad|exitos/.test(t)) return 'success'
  if (/pedido|orden|despacho|ruta|balón|balon/.test(t)) return 'order'
  return 'info'
}

const KIND_ICON = {
  warning: 'bi-exclamation-triangle-fill',
  success: 'bi-check-circle-fill',
  order: 'bi-truck',
  info: 'bi-bell-fill',
}

/**
 * Ventana flotante de notificaciones y alertas para los paneles operativos.
 * Soporta filtros (Todas / Sin leer), marcado como leídas, cierre por clic externo o Escape.
 */
export default function NotificationCenter({
  notifications = [],
  title = 'Notificaciones',
  ariaLabel = 'Notificaciones del sistema',
  onSelectNotification,
}) {
  const [open, setOpen] = useState(false)
  const [filter, setFilter] = useState('all') // 'all' | 'unread'
  const [readIds, setReadIds] = useState(() => new Set())
  const wrapRef = useRef(null)

  const normalized = useMemo(
    () =>
      notifications.map((n) => ({
        ...n,
        leida: Boolean(n.leida) || readIds.has(n.id),
        kind: inferKind(n.texto),
      })),
    [notifications, readIds],
  )

  const unreadCount = useMemo(
    () => normalized.filter((n) => !n.leida).length,
    [normalized],
  )

  const visible = useMemo(
    () => (filter === 'unread' ? normalized.filter((n) => !n.leida) : normalized),
    [normalized, filter],
  )

  useEffect(() => {
    if (!open) return undefined
    const onPointerDown = (e) => {
      if (wrapRef.current && !wrapRef.current.contains(e.target)) setOpen(false)
    }
    const onKeyDown = (e) => {
      if (e.key === 'Escape') setOpen(false)
    }
    document.addEventListener('mousedown', onPointerDown)
    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('mousedown', onPointerDown)
      document.removeEventListener('keydown', onKeyDown)
    }
  }, [open])

  const markAllRead = () => {
    setReadIds(new Set(notifications.map((n) => n.id)))
  }

  const handleItemClick = (item) => {
    setReadIds((prev) => {
      const next = new Set(prev)
      next.add(item.id)
      return next
    })
    if (onSelectNotification) {
      onSelectNotification(item)
      setOpen(false)
    }
  }

  return (
    <div className="sys-nc" ref={wrapRef}>
      <button
        type="button"
        className={`adm__notif-btn sys-nc__trigger${open ? ' sys-nc__trigger--open' : ''}`}
        onClick={() => setOpen((o) => !o)}
        aria-label={ariaLabel}
        aria-expanded={open}
        aria-haspopup="dialog"
      >
        <i className={`bi ${unreadCount > 0 ? 'bi-bell-fill' : 'bi-bell'}`} />
        {unreadCount > 0 && (
          <span className="adm__notif-badge sys-nc__badge" aria-label={`${unreadCount} sin leer`}>
            {unreadCount > 9 ? '9+' : unreadCount}
          </span>
        )}
      </button>

      {open && (
        <div className="sys-nc__popover" role="dialog" aria-label={title}>
          <div className="sys-nc__head">
            <div className="sys-nc__title-row">
              <strong>{title}</strong>
              {unreadCount > 0 && <span className="sys-nc__pill">{unreadCount} nuevas</span>}
            </div>
            <div className="sys-nc__head-actions">
              {unreadCount > 0 && (
                <button type="button" className="sys-nc__mark" onClick={markAllRead}>
                  Marcar leídas
                </button>
              )}
              <button
                type="button"
                className="sys-nc__close"
                onClick={() => setOpen(false)}
                aria-label="Cerrar notificaciones"
              >
                <i className="bi bi-x" />
              </button>
            </div>
          </div>

          <div className="sys-nc__tabs" role="tablist" aria-label="Filtrar notificaciones">
            <button
              type="button"
              role="tab"
              aria-selected={filter === 'all'}
              className={`sys-nc__tab${filter === 'all' ? ' sys-nc__tab--active' : ''}`}
              onClick={() => setFilter('all')}
            >
              Todas <span>{normalized.length}</span>
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={filter === 'unread'}
              className={`sys-nc__tab${filter === 'unread' ? ' sys-nc__tab--active' : ''}`}
              onClick={() => setFilter('unread')}
            >
              Sin leer <span>{unreadCount}</span>
            </button>
          </div>

          <ul className="sys-nc__list">
            {visible.length === 0 ? (
              <li className="sys-nc__empty">
                <span className="sys-nc__empty-icon" aria-hidden="true">
                  <i className="bi bi-check2-all" />
                </span>
                <p>{filter === 'unread' ? 'Estás al día. Sin alertas pendientes.' : 'Sin notificaciones recientes en la base de datos.'}</p>
              </li>
            ) : (
              visible.map((n, idx) => (
                <li
                  key={n.id}
                  className={`sys-nc__item${n.leida ? '' : ' sys-nc__item--unread'}`}
                  style={{ '--i': Math.min(idx, 6) }}
                >
                  <button type="button" className="sys-nc__item-btn" onClick={() => handleItemClick(n)}>
                    <span className={`sys-nc__kind sys-nc__kind--${n.kind}`} aria-hidden="true">
                      <i className={`bi ${KIND_ICON[n.kind]}`} />
                    </span>
                    <span className="sys-nc__item-copy">
                      <span className="sys-nc__item-text">{n.texto}</span>
                      <small className="sys-nc__item-time">{n.tiempo}</small>
                    </span>
                    {!n.leida && <span className="sys-nc__dot" aria-label="No leída" />}
                  </button>
                </li>
              ))
            )}
          </ul>
        </div>
      )}
    </div>
  )
}
