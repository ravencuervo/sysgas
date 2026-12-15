import { useEffect, useState } from 'react'

const QUERY = '(min-width: 960px) and (prefers-reduced-motion: no-preference)'

/** ¿Se activa el recorrido del balón? Solo escritorio y sin "reducir movimiento". */
export function useJourneyEnabled() {
  const [enabled, setEnabled] = useState(() => window.matchMedia(QUERY).matches)
  useEffect(() => {
    const mq = window.matchMedia(QUERY)
    const onChange = () => setEnabled(mq.matches)
    mq.addEventListener('change', onChange)
    return () => mq.removeEventListener('change', onChange)
  }, [])
  return enabled
}