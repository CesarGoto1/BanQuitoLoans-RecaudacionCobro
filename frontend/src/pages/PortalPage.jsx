import { useState } from 'react'
import DebitoPreventivoPagina from './DebitoPreventivoPagina.jsx'
import ArchivoRecaudacionPagina from './ArchivoRecaudacionPagina.jsx'

const SECCIONES = [
  { id: 'debito', etiqueta: 'Débito preventivo', pagina: DebitoPreventivoPagina },
  { id: 'archivo', etiqueta: 'Archivo de recaudación', pagina: ArchivoRecaudacionPagina },
]

export default function PortalPage({ analista, onSalir }) {
  const [seccionId, setSeccionId] = useState(SECCIONES[0].id)
  const Pagina = SECCIONES.find((seccion) => seccion.id === seccionId).pagina

  return (
    <>
      <header className="bq-cabecera">
        <div className="bq-marca">
          <img className="bq-logo" src="/logo-bq.png" alt="BanQuito" />
          <span className="bq-marca-nombre">BanQuito</span>
          <span className="bq-marca-app">Recaudación y cobro preventivo</span>
        </div>
        <div className="bq-cabecera-usuario">
          <span>{analista.nombre}</span>
          <button type="button" className="bq-btn bq-btn-secundario bq-btn-sm" onClick={onSalir}>
            Cerrar sesión
          </button>
        </div>
      </header>
      <nav className="bq-menu">
        {SECCIONES.map((seccion) => (
          <button
            key={seccion.id}
            type="button"
            className="bq-menu-item"
            aria-current={seccion.id === seccionId ? 'page' : undefined}
            onClick={() => setSeccionId(seccion.id)}
          >
            {seccion.etiqueta}
          </button>
        ))}
      </nav>
      <main className="bq-portal-contenido">
        <Pagina />
      </main>
    </>
  )
}
