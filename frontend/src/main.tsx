import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import '@fontsource-variable/inter'
import { Provedor } from './contexto'
import { App } from './App'
import { ProvedorTema } from './modo'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <ProvedorTema>
      <BrowserRouter>
        <Provedor>
          <App />
        </Provedor>
      </BrowserRouter>
    </ProvedorTema>
  </StrictMode>,
)
