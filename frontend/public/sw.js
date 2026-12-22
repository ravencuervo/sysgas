// Cambiar la versión borra la caché anterior en todos los navegadores al activarse.
const CACHE_NAME = 'sysgas-static-v2'
const STATIC_ASSETS = [
  '/offline.html',
  '/manifest.webmanifest',
  '/images/logos/logo_sys.svg',
  '/images/icons/icon-192x192.png',
  '/images/icons/icon-512x512.png',
  '/images/icons/icon-maskable-512x512.png'
]

// Rutas de datos personales que van SOLO-RED (NetworkOnly). NUNCA se guardan en caché local.
const NO_CACHE_PERSONAS_PATTERNS = [
  /\/api\/pedidos/,
  /\/api\/yo/,
  /\/api\/auth/,
  /\/api\/balanza/,
  /\/api\/historial/,
  /\/pedidos/,
  /\/historial/,
  /\/admin/,
  /\/panel/
]

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => {
      return cache.addAll(STATIC_ASSETS)
    })
  )
  self.skipWaiting()
})

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) => {
      return Promise.all(
        keys.filter((key) => key !== CACHE_NAME).map((key) => caches.delete(key))
      )
    })
  )
  self.clients.claim()
})

self.addEventListener('fetch', (event) => {
  const url = new URL(event.request.url)

  // 1. Lo de una persona va SOLO POR LA RED (solo-red / networkOnly)
  const isPersonalData = NO_CACHE_PERSONAS_PATTERNS.some((pattern) => pattern.test(url.pathname))
  if (isPersonalData || event.request.method !== 'GET') {
    event.respondWith(
      fetch(event.request).catch(() => {
        return new Response(
          JSON.stringify({
            error: 'Sin conexion a red',
            mensaje: 'Los datos personales y pagos requieren conexion activa por seguridad y no se guardan en cache.'
          }),
          { status: 503, headers: { 'Content-Type': 'application/json' } }
        )
      })
    )
    return
  }

  // 2. Otros dominios (Supabase, backend, fuentes): el navegador los maneja sin caché propia
  if (url.origin !== self.location.origin) return

  // 3. Páginas (HTML): SIEMPRE primero la red, para recibir cada versión nueva publicada.
  //    Si no hay conexión, se muestra la página sin conexión.
  if (event.request.mode === 'navigate' || url.pathname === '/' || url.pathname.endsWith('.html')) {
    event.respondWith(
      fetch(event.request).catch(() => caches.match('/offline.html'))
    )
    return
  }

  // 4. Archivos versionados (/assets/ lleva hash en el nombre) e imágenes: primero caché
  if (url.pathname.startsWith('/assets/') || url.pathname.startsWith('/images/')) {
    event.respondWith(
      caches.match(event.request).then((cached) => {
        if (cached) return cached
        return fetch(event.request).then((res) => {
          if (res && res.status === 200) {
            const copy = res.clone()
            caches.open(CACHE_NAME).then((cache) => cache.put(event.request, copy))
          }
          return res
        })
      })
    )
  }
  // 5. Todo lo demás: red normal
})
