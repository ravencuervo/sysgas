import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync, existsSync } from 'node:fs'
import { resolve } from 'node:path'

const frontendRoot = resolve(import.meta.dirname, '..')

test('PM-01: el manifiesto existe y trae lo suyo (short_name <= 12, start_url, display)', () => {
  const manifestPath = resolve(frontendRoot, 'public/manifest.webmanifest')
  assert.ok(existsSync(manifestPath), 'manifest.webmanifest no existe en public/')
  const content = JSON.parse(readFileSync(manifestPath, 'utf8'))
  assert.ok(content.name, 'Falta name en el manifiesto')
  assert.ok(content.short_name, 'Falta short_name en el manifiesto')
  assert.ok(content.short_name.length <= 12, `short_name "${content.short_name}" supera 12 letras`)
  assert.equal(content.display, 'standalone', 'display debe ser standalone')
  assert.ok(content.start_url, 'Falta start_url en el manifiesto')
})

test('PM-02: los íconos miden lo que dicen y al menos uno es maskable', () => {
  const manifestPath = resolve(frontendRoot, 'public/manifest.webmanifest')
  assert.ok(existsSync(manifestPath), 'manifest.webmanifest no existe')
  const content = JSON.parse(readFileSync(manifestPath, 'utf8'))
  const icons = content.icons || []
  assert.ok(icons.length >= 2, 'Debe haber al menos 2 íconos declarados (192 y 512)')
  
  const has192 = icons.some(i => i.sizes === '192x192' && existsSync(resolve(frontendRoot, 'public', i.src.replace(/^\//, ''))))
  const has512 = icons.some(i => i.sizes === '512x512' && existsSync(resolve(frontendRoot, 'public', i.src.replace(/^\//, ''))))
  const hasMaskable = icons.some(i => (i.purpose || '').includes('maskable'))

  assert.ok(has192, 'Debe existir un ícono físico de 192x192 en public/')
  assert.ok(has512, 'Debe existir un ícono físico de 512x512 en public/')
  assert.ok(hasMaskable, 'Debe existir al menos un ícono con purpose: maskable')
})

test('PM-03: cada pantalla (index.html) enlaza el manifiesto y tiene viewport', () => {
  const html = readFileSync(resolve(frontendRoot, 'index.html'), 'utf8')
  assert.match(html, /<link[^>]+rel=["']manifest["'][^>]*>/i, 'index.html no enlaza el manifest')
  assert.match(html, /<meta[^>]+name=["']viewport["'][^>]*content=["'][^"']*width=device-width/i, 'index.html no tiene viewport mobile')
})

test('PM-04: el service worker no guarda lo de una persona (solo por red)', () => {
  const swPath = resolve(frontendRoot, 'public/sw.js')
  assert.ok(existsSync(swPath), 'sw.js no existe en public/')
  const swCode = readFileSync(swPath, 'utf8')
  assert.match(swCode, /solo-red|networkOnly|NO_CACHE|personas/i, 'sw.js debe declarar exclusión de caché para datos de personas')
  assert.match(swCode, /\/api\/pedidos|\/pedidos|\/auth|\/historial/, 'sw.js debe excluir rutas personales de pedidos o historial')
})

test('PM-05: el service worker sólo cachea assets estáticos públicos', () => {
  const swPath = resolve(frontendRoot, 'public/sw.js')
  assert.ok(existsSync(swPath), 'sw.js no existe en public/')
  const swCode = readFileSync(swPath, 'utf8')
  assert.match(swCode, /STATIC_ASSETS|CACHE_NAME|PRECACHE/i, 'sw.js debe definir una lista blanca de assets estáticos')
  assert.doesNotMatch(swCode, /localStorage|sessionStorage|indexedDB.*password|auth_token/, 'sw.js no debe manipular tokens de personas')
})
