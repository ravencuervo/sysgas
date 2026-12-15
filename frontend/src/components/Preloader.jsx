/**
 * Preloader de marca: el logo SYSGAS se arma pieza por pieza
 * (cuerpo → asa → cuello → rulo de la S → llama).
 * Los estilos .sp* viven en index.html y se comparten con la carga inicial.
 */
export function SysgasMark({ className = 'sp__mark' }) {
  return (
    <svg className={className} viewBox="0 0 120 140" aria-hidden="true">
      <path className="sp__body" fill="#1F4A3A" d="M46 24h28c18 0 28 11 28 28v60c0 7-5 12-12 12H30c-7 0-12-5-12-12V52c0-17 10-28 28-28z M33 127h54v9c0 2-1 3-3 3H36c-2 0-3-1-3-3z" />
      <rect className="sp__valve" x="36" y="2" width="48" height="10" rx="2.5" fill="#1F4A3A" />
      <path className="sp__collar" fill="#1F4A3A" fillRule="evenodd" d="M45 11h30v15H45z M53 14h14v4h-6v5h-8z" />
      <path
        className="sp__s"
        pathLength="1"
        fill="none"
        stroke="#EFE5D2"
        strokeWidth="7"
        strokeLinecap="round"
        d="M62 96C46 100 37 109 41 117c3 6 12 5 12-1 0-4-4-6-7-3"
      />
      <path
        className="sp__flame"
        fill="#EE4129"
        stroke="#EFE5D2"
        strokeWidth="6"
        strokeLinejoin="round"
        paintOrder="stroke"
        d="M68 28C58 38 54 50 62 60c14 16 32 26 32 46 0 8-3 14-8 18-2-12-8-20-22-28C46 92 36 80 40 62c3-16 14-28 28-34z"
      />
    </svg>
  )
}

const WORD = [...'sysgas']

export default function Preloader({ label = 'Cargando SYSGAS…', overlay = false }) {
  return (
    <div className={`sp sp--delay ${overlay ? 'sp--fixed' : ''}`} role="status" aria-live="polite">
      <div className="sp__in">
        <SysgasMark />
        <div className="sp__word" aria-hidden="true">
          {WORD.map((ch, i) => (
            <span key={i} style={{ '--i': i }}>
              {ch}
            </span>
          ))}
        </div>
        {label ? <p className="sp__label">{label}</p> : null}
      </div>
    </div>
  )
}
