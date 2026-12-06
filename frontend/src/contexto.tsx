import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react'
import { Alert, Snackbar } from '@mui/material'
import { api, token } from './api'

export type Usuario = { id: number; nome: string; email: string; papel: 'ADMIN' | 'RH' | 'GESTOR' | 'COLABORADOR'; empresaId: number | null }
export type Empresa = { id: number; razaoSocial: string; nomeFantasia?: string; cnpj: string; status: string }

type Ctx = {
  usuario: Usuario | null
  entrar: (email: string, senha: string) => Promise<void>
  sair: () => void
  empresas: Empresa[]
  empresaId: number | null
  setEmpresaId: (id: number | null) => void
  recarregarEmpresas: () => Promise<void>
  avisar: (mensagem: string, tipo?: 'success' | 'error' | 'info' | 'warning') => void
  pode: (...papeis: string[]) => boolean
}

const Contexto = createContext<Ctx>(null as unknown as Ctx)
export const useApp = () => useContext(Contexto)

export function Provedor({ children }: { children: ReactNode }) {
  const [usuario, setUsuario] = useState<Usuario | null>(null)
  const [carregando, setCarregando] = useState(!!token.get())
  const [empresas, setEmpresas] = useState<Empresa[]>([])
  const [empresaId, setEmpresaIdState] = useState<number | null>(Number(localStorage.getItem('payroll.empresa')) || null)
  const [aviso, setAviso] = useState<{ msg: string; tipo: 'success' | 'error' | 'info' | 'warning' } | null>(null)

  const setEmpresaId = (id: number | null) => {
    setEmpresaIdState(id)
    if (id) localStorage.setItem('payroll.empresa', String(id))
    else localStorage.removeItem('payroll.empresa')
  }

  const recarregarEmpresas = useCallback(async () => {
    const lista = await api.get<Empresa[]>('/api/empresas')
    setEmpresas(lista)
    setEmpresaIdState((atual) => (atual && lista.some((e) => e.id === atual) ? atual : lista[0]?.id ?? null))
  }, [])

  useEffect(() => {
    if (!token.get()) return
    api.get<Usuario>('/api/auth/eu')
      .then(async (u) => {
        setUsuario(u)
        if (u.papel !== 'COLABORADOR') await recarregarEmpresas()
        if (u.empresaId) setEmpresaId(u.empresaId)
      })
      .catch(() => token.set(null))
      .finally(() => setCarregando(false))
  }, [recarregarEmpresas])

  const entrar = async (email: string, senha: string) => {
    const r = await api.post<{ token: string; usuario: Usuario }>('/api/auth/login', { email, senha })
    token.set(r.token)
    setUsuario(r.usuario)
    if (r.usuario.papel !== 'COLABORADOR') await recarregarEmpresas()
    if (r.usuario.empresaId) setEmpresaId(r.usuario.empresaId)
  }

  const sair = () => {
    token.set(null)
    setUsuario(null)
    window.location.href = '/login'
  }

  const pode = (...papeis: string[]) => !!usuario && papeis.includes(usuario.papel)
  const avisar = (msg: string, tipo: 'success' | 'error' | 'info' | 'warning' = 'success') => setAviso({ msg, tipo })

  if (carregando) return null
  return (
    <Contexto.Provider value={{ usuario, entrar, sair, empresas, empresaId, setEmpresaId, recarregarEmpresas, avisar, pode }}>
      {children}
      <Snackbar open={!!aviso} autoHideDuration={6000} onClose={() => setAviso(null)} anchorOrigin={{ vertical: 'bottom', horizontal: 'center' }}>
        <Alert severity={aviso?.tipo} variant="filled" onClose={() => setAviso(null)} sx={{ maxWidth: 700 }}>
          {aviso?.msg}
        </Alert>
      </Snackbar>
    </Contexto.Provider>
  )
}

/** Executa uma ação da API mostrando erro/sucesso no rodapé. */
export function useAcao() {
  const { avisar } = useApp()
  return async <T,>(fn: () => Promise<T>, sucesso?: string): Promise<T | undefined> => {
    try {
      const r = await fn()
      if (sucesso) avisar(sucesso)
      return r
    } catch (e) {
      avisar((e as Error).message, 'error')
      return undefined
    }
  }
}
