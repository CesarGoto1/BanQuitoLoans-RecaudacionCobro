import { Fragment, useCallback, useEffect, useState } from 'react'
import { ejecutarDebitoPreventivo, listarOrdenes, obtenerOrden, reintentarDebitos } from '../services/recaudacionApi.js'
import { formatearDinero, formatearFechaHora, Paginacion } from '../formato.jsx'

const ESTADOS = {
  PENDIENTE: { etiqueta: 'Pendiente', clase: 'bq-estado-info' },
  PARCIAL: { etiqueta: 'Pago parcial', clase: 'bq-estado-aviso' },
  SIN_FONDOS: { etiqueta: 'Sin fondos', clase: 'bq-estado-peligro' },
  COMPLETADA: { etiqueta: 'Completada', clase: 'bq-estado-exito' },
  FALLIDA: { etiqueta: 'Fallida', clase: 'bq-estado-peligro' },
  EN_CONCILIACION: { etiqueta: 'En conciliación', clase: 'bq-estado-aviso' },
}

export default function DebitoPreventivoPagina() {
  const [ordenes, setOrdenes] = useState([])
  const [infoPagina, setInfoPagina] = useState(null)
  const [pagina, setPagina] = useState(0)
  const [estado, setEstado] = useState('')
  const [resumen, setResumen] = useState(null)
  const [abierta, setAbierta] = useState(null)
  const [detalle, setDetalle] = useState(null)
  const [cargando, setCargando] = useState(true)
  const [ejecutando, setEjecutando] = useState(false)
  const [error, setError] = useState('')

  const cargar = useCallback(async () => {
    setCargando(true)
    setError('')
    try {
      const datos = await listarOrdenes({ estado, pagina })
      setOrdenes(datos.content ?? [])
      setInfoPagina(datos.page ?? null)
    } catch (e) {
      setError(e.message)
    } finally {
      setCargando(false)
    }
  }, [estado, pagina])

  useEffect(() => {
    cargar()
  }, [cargar])

  async function disparar(accion) {
    setEjecutando(true)
    setError('')
    try {
      setResumen(await accion())
      setAbierta(null)
      await cargar()
    } catch (e) {
      setError(e.message)
    } finally {
      setEjecutando(false)
    }
  }

  async function verDetalle(id) {
    if (abierta === id) {
      setAbierta(null)
      return
    }
    setAbierta(id)
    setDetalle(null)
    try {
      setDetalle(await obtenerOrden(id))
    } catch (e) {
      setError(e.message)
    }
  }

  return (
    <div className="bq-pagina">
      <div className="bq-titulo-pagina">
        <div>
          <h1>Débito preventivo</h1>
          <p className="bq-pequeno bq-texto-2">
            Cuotas vigentes o vencidas de la fecha de negocio. Si la cuenta principal no alcanza, Pasivos barre las demás cuentas activas del cliente.
          </p>
        </div>
        <div className="bq-acciones">
          <button type="button" className="bq-btn bq-btn-primario bq-btn-sm" disabled={ejecutando} onClick={() => disparar(ejecutarDebitoPreventivo)}>
            {ejecutando ? 'Procesando...' : 'Ejecutar débito del día'}
          </button>
          <button type="button" className="bq-btn bq-btn-secundario bq-btn-sm" disabled={ejecutando} onClick={() => disparar(reintentarDebitos)}>
            Reintentar vencidos
          </button>
        </div>
      </div>

      {error ? (
        <div className="bq-alerta bq-alerta-peligro" role="alert">
          <strong>No se pudo completar</strong>
          <p>{error}</p>
        </div>
      ) : null}

      {resumen ? (
        <div className="bq-alerta bq-alerta-info" role="status">
          <strong>Resultado de la ejecución · {resumen.fechaNegocio}</strong>
          <p>
            {resumen.ordenesCreadas} órdenes nuevas, {resumen.ordenesProcesadas} procesadas. Completadas {resumen.completadas}, parciales {resumen.parciales},
            sin fondos {resumen.sinFondos}, en conciliación {resumen.enConciliacion}, fallidas {resumen.fallidas}. Cobrado {formatearDinero(resumen.montoCobrado)} de{' '}
            {formatearDinero(resumen.montoSolicitado)}.
          </p>
        </div>
      ) : null}

      <div className="bq-campo">
        <label className="bq-label" htmlFor="estado">
          Estado
        </label>
        <select
          className="bq-select"
          id="estado"
          value={estado}
          onChange={(evento) => {
            setPagina(0)
            setEstado(evento.target.value)
          }}
        >
          <option value="">Todos</option>
          {Object.entries(ESTADOS).map(([valor, { etiqueta }]) => (
            <option key={valor} value={valor}>
              {etiqueta}
            </option>
          ))}
        </select>
      </div>

      {cargando ? (
        <div className="bq-tarjeta">
          <p className="bq-texto-2">Cargando órdenes de cobro...</p>
        </div>
      ) : ordenes.length === 0 ? (
        <div className="bq-tarjeta">
          <div className="bq-alerta bq-alerta-info">
            <strong>Sin órdenes</strong>
            <p>No hay órdenes de cobro para la fecha de negocio con este filtro.</p>
          </div>
        </div>
      ) : (
        <div className="bq-tabla-contenedor">
          <table className="bq-tabla">
            <thead>
              <tr>
                <th>Operación</th>
                <th>Cliente</th>
                <th className="bq-num">Solicitado</th>
                <th className="bq-num">Cobrado</th>
                <th>Estado</th>
                <th>Próximo intento</th>
                <th>Acción</th>
              </tr>
            </thead>
            <tbody>
              {ordenes.map((orden) => (
                <Fragment key={orden.idOrdenCobro}>
                  <tr>
                    <td className="bq-mono">{orden.numeroOperacion}</td>
                    <td className="bq-mono">{orden.cedulaCliente}</td>
                    <td className="bq-num bq-monto">{formatearDinero(orden.montoSolicitado)}</td>
                    <td className="bq-num">{formatearDinero(orden.montoCobrado)}</td>
                    <td>
                      <span className={`bq-estado ${ESTADOS[orden.estado]?.clase ?? 'bq-estado-neutro'}`}>
                        {ESTADOS[orden.estado]?.etiqueta ?? orden.estado}
                      </span>
                    </td>
                    <td>{formatearFechaHora(orden.siguienteIntentoEn)}</td>
                    <td>
                      <button type="button" className="bq-btn bq-btn-secundario bq-btn-sm" onClick={() => verDetalle(orden.idOrdenCobro)}>
                        {abierta === orden.idOrdenCobro ? 'Ocultar' : 'Intentos'}
                      </button>
                    </td>
                  </tr>
                  {abierta === orden.idOrdenCobro ? (
                    <tr>
                      <td colSpan={7}>
                        {detalle ? <Intentos intentos={detalle.intentos} /> : <span className="bq-texto-2">Cargando intentos...</span>}
                      </td>
                    </tr>
                  ) : null}
                </Fragment>
              ))}
            </tbody>
          </table>
          <Paginacion pagina={infoPagina} onPagina={setPagina} />
        </div>
      )}
    </div>
  )
}

function Intentos({ intentos }) {
  if (!intentos?.length) {
    return <span className="bq-texto-2">La orden aún no tiene intentos.</span>
  }
  return (
    <table className="bq-tabla">
      <thead>
        <tr>
          <th>#</th>
          <th>Estado</th>
          <th className="bq-num">Solicitado</th>
          <th className="bq-num">Cobrado</th>
          <th>Cuentas debitadas</th>
          <th>Solicitado en</th>
        </tr>
      </thead>
      <tbody>
        {intentos.map((intento) => (
          <tr key={intento.secuencia}>
            <td>{intento.secuencia}</td>
            <td>{intento.estado}</td>
            <td className="bq-num">{formatearDinero(intento.montoSolicitado)}</td>
            <td className="bq-num">{formatearDinero(intento.montoCobrado)}</td>
            <td>
              {intento.detalles.length === 0
                ? '-'
                : intento.detalles.map((detalle) => (
                    <div key={detalle.numeroCuenta} className="bq-mono bq-pequeno">
                      {detalle.numeroCuenta} · {detalle.tipo === 'PRINCIPAL' ? 'Principal' : 'Secundaria'} · {formatearDinero(detalle.montoCobrado)}
                    </div>
                  ))}
            </td>
            <td>{formatearFechaHora(intento.solicitadoEn)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}
