import { useState } from 'react'
import InicioSesionPage from './InicioSesionPage.jsx'
import PortalPage from './pages/PortalPage.jsx'
import { clearAnalystSession, getAnalystSession, saveAnalystSession } from './services/sesionAnalista.js'

export default function App() {
  const [analista, setAnalista] = useState(getAnalystSession)
  const [aviso, setAviso] = useState('')

  function ingresar(sesion) {
    if (sesion.rol !== 'ANALISTA') {
      setAviso('Este portal es solo para analistas de crédito.')
      return
    }
    setAviso('')
    saveAnalystSession(sesion)
    setAnalista(sesion)
  }

  function salir() {
    clearAnalystSession()
    setAnalista(null)
  }

  if (analista) {
    document.title = 'BanQuito · Recaudación y cobro preventivo'
    return <PortalPage analista={analista} onSalir={salir} />
  }
  document.title = 'BanQuito · Recaudación'
  return <InicioSesionPage onLogin={ingresar} aviso={aviso} />
}
