import { Navigate, Route, Routes } from 'react-router-dom'
import { useApp } from './contexto'
import { Layout } from './components/Layout'
import { Login, TrocarSenha } from './pages/Login'
import { Painel } from './pages/Painel'
import { Configuracao } from './pages/Configuracao'
import { Empresas } from './pages/Empresas'
import { Filiais, Departamentos, Cargos, Feriados, Usuarios, Campos } from './pages/Cadastros'
import { Colaboradores } from './pages/Colaboradores'
import { Admissao } from './pages/Admissao'
import { Ficha } from './pages/Ficha'
import { Aprovacoes } from './pages/Aprovacoes'
import { Automacoes } from './pages/Automacoes'
import { Caixa } from './pages/Caixa'

export function App() {
  const { usuario } = useApp()
  if (!usuario) {
    return (
      <Routes>
        <Route path="*" element={<Login />} />
      </Routes>
    )
  }
  const inicio = usuario.papel === 'COLABORADOR' ? '/caixa' : '/'
  return (
    <Routes>
      <Route path="/login" element={<Navigate to={inicio} replace />} />
      <Route element={<Layout />}>
        <Route index element={usuario.papel === 'COLABORADOR' ? <Navigate to="/caixa" replace /> : <Painel />} />
        <Route path="configuracao" element={<Configuracao />} />
        <Route path="empresas" element={<Empresas />} />
        <Route path="filiais" element={<Filiais />} />
        <Route path="departamentos" element={<Departamentos />} />
        <Route path="cargos" element={<Cargos />} />
        <Route path="feriados" element={<Feriados />} />
        <Route path="usuarios" element={<Usuarios />} />
        <Route path="campos" element={<Campos />} />
        <Route path="colaboradores" element={<Colaboradores />} />
        <Route path="colaboradores/novo" element={<Admissao />} />
        <Route path="colaboradores/:id" element={<Ficha />} />
        <Route path="aprovacoes" element={<Aprovacoes />} />
        <Route path="automacoes" element={<Automacoes />} />
        <Route path="caixa" element={<Caixa />} />
        <Route path="senha" element={<TrocarSenha />} />
        <Route path="*" element={<Navigate to={inicio} replace />} />
      </Route>
    </Routes>
  )
}
