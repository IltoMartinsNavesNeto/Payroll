import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import { CssBaseline, ThemeProvider } from '@mui/material'
import '@fontsource-variable/inter'
import { Provedor } from './contexto'
import { App } from './App'
import { tema } from './tema'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <ThemeProvider theme={tema}>
      <CssBaseline />
      <BrowserRouter>
        <Provedor>
          <App />
        </Provedor>
      </BrowserRouter>
    </ThemeProvider>
  </StrictMode>,
)
