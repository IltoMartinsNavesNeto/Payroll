import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Box, Button } from '@mui/material'
import { api, fmt, qs } from '../api'
import { useAcao, useApp } from '../contexto'
import { Cabecalho, Tabela } from '../components/CrudPage'
import { MOTIVOS_SALARIO, rotulo } from '../rotulos'

export function Aprovacoes() {
  const { empresaId, usuario } = useApp()
  const acao = useAcao()
  const navegar = useNavigate()
  const [linhas, setLinhas] = useState<any[] | null>(null)
  const carregar = useCallback(() => {
    acao(() => api.get('/api/alteracoes-salariais/pendentes' + qs({ empresaId }))).then((r) => r && setLinhas(r))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [empresaId])
  useEffect(carregar, [carregar])
  return (
    <Box>
      <Cabecalho titulo="Aprovações salariais" descricao="Alterações acima do percentual configurado nos parâmetros. Quem solicitou não pode aprovar a própria solicitação." />
      <Tabela
        linhas={linhas}
        vazio="Nenhuma alteração pendente."
        colunas={[
          { campo: 'colaboradorNome', rotulo: 'Colaborador' },
          { campo: 'salarioAnterior', rotulo: 'Atual', formato: fmt.moeda },
          { campo: 'salarioNovo', rotulo: 'Proposto', formato: fmt.moeda },
          { campo: 'percentual', rotulo: '%', formato: (v) => `${Number(v).toFixed(2)}%` },
          { campo: 'dataVigencia', rotulo: 'Vigência', formato: fmt.data },
          { campo: 'motivo', rotulo: 'Motivo', formato: (v) => rotulo(MOTIVOS_SALARIO, v) },
          { campo: 'observacao', rotulo: 'Observação' },
          { campo: 'solicitadoPor', rotulo: 'Solicitado por' },
        ]}
        acoes={(l) => (
          <>
            <Button size="small" onClick={() => navegar(`/colaboradores/${l.colaboradorId}`)}>Ficha</Button>
            <Button size="small" color="success" disabled={l.solicitadoPor === usuario?.email} onClick={async () => {
              if (await acao(() => api.post(`/api/alteracoes-salariais/${l.id}/aprovar`), 'Aprovado.') !== undefined) carregar()
            }}>Aprovar</Button>
            <Button size="small" color="error" onClick={async () => {
              const motivo = prompt('Motivo da rejeição:')
              if (!motivo) return
              if (await acao(() => api.post(`/api/alteracoes-salariais/${l.id}/rejeitar`, { motivo }), 'Rejeitado.') !== undefined) carregar()
            }}>Rejeitar</Button>
          </>
        )}
      />
    </Box>
  )
}
