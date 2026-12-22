export const CAPACITIES = ['5 kg', '10 kg', '45 kg']

export function formatCap(raw) {
  return String(raw || '10kg').replace(/(\d+)\s*kg/i, '$1 kg')
}

/** Navegación paso a paso hasta el punto de entrega (pin de la casa si existe). */
export function routeUrl(address, coords) {
  const dest = coords && coords.trim() ? coords.trim() : address
  return `https://www.google.com/maps/dir/?api=1&travelmode=driving&destination=${encodeURIComponent(dest || 'Puno, Peru')}`
}

export function mapsUrl(address, coords) {
  const query = coords && coords.trim() ? coords.trim() : address
  return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(query || 'Puno, Peru')}`
}
