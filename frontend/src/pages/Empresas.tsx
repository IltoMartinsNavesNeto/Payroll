import { useEffect, useState } from 'react'
import { Button, Dialog, DialogActions, DialogContent, DialogTitle, Alert } from '@mui/material'
import SettingsIcon from '@mui/icons-material/Settings'
import { api, fmt } from '../api'
import { useAcao, useApp } from '../contexto'
import { CrudPage, chipStatus } from '../components/CrudPage'
import { Formulario, camposEndereco, type Campo } from '../components/Formulario'
import { REGIMES, rotulo } from '../rotulos'

const campos: Campo[] = [
  { nome: 'razaoSocial', rotulo: 'Razão social', obrigatorio: true, largura: 4 },
  { nome: 'nomeFantasia', rotulo: 'Nome fantasia', largura: 2 },
  { nome: 'cnpj', rotulo: 'CNPJ', obrigatorio: true, somenteNovo: true, ajuda: 'Não pode ser alterado depois.' },
  { nome: 'inscricaoEstadual', rotulo: 'Inscrição estadual' },
  { nome: 'cnae', rotulo: 'CNAE' },
  { nome: 'regimeTributario', rotulo: 'Regime tributário', tipo: 'select', opcoes: REGIMES, obrigatorio: true },
  { nome: 'email', rotulo: 'E-mail' },
  { nome: 'telefone', rotulo: 'Telefone' },
  ...camposEndereco,
]

const camposParametros: Campo[] = [
  { nome: 'salarioMinimo', rotulo: 'Salário mínimo vigente (R$)', tipo: 'numero', obrigatorio: true, ajuda: 'Confira o valor nacional ou o piso regional/da categoria.' },
  { nome: 'jornadaSemanalPadrao', rotulo: 'Jornada semanal padrão (h)', tipo: 'numero' },
  { nome: 'jornadaMaximaClt', rotulo: 'Jornada máxima CLT (h)', tipo: 'numero', ajuda: 'Lei: até 44h' },
  { nome: 'jornadaMaximaEstagio', rotulo: 'Jornada máx. estágio (h)', tipo: 'numero', ajuda: 'Lei 11.788: até 30h' },
  { nome: 'jornadaMaximaAprendiz', rotulo: 'Jornada máx. aprendiz (h)', tipo: 'numero' },
  { nome: 'idadeMinimaAdmissao', rotulo: 'Idade mínima admissão', tipo: 'numero', ajuda: 'Lei: 16 anos' },
  { nome: 'idadeMinimaAprendiz', rotulo: 'Idade mínima aprendiz', tipo: 'numero', ajuda: 'Lei: 14' },
  { nome: 'idadeMaximaAprendiz', rotulo: 'Idade máxima aprendiz', tipo: 'numero', ajuda: 'Lei: 24' },
  { nome: 'diasRetroativosAdmissao', rotulo: 'Dias retroativos admissão', tipo: 'numero' },
  { nome: 'diasExperiencia1', rotulo: 'Experiência – 1º período (dias)', tipo: 'numero' },
  { nome: 'diasExperiencia2', rotulo: 'Experiência – prorrogação (dias)', tipo: 'numero', ajuda: 'Soma máxima: 90 dias' },
  { nome: 'percentualReajusteSemAprovacao', rotulo: '% reajuste sem aprovação', tipo: 'numero', ajuda: 'Acima disso exige aprovação de outro usuário' },
  { nome: 'antecedenciaMinimaFeriasDias', rotulo: 'Antecedência mínima de férias (dias)', tipo: 'numero', ajuda: 'CLT art. 135: 30 dias' },
  { nome: 'diasAlertaFimExperiencia', rotulo: 'Alerta fim de experiência (dias antes)', tipo: 'numero' },
  { nome: 'diasAlertaFeriasVencendo', rotulo: 'Alerta férias vencendo (dias antes)', tipo: 'numero' },
  { nome: 'prazoPagamentoRescisaoDias', rotulo: 'Prazo pagamento rescisão (dias)', tipo: 'numero', ajuda: 'CLT art. 477: 10 dias' },
  { nome: 'diasBloqueioReadmissao', rotulo: 'Bloqueio de readmissão (dias)', tipo: 'numero', ajuda: 'Portaria 384/92: 90 dias' },
  { nome: 'prefixoMatricula', rotulo: 'Prefixo da matrícula' },
  { nome: 'proximaMatricula', rotulo: 'Próximo número de matrícula', tipo: 'numero' },
  { nome: 'exigirSalarioNaFaixaDoCargo', rotulo: 'Exigir salário dentro da faixa do cargo', tipo: 'bool', largura: 3 },
  { nome: 'permitirReducaoSalarial', rotulo: 'Permitir redução salarial (acordo/CCT)', tipo: 'bool', largura: 3 },
  { nome: 'empresaCidada', rotulo: 'Empresa Cidadã (licenças 180/20 dias)', tipo: 'bool', largura: 3 },
  { nome: 'bloquearFeriasSemAntecedencia', rotulo: 'Bloquear férias sem antecedência mínima', tipo: 'bool', largura: 3 },
  { nome: 'permitirFeriasFracionadas', rotulo: 'Permitir férias fracionadas (até 3 períodos)', tipo: 'bool', largura: 3 },
]

function Parametros({ empresa, fechar }: { empresa: any; fechar: () => void }) {
  const acao = useAcao()
  const [v, setV] = useState<any>(null)
  useEffect(() => {
    acao(() => api.get(`/api/empresas/${empresa.id}/parametros`)).then((r) => (r ? setV(r) : fechar()))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [empresa.id])
  return (
    <Dialog open onClose={fechar} fullWidth maxWidth="lg">
      <DialogTitle>Parâmetros de RH — {empresa.nomeFantasia || empresa.razaoSocial}</DialogTitle>
      <DialogContent>
        <Alert severity="info" sx={{ mb: 1 }}>Estes parâmetros alimentam as regras de admissão, salário, férias e desligamento. Ao salvar, a empresa fica marcada como revisada no guia de configuração.</Alert>
        {v && <Formulario campos={camposParametros} valores={v} onChange={setV} />}
      </DialogContent>
      <DialogActions>
        <Button onClick={fechar}>Cancelar</Button>
        <Button variant="contained" disabled={!v} onClick={async () => {
          if (await acao(() => api.put(`/api/empresas/${empresa.id}/parametros`, { ...v, revisado: true }), 'Parâmetros salvos.') !== undefined) fechar()
        }}>Salvar</Button>
      </DialogActions>
    </Dialog>
  )
}

export function Empresas() {
  const { recarregarEmpresas, pode } = useApp()
  const [param, setParam] = useState<any>(null)
  return (
    <>
      <CrudPage
        titulo="Empresas"
        descricao="Ao cadastrar, a matriz (filial principal) e os parâmetros de RH são criados automaticamente."
        url="/api/empresas"
        podeEditar={pode('ADMIN')}
        colunas={[
          { campo: 'razaoSocial', rotulo: 'Razão social' },
          { campo: 'nomeFantasia', rotulo: 'Fantasia' },
          { campo: 'cnpj', rotulo: 'CNPJ', formato: fmt.cnpj },
          { campo: 'regimeTributario', rotulo: 'Regime', formato: (v) => rotulo(REGIMES, v) },
          { campo: 'status', rotulo: 'Status', formato: chipStatus },
        ]}
        campos={campos}
        novo={() => ({ regimeTributario: 'SIMPLES_NACIONAL', endereco: {} })}
        paraForm={(l) => ({ ...l, endereco: l.endereco ?? {} })}
        statusUrl={(l, s) => `/api/empresas/${l.id}/status/${s}`}
        aoSalvar={recarregarEmpresas}
        extras={(l) => pode('ADMIN', 'RH') && <Button size="small" startIcon={<SettingsIcon />} onClick={() => setParam(l)}>Parâmetros</Button>}
      />
      {param && <Parametros empresa={param} fechar={() => setParam(null)} />}
    </>
  )
}
