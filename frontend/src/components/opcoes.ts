import { useEffect, useState } from 'react'
import { api, qs } from '../api'
import type { Opcao } from '../rotulos'

/** Carrega listas de apoio (filiais, departamentos, cargos, colaboradores) da empresa selecionada. */
export function useOpcoes(tipo: 'filiais' | 'departamentos' | 'cargos' | 'colaboradores' | 'estados' | 'empresas' | 'usuarios', empresaId?: number | null) {
  const [opcoes, setOpcoes] = useState<Opcao[]>([])
  useEffect(() => {
    const url =
      tipo === 'colaboradores' ? `/api/colaboradores${qs({ empresaId, size: 500, sort: 'nome' })}`
        : tipo === 'estados' ? '/api/estados'
        : tipo === 'empresas' || tipo === 'usuarios' ? `/api/${tipo}`
        : `/api/${tipo}${qs({ empresaId })}`
    api.get(url).then((r: any) => {
      const lista = Array.isArray(r) ? r : r.content
      setOpcoes(lista
        .filter((x: any) => !x.status || x.status === 'ATIVO')
        .filter((x: any) => x.situacao !== 'DESLIGADO')
        .map((x: any) => ({
          valor: String(x.id ?? x.uf),
          rotulo: tipo === 'colaboradores' ? `${x.matricula} - ${x.nome}` : tipo === 'estados' ? `${x.uf} - ${x.nome}`
            : tipo === 'empresas' ? (x.nomeFantasia || x.razaoSocial) : x.nome,
        })))
    }).catch(() => setOpcoes([]))
  }, [tipo, empresaId])
  return opcoes
}
