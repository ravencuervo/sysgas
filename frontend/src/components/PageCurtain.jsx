import { useEffect, useRef, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import './PageCurtain.css'

const COVER_MS = 340

/**
 * Transición entre páginas tipo cortina:
 * 1) al pulsar un enlace interno, un panel verde abeto sube y cubre la pantalla;
 * 2) se cambia de ruta debajo;
 * 3) el panel sigue subiendo y revela la página nueva.
 * Las navegaciones por código (login, redirecciones) solo reproducen la revelación.
 */
export default function PageCurtain() {
  const navigate = useNavigate()
  const location = useLocation()
  const [phase, setPhase] = useState('idle') // idle | cover | reveal
  const covering = useRef(false)
  const firstPath = useRef(location.pathname)

  useEffect(() => {
    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)')
    const onClick = (e) => {
      if (reduced.matches || e.defaultPrevented || e.button !== 0) return
      if (e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return
      const a = e.target.closest?.('a[href]')
      if (!a || a.target === '_blank' || a.hasAttribute('download')) return
      const url = new URL(a.href, window.location.href)
      if (url.origin !== window.location.origin) return
      if (url.pathname === window.location.pathname) return // anclas en la misma página
      e.preventDefault()
      e.stopPropagation()
      if (covering.current) return
      covering.current = true
      setPhase('cover')
      window.setTimeout(() => navigate(url.pathname + url.search + url.hash), COVER_MS)
    }
    document.addEventListener('click', onClick, true)
    return () => document.removeEventListener('click', onClick, true)
  }, [navigate])

  useEffect(() => {
    if (location.pathname === firstPath.current) return
    firstPath.current = location.pathname
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
    covering.current = false
    setPhase('reveal')
  }, [location.pathname])

  return (
    <div
      className={`curtain curtain--${phase}`}
      aria-hidden="true"
      onAnimationEnd={(e) => {
        if (e.target === e.currentTarget && e.animationName === 'curtainReveal') setPhase('idle')
      }}
    >
      <div className="curtain__brand">
        <img src="/images/brand/sysgas-mark-light-128.webp" alt="" width="40" height="65" />
        <span>sysgas</span>
      </div>
      <span className="curtain__line" />
    </div>
  )
}
