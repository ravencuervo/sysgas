/** Esqueleto de carga para los paneles: encabezado, 4 KPIs y filas de tabla. */
export default function PanelSkeleton() {
  return (
    <div className="sys-skel" role="status" aria-label="Cargando datos del panel">
      <span className="sys-skel__line sys-skel__line--title" />
      <span className="sys-skel__line sys-skel__line--sub" />
      <div className="sys-skel__metrics">
        {[0, 1, 2, 3].map((i) => (
          <span key={i} className="sys-skel__card" />
        ))}
      </div>
      <div className="sys-skel__rows">
        {[0, 1, 2, 3, 4].map((i) => (
          <span key={i} className="sys-skel__row" />
        ))}
      </div>
    </div>
  )
}
