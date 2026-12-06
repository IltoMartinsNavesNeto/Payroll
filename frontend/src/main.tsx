import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'
import { CssBaseline, ThemeProvider, createTheme } from '@mui/material'
import { Provedor } from './contexto'
import { App } from './App'

const tema = createTheme({
  palette: { primary: { main: '#1f4e79' }, secondary: { main: '#2e7d32' }, background: { default: '#f5f7fa' } },
  shape: { borderRadius: 8 },
  components: { MuiButton: { defaultProps: { disableElevation: true }, styleOverrides: { root: { textTransform: 'none' } } } },
})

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
