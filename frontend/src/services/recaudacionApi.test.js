import { afterEach, beforeEach, test } from 'node:test'
import assert from 'node:assert/strict'
import {
  cargarArchivoRecaudacion,
  ejecutarDebitoPreventivo,
  listarOrdenes,
  obtenerNovedades,
} from './recaudacionApi.js'
import { saveAnalystSession } from './sesionAnalista.js'

const fetchOriginal = globalThis.fetch

beforeEach(() => {
  const valores = new Map()
  globalThis.sessionStorage = {
    getItem: (clave) => valores.get(clave) || null,
    setItem: (clave, valor) => valores.set(clave, valor),
  }
  saveAnalystSession({ cedula: '1799999901', nombre: 'Analista de prueba' })
})

afterEach(() => {
  globalThis.fetch = fetchOriginal
  delete globalThis.sessionStorage
})

test('el disparo del débito usa POST con las cabeceras del analista', async () => {
  globalThis.fetch = async (url, opciones) => {
    assert.equal(url, '/api/analista/debitos-preventivos')
    assert.equal(opciones.method, 'POST')
    assert.equal(opciones.headers['X-Rol'], 'ANALISTA')
    assert.equal(opciones.headers['X-Identificacion'], '1799999901')
    return Response.json({ ordenesCreadas: 3 })
  }
  const resumen = await ejecutarDebitoPreventivo()
  assert.equal(resumen.ordenesCreadas, 3)
})

test('el listado envía fecha, estado y página', async () => {
  globalThis.fetch = async (url) => {
    assert.equal(url, '/api/analista/debitos-preventivos?page=2&fecha=2026-10-31&estado=PARCIAL')
    return Response.json({ content: [] })
  }
  await listarOrdenes({ fecha: '2026-10-31', estado: 'PARCIAL', pagina: 2 })
})

test('la carga del archivo envía el nombre y el texto sin transformar', async () => {
  globalThis.fetch = async (url, opciones) => {
    assert.equal(url, '/api/analista/archivos-recaudacion/carga?nombre=REC_20261031_001.csv')
    assert.equal(opciones.headers['Content-Type'], 'text/plain')
    assert.equal(opciones.body, 'H,x\n')
    return Response.json({ estado: 'PROCESADO' })
  }
  const resultado = await cargarArchivoRecaudacion('REC_20261031_001.csv', 'H,x\n')
  assert.equal(resultado.estado, 'PROCESADO')
})

test('las novedades se devuelven como texto', async () => {
  globalThis.fetch = async () => new Response('H,REC\n', { headers: { 'content-type': 'text/plain' } })
  assert.equal(await obtenerNovedades(4), 'H,REC\n')
})

test('un error del servidor muestra el detalle', async () => {
  globalThis.fetch = async () => Response.json({ detail: 'Servicio no disponible' }, { status: 503 })
  await assert.rejects(ejecutarDebitoPreventivo(), /Servicio no disponible/)
})
