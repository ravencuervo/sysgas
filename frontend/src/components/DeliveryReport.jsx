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
  const stages = [
    { key: 'waiting', label: 'Por atender', hint: 'Pendientes o asignados', value: s.waiting },
    { key: 'route', label: 'En ruta', hint: 'Repartidor en camino', value: s.onRoute },
    { key: 'door', label: 'En puerta', hint: 'Pesaje en domicilio', value: s.atDoor },
    { key: 'done', label: 'Entregados', hint: 'Pedidos cerrados', value: s.delivered },
  ]
  const total = stages.reduce((a, st) => a + st.value, 0)
  const pct = (v) => (total ? Math.round((v / total) * 100) : 0)

  return (
    <section className="dr" aria-label={title}>
      <header className="dr__head">
        <h2 className="dr__title">{title}</h2>
        <span className="dr__total">
          <CountUp value={total} /> pedidos
        </span>
      </header>

      {/* Reparto de pedidos por estado */}
      <div className="dr__bar" role="img" aria-label={stages.map((st) => `${st.label}: ${st.value}`).join(', ')}>
        {stages.map((st) =>
          st.value ? <span key={st.key} className={`dr__seg dr__seg--${st.key}`} style={{ flexGrow: st.value }} /> : null,
        )}
        {!total && <span className="dr__seg dr__seg--empty" />}
      </div>

      <div className="dr__grid">
        {stages.map((st) => (
          <div key={st.key} className="dr__card">
            <span className="dr__label">
              <i className={`dr__dot dr__seg--${st.key}`} />
              {st.label}
            </span>
            <strong className="dr__value">
              <CountUp value={st.value} />
            </strong>
            <span className="dr__hint">
              {st.hint} · {pct(st.value)}%
            </span>
          </div>
        ))}

        <div className="dr__card dr__card--money">
          <span className="dr__label">Cobrado</span>
          <strong className="dr__value">
            <CountUp value={s.collected} format={money} />
          </strong>
          <span className="dr__hint">Pagos confirmados en entrega</span>
        </div>
        <div className="dr__card dr__card--money dr__card--due">
          <span className="dr__label">Por cobrar</span>
          <strong className="dr__value">
            <CountUp value={s.toCollect} format={money} />
          </strong>
          <span className="dr__hint">En curso y entregas sin pago confirmado</span>
        </div>
      </div>

      {s.cancelled > 0 && <p className="dr__note">{s.cancelled} pedido(s) cancelado(s) no se suman.</p>}
    </section>
  )
}
