const CACHE_NAME = 'sysgas-static-v1'
const STATIC_ASSETS = [
  '/',
  '/index.html',
  '/offline.html',
  '/manifest.webmanifest',
  '/images/logos/logo_sys.svg',
  '/images/logos/logo_sys_full.png',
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

  // 2. Assets estáticos y navegación pública (Cache First con Network Fallback)
  event.respondWith(
    caches.match(event.request).then((cachedResponse) => {
      if (cachedResponse) {
        return cachedResponse
      }
      return fetch(event.request)
        .then((networkResponse) => {
          // Solo cachear recursos estáticos seguros
          if (
            networkResponse &&
            networkResponse.status === 200 &&
            (url.pathname.startsWith('/assets/') || url.pathname.startsWith('/images/'))
          ) {
            const responseToCache = networkResponse.clone()
            caches.open(CACHE_NAME).then((cache) => cache.put(event.request, responseToCache))
          }
          return networkResponse
        })
        .catch(() => {
          // Fallback offline para navegación HTML
          if (event.request.mode === 'navigate') {
            return caches.match('/offline.html')
          }
        })
    })
  )
})
