import { getAnalystSession } from './sesionAnalista.js'

const API = import.meta.env?.VITE_API ?? '/api'

function cabeceras(extra = {}) {
  return {
    'X-Rol': 'ANALISTA',
    'X-Identificacion': getAnalystSession()?.cedula ?? '',
    ...extra,
  }
}

async function enviar(ruta, opciones = {}) {
  let respuesta
  try {
    respuesta = await fetch(`${API}/analista${ruta}`, {
      ...opciones,
      headers: cabeceras(opciones.headers),
      cache: 'no-store',
    })
  } catch {
    throw new Error('No se pudo conectar con el servidor. Intenta nuevamente.')
  }
  const texto = await respuesta.text()
  const tipo = respuesta.headers.get('content-type') ?? ''
  const cuerpo = tipo.includes('json') && texto ? JSON.parse(texto) : texto
  if (!respuesta.ok) {
    throw new Error(cuerpo?.detail || cuerpo?.title || 'No se pudo completar la operación. Intenta nuevamente.')
  }
  return cuerpo
}

export function ejecutarDebitoPreventivo() {
  return enviar('/debitos-preventivos', { method: 'POST' })
}

export function reintentarDebitos() {
  return enviar('/debitos-preventivos/reintentos', { method: 'POST' })
}

export function listarOrdenes({ fecha, estado, pagina = 0 } = {}) {
  const parametros = new URLSearchParams({ page: pagina })
  if (fecha) {
    parametros.set('fecha', fecha)
  }
  if (estado) {
    parametros.set('estado', estado)
  }
  return enviar(`/debitos-preventivos?${parametros}`)
}

export function obtenerOrden(idOrdenCobro) {
  return enviar(`/debitos-preventivos/${encodeURIComponent(idOrdenCobro)}`)
}

export function solicitarArchivoRecaudacion() {
  return enviar('/archivos-recaudacion', { method: 'POST' })
}

export function cargarArchivoRecaudacion(nombre, contenido) {
  return enviar(`/archivos-recaudacion/carga?nombre=${encodeURIComponent(nombre)}`, {
    method: 'POST',
    headers: { 'Content-Type': 'text/plain' },
    body: contenido,
  })
}

export function listarArchivos(pagina = 0) {
  return enviar(`/archivos-recaudacion?page=${encodeURIComponent(pagina)}`)
}

export function obtenerNovedades(idArchivo) {
  return enviar(`/archivos-recaudacion/${encodeURIComponent(idArchivo)}/novedades`)
}
