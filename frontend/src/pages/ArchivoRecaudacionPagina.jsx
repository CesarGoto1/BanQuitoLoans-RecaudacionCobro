import { useCallback, useEffect, useState } from 'react'
import { cargarArchivoRecaudacion, listarArchivos, obtenerNovedades, solicitarArchivoRecaudacion } from '../services/recaudacionApi.js'
import { formatearDinero, Paginacion } from '../formato.jsx'

export default function ArchivoRecaudacionPagina() {
  const [archivos, setArchivos] = useState([])
  const [infoPagina, setInfoPagina] = useState(null)
  const [pagina, setPagina] = useState(0)
  const [resultado, setResultado] = useState(null)
  const [novedades, setNovedades] = useState(null)
  const [ocupado, setOcupado] = useState(false)
  const [error, setError] = useState('')

  const cargar = useCallback(async () => {
    try {
      const datos = await listarArchivos(pagina)
      setArchivos(datos.content ?? [])
      setInfoPagina(datos.page ?? null)
    } catch (e) {
      setError(e.message)
    }
  }, [pagina])

  useEffect(() => {
    cargar()
  }, [cargar])

  async function ejecutar(accion) {
    setOcupado(true)
    setError('')
    try {
      setResultado(await accion())
      await cargar()
    } catch (e) {
      setError(e.message)
    } finally {
      setOcupado(false)
    }
  }

  async function subir(evento) {
    const archivo = evento.target.files?.[0]
    evento.target.value = ''
    if (archivo) {
      await ejecutar(async () => cargarArchivoRecaudacion(archivo.name, await archivo.text()))
    }
  }

  async function verNovedades(idArchivo) {
    setError('')
    try {
      setNovedades({ idArchivo, texto: await obtenerNovedades(idArchivo) })
    } catch (e) {
      setError(e.message)
    }
  }

  return (
    <div className="bq-pagina">
      <div className="bq-titulo-pagina">
        <div>
          <h1>Archivo de recaudación</h1>
          <p className="bq-pequeno bq-texto-2">
            Solicita a Pasivos el archivo REC de la fecha de negocio, o carga uno manualmente. Cada cobro se aplica en Cartera y se genera el archivo de novedades.
          </p>
        </div>
        <div className="bq-acciones">
          <button type="button" className="bq-btn bq-btn-primario bq-btn-sm" disabled={ocupado} onClick={() => ejecutar(solicitarArchivoRecaudacion)}>
            {ocupado ? 'Procesando...' : 'Solicitar y procesar archivo del día'}
          </button>
          <label className="bq-btn bq-btn-secundario bq-btn-sm">
            Cargar archivo REC
            <input type="file" accept=".csv,text/csv,text/plain" hidden disabled={ocupado} onChange={subir} />
          </label>
        </div>
      </div>

      {error ? (
        <div className="bq-alerta bq-alerta-peligro" role="alert">
          <strong>No se pudo completar</strong>
          <p>{error}</p>
        </div>
      ) : null}

      {resultado ? (
        <div className={resultado.estado === 'PROCESADO' ? 'bq-alerta bq-alerta-exito' : 'bq-alerta bq-alerta-aviso'} role="status">
          <strong>
            {resultado.nombreArchivo} · {resultado.estado === 'PROCESADO' ? 'Procesado' : `Rechazado (${resultado.codigoError})`}
          </strong>
          <p>
            Aceptados {resultado.aceptados}, rechazados {resultado.rechazados}, duplicados {resultado.duplicados}. Monto total {formatearDinero(resultado.montoTotal)}.
          </p>
        </div>
      ) : null}

      {archivos.length === 0 ? (
        <div className="bq-tarjeta">
          <div className="bq-alerta bq-alerta-info">
            <strong>Sin archivos</strong>
            <p>Aún no se ha recibido ningún archivo de recaudación.</p>
          </div>
        </div>
      ) : (
        <div className="bq-tabla-contenedor">
          <table className="bq-tabla">
            <thead>
              <tr>
                <th>Archivo</th>
                <th>Estado</th>
                <th>Error</th>
                <th className="bq-num">Aceptados</th>
                <th className="bq-num">Rechazados</th>
                <th className="bq-num">Duplicados</th>
                <th className="bq-num">Monto</th>
                <th>Acción</th>
              </tr>
            </thead>
            <tbody>
              {archivos.map((archivo) => (
                <tr key={archivo.idArchivo}>
                  <td className="bq-mono">{archivo.nombreArchivo}</td>
                  <td>
                    <span className={`bq-estado ${archivo.estado === 'PROCESADO' ? 'bq-estado-exito' : 'bq-estado-peligro'}`}>{archivo.estado}</span>
                  </td>
                  <td className="bq-mono">{archivo.codigoError ?? '-'}</td>
                  <td className="bq-num">{archivo.aceptados}</td>
                  <td className="bq-num">{archivo.rechazados}</td>
                  <td className="bq-num">{archivo.duplicados}</td>
                  <td className="bq-num">{formatearDinero(archivo.montoTotal)}</td>
                  <td>
                    <button type="button" className="bq-btn bq-btn-secundario bq-btn-sm" onClick={() => verNovedades(archivo.idArchivo)}>
                      Novedades
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <Paginacion pagina={infoPagina} onPagina={setPagina} />
        </div>
      )}

      {novedades ? (
        <div className="bq-tarjeta">
          <h2>Novedades del archivo {novedades.idArchivo}</h2>
          <pre className="bq-mono bq-pequeno" style={{ overflowX: 'auto' }}>{novedades.texto}</pre>
        </div>
      ) : null}
    </div>
  )
}
