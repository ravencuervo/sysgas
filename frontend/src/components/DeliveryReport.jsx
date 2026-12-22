import CountUp from './CountUp.jsx'

const money = (n) => `S/ ${n.toLocaleString('es-PE', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`

/** Cifras de entregas a partir de los pedidos ya mapeados (mapOrder). */
export function deliveryStats(orders) {
  const by = (states) => orders.filter((o) => states.includes(o.estado))
  const delivered = by(['entregado'])
  const paid = delivered.filter((o) => o.estadoPago === 'completado')
  const active = by(['pendiente', 'asignado_chofer', 'en_camino', 'en_puerta_pesaje'])
  const sum = (list) => list.reduce((acc, o) => acc + Number(o.totalPen || 0), 0)
  return {
    waiting: by(['pendiente', 'asignado_chofer']).length,
    onRoute: by(['en_camino']).length,
    atDoor: by(['en_puerta_pesaje']).length,
    delivered: delivered.length,
    cancelled: by(['cancelado']).length,
    collected: sum(paid),
    // Lo que falta cobrar: pedidos en curso + entregados sin pago confirmado
    toCollect: sum(active) + sum(delivered.filter((o) => o.estadoPago !== 'completado')),
  }
}

/** Reporte de entregas: mismo resumen en el panel del gasero y en el de la distribuidora. */
export default function DeliveryReport({ orders, title = 'Reporte de entregas' }) {
  const s = deliveryStats(orders)
  const items = [
    { label: 'Por atender', value: s.waiting },
    { label: 'En ruta', value: s.onRoute },
    { label: 'En puerta · pesaje', value: s.atDoor },
    { label: 'Entregados', value: s.delivered },
    { label: 'Cobrado', value: s.collected, format: money },
    { label: 'Por cobrar', value: s.toCollect, format: money },
  ]
  return (
    <section className="delivery-report" aria-label={title}>
      <h2 className="delivery-report__title">{title}</h2>
      <div className="adm__metrics delivery-report__grid">
        {items.map((it) => (
          <div key={it.label} className="adm__metric">
            <span>{it.label}</span>
            <strong>
              <CountUp value={it.value} format={it.format} />
            </strong>
          </div>
        ))}
      </div>
      {s.cancelled > 0 && <p className="delivery-report__note">{s.cancelled} cancelado(s) no se suman.</p>}
    </section>
  )
}
