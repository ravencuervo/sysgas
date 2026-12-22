import { useEffect, useRef } from 'react'

/**
 * Cuadrícula técnica (blueprint): celdas cuadradas, líneas finas, cruces en las
 * intersecciones mayores, celdas que se encienden cerca del cursor y una línea de escaneo.
 * Sin formas redondeadas, sin degradados ni sombras.
 *
 * variant: 'hero' | 'panel' (fondo crema) · 'dark' (fondo verde abeto)
 */
const INK = {
  light: { line: [31, 74, 58], accent: [10, 159, 107] },
  dark: { line: [239, 229, 210], accent: [111, 224, 174] },
}

export default function HeroWaveGrid({ variant = 'hero' }) {
  const canvasRef = useRef(null)

  useEffect(() => {
    const canvas = canvasRef.current
    const ctx = canvas?.getContext('2d')
    if (!canvas || !ctx) return undefined

    const ink = variant === 'dark' ? INK.dark : INK.light
    const rgba = (c, a) => `rgba(${c[0]}, ${c[1]}, ${c[2]}, ${a})`
    const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    const CELL = variant === 'panel' ? 56 : 48
    const MAJOR = 4

    let width = 0
    let height = 0
    let cols = 0
    let rows = 0
    let heat = new Float32Array(0) // brillo por celda (0..1)
    let tone = new Uint8Array(0) // 1 = celda de acento tomate
    let raf = 0
    let last = performance.now()
    let scanY = 0
    const pointer = { x: -9999, y: -9999 }

    const resize = () => {
      const dpr = Math.min(window.devicePixelRatio || 1, 2)
      const host = canvas.parentElement
      width = host ? host.clientWidth : window.innerWidth
      height = host ? host.clientHeight : window.innerHeight
      canvas.width = Math.max(1, Math.floor(width * dpr))
      canvas.height = Math.max(1, Math.floor(height * dpr))
      canvas.style.width = `${width}px`
      canvas.style.height = `${height}px`
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
      cols = Math.ceil(width / CELL) + 1
      rows = Math.ceil(height / CELL) + 1
      heat = new Float32Array(cols * rows)
      tone = new Uint8Array(cols * rows)
    }

    const onMove = (e) => {
      const r = canvas.getBoundingClientRect()
      pointer.x = e.clientX - r.left
      pointer.y = e.clientY - r.top
    }
    const onLeave = () => {
      pointer.x = -9999
      pointer.y = -9999
    }

    const drawGrid = () => {
      // Líneas menores
      ctx.lineWidth = 1
      ctx.strokeStyle = rgba(ink.line, 0.07)
      ctx.beginPath()
      for (let c = 0; c < cols; c++) {
        if (c % MAJOR === 0) continue
        const x = Math.round(c * CELL) + 0.5
        ctx.moveTo(x, 0)
        ctx.lineTo(x, height)
      }
      for (let r = 0; r < rows; r++) {
        if (r % MAJOR === 0) continue
        const y = Math.round(r * CELL) + 0.5
        ctx.moveTo(0, y)
        ctx.lineTo(width, y)
      }
      ctx.stroke()

      // Líneas mayores
      ctx.strokeStyle = rgba(ink.line, 0.14)
      ctx.beginPath()
      for (let c = 0; c < cols; c += MAJOR) {
        const x = Math.round(c * CELL) + 0.5
        ctx.moveTo(x, 0)
        ctx.lineTo(x, height)
      }
      for (let r = 0; r < rows; r += MAJOR) {
        const y = Math.round(r * CELL) + 0.5
        ctx.moveTo(0, y)
        ctx.lineTo(width, y)
      }
      ctx.stroke()

      // Cruces "+" en intersecciones mayores
      ctx.strokeStyle = rgba(ink.line, 0.38)
      ctx.beginPath()
      for (let c = 0; c < cols; c += MAJOR) {
        for (let r = 0; r < rows; r += MAJOR) {
          const x = Math.round(c * CELL) + 0.5
          const y = Math.round(r * CELL) + 0.5
          ctx.moveTo(x - 5, y)
          ctx.lineTo(x + 6, y)
          ctx.moveTo(x, y - 5)
          ctx.lineTo(x, y + 6)
        }
      }
      ctx.stroke()
    }

    const frame = (now) => {
      const dt = Math.min(0.05, (now - last) / 1000)
      last = now
      ctx.clearRect(0, 0, width, height)

      // Celdas activas: cerca del cursor + encendidos aleatorios
      const pc = Math.floor(pointer.x / CELL)
      const pr = Math.floor(pointer.y / CELL)
      for (let dc = -2; dc <= 2; dc++) {
        for (let dr = -2; dr <= 2; dr++) {
          const c = pc + dc
          const r = pr + dr
          if (c < 0 || r < 0 || c >= cols || r >= rows) continue
          const d = Math.max(Math.abs(dc), Math.abs(dr))
          const i = r * cols + c
          heat[i] = Math.max(heat[i], d === 0 ? 1 : d === 1 ? 0.55 : 0.22)
          if (d === 0) tone[i] = 0
        }
      }
      if (Math.random() < 0.06) {
        const i = Math.floor(Math.random() * heat.length)
        heat[i] = 0.7
        tone[i] = Math.random() < 0.18 ? 1 : 0
      }

      for (let i = 0; i < heat.length; i++) {
        if (heat[i] <= 0.01) continue
        const c = i % cols
        const r = (i / cols) | 0
        ctx.fillStyle = tone[i] ? rgba(ink.accent, heat[i] * 0.55) : rgba(ink.line, heat[i] * 0.1)
        ctx.fillRect(c * CELL + 1, r * CELL + 1, CELL - 1, CELL - 1)
        heat[i] = Math.max(0, heat[i] - dt * 0.9)
      }

      drawGrid()

      // Línea de escaneo horizontal
      scanY = (scanY + dt * 60) % (height + 120)
      const y = Math.round(scanY - 60) + 0.5
      ctx.strokeStyle = rgba(ink.accent, 0.45)
      ctx.beginPath()
      ctx.moveTo(0, y)
      ctx.lineTo(width, y)
      ctx.stroke()

      raf = requestAnimationFrame(frame)
    }

    const onResize = () => {
      resize()
      if (reduceMotion) drawGrid()
    }
    resize()
    window.addEventListener('resize', onResize)
    if (reduceMotion) {
      drawGrid()
    } else {
      window.addEventListener('pointermove', onMove, { passive: true })
      document.addEventListener('mouseleave', onLeave)
      raf = requestAnimationFrame(frame)
    }

    return () => {
      cancelAnimationFrame(raf)
      window.removeEventListener('resize', onResize)
      window.removeEventListener('pointermove', onMove)
      document.removeEventListener('mouseleave', onLeave)
    }
  }, [variant])

  return (
    <canvas
      ref={canvasRef}
      style={{
        position: variant === 'panel' ? 'fixed' : 'absolute',
        top: 0,
        left: 0,
        width: '100%',
        height: '100%',
        pointerEvents: 'none',
        zIndex: variant === 'panel' ? 0 : 1,
      }}
      aria-hidden="true"
    />
  )
}
