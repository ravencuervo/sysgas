import { useEffect } from 'react'
import gsap from 'gsap'
import { ScrollTrigger } from 'gsap/ScrollTrigger'

gsap.registerPlugin(ScrollTrigger)

/**
 * Titulares de sección que se encienden palabra por palabra ligados al scroll.
 * Solo divide títulos con un único nodo de texto (contenido estático).
 */
export function useTitleScrub(selector = '.section-title') {
  useEffect(() => {
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return undefined

    const restored = []
    const ctx = gsap.context(() => {
      document.querySelectorAll(selector).forEach((title) => {
        if (title.childNodes.length !== 1 || title.firstChild.nodeType !== Node.TEXT_NODE) return
        const text = title.textContent
        restored.push([title, text])
        title.setAttribute('aria-label', text)
        title.textContent = ''
        const words = text.split(' ').map((word, i, all) => {
          const span = document.createElement('span')
          span.className = 'scrub-word'
          span.setAttribute('aria-hidden', 'true')
          span.textContent = i < all.length - 1 ? `${word} ` : word
          title.appendChild(span)
          return span
        })
        gsap.fromTo(
          words,
          { opacity: 0.14, y: 18 },
          {
            opacity: 1,
            y: 0,
            ease: 'none',
            stagger: 0.08,
            scrollTrigger: { trigger: title, start: 'top 88%', end: 'top 45%', scrub: 0.6 },
          },
        )
      })
    })

    const refresh = window.setTimeout(() => ScrollTrigger.refresh(), 600)
    return () => {
      window.clearTimeout(refresh)
      ctx.revert()
      restored.forEach(([title, text]) => {
        title.textContent = text
        title.removeAttribute('aria-label')
      })
    }
  }, [selector])
}
