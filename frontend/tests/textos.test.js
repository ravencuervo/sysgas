import { PGlite } from '@electric-sql/pglite'
import { readFile, readdir } from 'node:fs/promises'
import test from 'node:test'
import assert from 'node:assert/strict'
import { deepRepair, repairText } from '../src/lib/text.js'

test('repara acentos mal codificados y respeta los textos correctos', () => {
  assert.equal(repairText('BalÃ³n PortÃ¡til (5 kg)'), 'Balón Portátil (5 kg)')
  assert.equal(repairText('38 cm alto Ã— 23 cm Ã¸'), '38 cm alto × 23 cm ø')
  assert.equal(repairText('RECALIFICACIÃ“N VENCIDA'), 'RECALIFICACIÓN VENCIDA')
  assert.equal(repairText('Balón ya correcto'), 'Balón ya correcto')
  assert.equal(repairText('Ñandú → ok'), 'Ñandú → ok')
  assert.deepEqual(deepRepair({ a: ['PanaderÃ­as'], n: 5, z: null }), { a: ['Panaderías'], n: 5, z: null })
})

test('la migración repara los textos ya guardados en la base', async () => {
  const db = new PGlite()
  await db.exec(await readFile(new URL('./schema-fixture.sql', import.meta.url), 'utf8'))
  const dir = new URL('../../supabase/migrations/', import.meta.url)
  for (const name of (await readdir(dir)).filter((n) => n.endsWith('.sql')).sort()) {
    await db.exec(await readFile(new URL(name, dir), 'utf8'))
  }
  const row = async (t) => (await db.query('select public.reparar_mojibake($1) r', [t])).rows[0].r
  assert.equal(await row('BalÃ³n Familiar'), 'Balón Familiar')
  assert.equal(await row('Balón Familiar'), 'Balón Familiar')
  assert.equal(await row(null), null)
  await db.close()
})
