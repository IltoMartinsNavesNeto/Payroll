import { useEffect, useState } from 'react'
import { api, qs } from '../api'
import type { Campo } from './Formulario'

/** Converte os campos personalizados ativos da empresa em campos de formulário (gravados em camposExtras.<chave>). */
export function useCamposExtras(empresaId?: number | null): Campo[] {
  const [campos, setCampos] = useState<Campo[]>([])
  useEffect(() => {
    if (!empresaId) return
    api.get(`/api/campos-personalizados/ativos${qs({ entidade: 'COLABORADOR', empresaId })}`)
      .then((lista: any[]) => setCampos(lista.map((c) => ({
        nome: `camposExtras.${c.chave}`,
        rotulo: c.rotulo,
        obrigatorio: c.obrigatorio,
        tipo: c.tipo === 'NUMERO' ? 'numero' : c.tipo === 'DATA' ? 'data' : c.tipo === 'BOOLEANO' ? 'bool' : c.tipo === 'LISTA' ? 'select' : 'texto',
        opcoes: c.tipo === 'LISTA' ? String(c.opcoes ?? '').split(',').map((o: string) => o.trim()).filter(Boolean).map((o: string) => ({ valor: o, rotulo: o })) : undefined,
      } as Campo))))
      .catch(() => setCampos([]))
  }, [empresaId])
  return campos
}
