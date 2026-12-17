const dinero = new Intl.NumberFormat('es-EC', { style: 'currency', currency: 'USD' })
export function formatearDinero(monto) {
  return dinero.format(monto ?? 0)
}

export function formatearFechaHora(valor) {
  if (!valor) {
    return '-'
  }
  const fecha = new Date(valor)
  return Number.isNaN(fecha.getTime())
    ? valor
    : fecha.toLocaleString('es-EC', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' })
}

export function Paginacion({ pagina, onPagina }) {
  if (!pagina || pagina.totalPages <= 1) {
    return null
  }
  return (
    <div className="bq-acciones">
      <span className="bq-pequeno bq-texto-2">
        Página {pagina.number + 1} de {pagina.totalPages} · {pagina.totalElements} registros
      </span>
      <button className="bq-btn bq-btn-secundario bq-btn-sm" type="button" disabled={pagina.number === 0} onClick={() => onPagina(pagina.number - 1)}>
        Anterior
      </button>
      <button
        className="bq-btn bq-btn-secundario bq-btn-sm"
        type="button"
        disabled={pagina.number + 1 >= pagina.totalPages}
        onClick={() => onPagina(pagina.number + 1)}
      >
        Siguiente
      </button>
    </div>
  )
}
