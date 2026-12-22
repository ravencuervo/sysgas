/** En celular (pantalla táctil o < 960 px) los modelos 3D solo se miran: no capturan toques ni bloquean el scroll. */
export const MOBILE_3D_QUERY = '(pointer: coarse), (max-width: 959px)'

export function isTouch3DLocked() {
  return typeof window !== 'undefined' && !!window.matchMedia?.(MOBILE_3D_QUERY).matches
}

/** Estilo del contenedor del canvas según si se puede arrastrar o no. */
export function interactiveStyle(locked = isTouch3DLocked()) {
  return locked
    ? { cursor: 'default', touchAction: 'auto', pointerEvents: 'none' }
    : { cursor: 'grab', touchAction: 'none' }
}
