import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { CssBaseline, ThemeProvider, useMediaQuery, type PaletteMode } from '@mui/material'
import { criarTema } from './tema'

/** Preferência do usuário: claro, escuro ou seguir o sistema operacional. */
export type Preferencia = PaletteMode | 'sistema'
const CHAVE = 'payroll.tema'

type Ctx = { preferencia: Preferencia; modo: PaletteMode; definir: (p: Preferencia) => void; alternar: () => void }
const Contexto = createContext<Ctx>(null as unknown as Ctx)
export const useModo = () => useContext(Contexto)

export function ProvedorTema({ children }: { children: ReactNode }) {
  const sistemaEscuro = useMediaQuery('(prefers-color-scheme: dark)', { noSsr: true })
  const [preferencia, setPreferencia] = useState<Preferencia>(() => (localStorage.getItem(CHAVE) as Preferencia) || 'sistema')
  const modo: PaletteMode = preferencia === 'sistema' ? (sistemaEscuro ? 'dark' : 'light') : preferencia
  const tema = useMemo(() => criarTema(modo), [modo])

  useEffect(() => {
    document.querySelector('meta[name="theme-color"]')?.setAttribute('content', modo === 'dark' ? '#0e1621' : '#1f4e79')
  }, [modo])

  const definir = (p: Preferencia) => {
    setPreferencia(p)
    localStorage.setItem(CHAVE, p)
  }
  const alternar = () => definir(modo === 'dark' ? 'light' : 'dark')

  return (
    <Contexto.Provider value={{ preferencia, modo, definir, alternar }}>
      <ThemeProvider theme={tema}>
        <CssBaseline />
        {children}
      </ThemeProvider>
    </Contexto.Provider>
  )
}
