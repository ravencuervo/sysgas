import { useEffect, useRef } from 'react'

/**
 * Recarga los datos del panel en segundo plano cada `intervalMs`
 * mientras la pestaña está visible, y al volver a ella.
 */
export function useSilentRefresh(refresh, intervalMs = 30000) {
  const fn = useRef(refresh)
  useEffect(() => {
    fn.current = refresh
  }, [refresh])

  useEffect(() => {
    const tick = () => {
      if (!document.hidden) void fn.current()
    }
    const id = window.setInterval(tick, intervalMs)
    document.addEventListener('visibilitychange', tick)
    return () => {
      window.clearInterval(id)
      document.removeEventListener('visibilitychange', tick)
    }
  }, [intervalMs])
}

/**
 * Llama a `onNew(items)` con los elementos cuyo id no se había visto antes.
 * La primera carga no avisa (son los datos existentes).
 */
export function useNewItems(items, onNew, getKey = (x) => x.id) {
  const seen = useRef(null)
  const cb = useRef(onNew)
  useEffect(() => {
    cb.current = onNew
  }, [onNew])

  useEffect(() => {
    const keys = items.map(getKey)
    if (seen.current === null) {
      if (items.length) seen.current = new Set(keys)
      return
    }
    const fresh = items.filter((item) => !seen.current.has(getKey(item)))
    keys.forEach((k) => seen.current.add(k))
    if (fresh.length) cb.current(fresh)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [items])
}
