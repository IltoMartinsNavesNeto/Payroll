import { useCallback, useEffect, useState, type ReactNode } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import {
  Alert, Box, Button, Chip, CircularProgress, Dialog, DialogActions, DialogContent, DialogTitle, LinearProgress, ListItemIcon,
  ListItemText, Menu, MenuItem, Paper, Stack, Tab, Tabs, Tooltip, Typography, useMediaQuery, type Theme,
} from '@mui/material'
import ExpandMoreIcon from '@mui/icons-material/ExpandMore'
import ArrowBackIcon from '@mui/icons-material/ArrowBack'
import BoltIcon from '@mui/icons-material/Bolt'
import AddIcon from '@mui/icons-material/Add'
import { api, fmt, hoje } from '../api'
import { useAcao, useApp } from '../contexto'
import { CrudPage, Tabela, type Coluna } from '../components/CrudPage'
import { Formulario, camposEndereco, type Campo } from '../components/Formulario'
import { useOpcoes } from '../components/opcoes'
import { useCamposExtras } from '../components/camposExtras'
import { camposBancarios, camposPessoais } from './Admissao'
import { FotoEditavel } from '../components/Foto'
import {
  AVISOS, MOTIVOS_DESLIGAMENTO, MOTIVOS_SALARIO, PARENTESCOS, SITUACOES, TIPOS_AFASTAMENTO, TIPOS_CONTRATO, corSituacao, rotulo,
} from '../rotulos'

const simNao = (v: boolean) => (v ? 'Sim' : 'Não')

/** Lista + diálogo de inclusão, usado nas abas da ficha. */
function SubLista({ titulo, descricao, url, urlNovo, colunas, campos, novo, acoes, recarga, rotuloNovo, podeNovo = true, aoSalvar }: {
  titulo: string
  descricao?: string
  url: string
  urlNovo?: string
  colunas: Coluna[]
  campos?: Campo[] | ((v: any) => Campo[])
  novo?: () => Record<string, any>
  acoes?: (l: any, recarregar: () => void) => ReactNode
  recarga?: number
  rotuloNovo?: string
  podeNovo?: boolean
  aoSalvar?: () => void
}) {
  const { pode } = useApp()
  const acao = useAcao()
  const [linhas, setLinhas] = useState<any[] | null>(null)
  const [form, setForm] = useState<Record<string, any> | null>(null)
  const carregar = useCallback(() => {
    acao(() => api.get(url)).then((r) => r && setLinhas(r))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [url])
  useEffect(carregar, [carregar, recarga])
  const lista = typeof campos === 'function' ? campos(form ?? {}) : campos ?? []
  return (
    <Box sx={{ mb: 3 }}>
      <Stack direction="row" sx={{ alignItems: 'flex-end', justifyContent: 'space-between', mb: 1 }}>
        <Box>
          <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>{titulo}</Typography>
          {descricao && <Typography variant="body2" color="text.secondary">{descricao}</Typography>}
        </Box>
        {campos && podeNovo && pode('ADMIN', 'RH') && <Button startIcon={<AddIcon />} onClick={() => setForm(novo?.() ?? {})}>{rotuloNovo ?? 'Incluir'}</Button>}
      </Stack>
      <Tabela colunas={colunas} linhas={linhas} acoes={acoes && pode('ADMIN', 'RH') ? (l) => acoes(l, carregar) : undefined} />
      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="md">
        <DialogTitle>{rotuloNovo ?? 'Incluir'} — {titulo}</DialogTitle>
        <DialogContent>{form && <Formulario campos={lista} valores={form} onChange={setForm} />}</DialogContent>
        <DialogActions>
          <Button onClick={() => setForm(null)}>Cancelar</Button>
          <Button variant="contained" onClick={async () => {
            if (await acao(() => api.post(urlNovo ?? url, form), 'Registrado.') !== undefined) {
              setForm(null)
              carregar()
              aoSalvar?.()
            }
          }}>Salvar</Button>
        </DialogActions>
      </Dialog>
    </Box>
  )
}

function Info({ rotulo, valor }: { rotulo: string; valor: ReactNode }) {
  return (
    <Box>
      <Typography variant="caption" color="text.secondary">{rotulo}</Typography>
      <Typography variant="body2" sx={{ fontWeight: 500 }}>{valor || '—'}</Typography>
    </Box>
  )
}

const CORES_BOTAO = ['primary', 'secondary', 'success', 'error', 'warning', 'info']
const corBotao = (c?: string) => (CORES_BOTAO.includes(c ?? '') ? c : 'primary') as 'primary'

/**
 * Botões personalizados (automações) da ficha. Mostra até VISIVEIS como botões compactos
 * e agrupa o restante em "Mais ações". Em telas pequenas, tudo vai para o menu.
 */
const VISIVEIS = 2

function Botoes({ id, aoExecutar }: { id: string; aoExecutar: () => void }) {
  const acao = useAcao()
  const { avisar } = useApp()
  const telaPequena = useMediaQuery((t: Theme) => t.breakpoints.down('md'))
  const [botoes, setBotoes] = useState<any[]>([])
  const [menu, setMenu] = useState<HTMLElement | null>(null)
  const [confirmar, setConfirmar] = useState<any>(null)
  const [executando, setExecutando] = useState<number | null>(null)

  useEffect(() => {
    api.get(`/api/automacao/botoes/disponiveis?entidade=COLABORADOR&registroId=${id}`).then(setBotoes).catch(() => setBotoes([]))
  }, [id])
  if (!botoes.length) return null

  const executar = async (b: any) => {
    setConfirmar(null)
    setExecutando(b.id)
    const r = await acao(() => api.post(`/api/automacao/botoes/${b.id}/executar/${id}`))
    setExecutando(null)
    if (r) {
      avisar(`${r.mensagem}${r.acoes?.length ? ' ' + r.acoes.join('; ') : ''}`)
      aoExecutar()
    }
  }
  const disparar = (b: any) => {
    setMenu(null)
    if (b.mensagemConfirmacao) setConfirmar(b)
    else executar(b)
  }

  const limite = telaPequena ? 0 : VISIVEIS
  const diretos = botoes.slice(0, botoes.length <= limite + 1 ? limite + 1 : limite)
  const noMenu = botoes.slice(diretos.length)

  return (
    <Stack direction="row" spacing={1} sx={{ alignItems: 'center', alignSelf: { md: 'flex-start' }, flexShrink: 0 }}>
      {diretos.map((b) => (
        <Tooltip key={b.id} title={b.descricao ?? ''}>
          <span>
            <Button size="small" variant="outlined" color={corBotao(b.cor)} disabled={executando !== null}
              startIcon={executando === b.id ? <CircularProgress size={14} color="inherit" /> : <BoltIcon fontSize="small" />}
              onClick={() => disparar(b)} sx={{ whiteSpace: 'nowrap', py: 0.5 }}>
              {b.nome}
            </Button>
          </span>
        </Tooltip>
      ))}
      {noMenu.length > 0 && (
        <>
          <Button size="small" variant={diretos.length ? 'text' : 'outlined'} disabled={executando !== null}
            startIcon={diretos.length ? undefined : <BoltIcon fontSize="small" />} endIcon={<ExpandMoreIcon />}
            onClick={(e) => setMenu(e.currentTarget)} sx={{ whiteSpace: 'nowrap', py: 0.5 }}>
            {diretos.length ? `Mais ações (${noMenu.length})` : `Ações (${noMenu.length})`}
          </Button>
          <Menu anchorEl={menu} open={!!menu} onClose={() => setMenu(null)}
            anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }} transformOrigin={{ vertical: 'top', horizontal: 'right' }}
            slotProps={{ paper: { sx: { minWidth: 260, maxWidth: 360 } } }}>
            <Typography variant="overline" color="text.secondary" sx={{ px: 2, display: 'block' }}>Automações</Typography>
            {noMenu.map((b) => (
              <MenuItem key={b.id} onClick={() => disparar(b)}>
                <ListItemIcon><BoltIcon fontSize="small" color={corBotao(b.cor)} /></ListItemIcon>
                <ListItemText primary={b.nome} secondary={b.descricao}
                  slotProps={{ secondary: { sx: { whiteSpace: 'normal', fontSize: 12 } } }} />
              </MenuItem>
            ))}
          </Menu>
        </>
      )}
      <Dialog open={!!confirmar} onClose={() => setConfirmar(null)} maxWidth="xs" fullWidth>
        <DialogTitle>{confirmar?.nome}</DialogTitle>
        <DialogContent><Typography>{confirmar?.mensagemConfirmacao}</Typography></DialogContent>
        <DialogActions>
          <Button onClick={() => setConfirmar(null)}>Cancelar</Button>
          <Button variant="contained" color={corBotao(confirmar?.cor)} onClick={() => executar(confirmar)}>Executar</Button>
        </DialogActions>
      </Dialog>
    </Stack>
  )
}

export function Ficha() {
  const { id } = useParams()
  const navegar = useNavigate()
  const { pode } = useApp()
  const acao = useAcao()
  const [c, setC] = useState<any>(null)
  const [aba, setAba] = useState(0)
  const [form, setForm] = useState<any>(null)
  const [versao, setVersao] = useState(0)
  const [deslig, setDeslig] = useState<any>(undefined)
  const [formDeslig, setFormDeslig] = useState<any>(null)
  const extras = useCamposExtras(c?.empresaId)
  const filiais = useOpcoes('filiais', c?.empresaId)
  const departamentos = useOpcoes('departamentos', c?.empresaId)
  const cargos = useOpcoes('cargos', c?.empresaId)
  const gestores = useOpcoes('colaboradores', c?.empresaId)

  const carregar = useCallback(() => {
    acao(() => api.get(`/api/colaboradores/${id}`)).then((r) => {
      if (r) {
        setC(r)
        setForm({ ...r, endereco: r.endereco ?? {}, camposExtras: r.camposExtras ?? {} })
        setVersao((v) => v + 1)
      }
    })
    api.get(`/api/colaboradores/${id}/desligamento`).then(setDeslig).catch(() => setDeslig(null))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id])
  useEffect(carregar, [carregar])

  if (!c) return <LinearProgress />
  const editar = pode('ADMIN', 'RH')
  const desligado = c.situacao === 'DESLIGADO'
  const base = `/api/colaboradores/${id}`

  const salvarDados = async () => {
    const corpo = {
      nome: form.nome, nomeSocial: form.nomeSocial, cpf: form.cpf, rg: form.rg, pis: form.pis, dataNascimento: form.dataNascimento,
      sexo: form.sexo, estadoCivil: form.estadoCivil, email: form.email, telefone: form.telefone, endereco: form.endereco,
      jornadaSemanal: form.jornadaSemanal, banco: form.banco, agencia: form.agencia, conta: form.conta, chavePix: form.chavePix,
      camposExtras: form.camposExtras,
    }
    if (await acao(() => api.put(base, corpo), 'Dados atualizados.') !== undefined) carregar()
  }

  return (
    <Box>
      <Button startIcon={<ArrowBackIcon />} onClick={() => navegar('/colaboradores')} sx={{ mb: 1 }}>Colaboradores</Button>
      <Paper variant="outlined" sx={{ p: 2, mb: 2 }}>
        <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} sx={{ justifyContent: 'space-between' }}>
          <Stack direction="row" spacing={2.5} sx={{ alignItems: 'center', minWidth: 0 }}>
          <FotoEditavel id={id!} nome={c.nomeSocial || c.nome} versao={c.fotoVersao} podeEditar={editar} aoMudar={carregar} />
          <Box sx={{ minWidth: 0 }}>
            <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
              <Typography variant="h5" sx={{ fontWeight: 600 }}>{c.nomeSocial || c.nome}</Typography>
              <Chip size="small" label={rotulo(SITUACOES, c.situacao)} color={corSituacao(c.situacao)} />
            </Stack>
            <Typography variant="body2" color="text.secondary">
              Matrícula {c.matricula} · {c.cargoNome} · {c.departamentoNome ?? 'sem departamento'} · {c.filialNome} · {c.empresaNome}
            </Typography>
          </Box>
          </Stack>
          <Botoes id={id!} aoExecutar={carregar} />
        </Stack>
        <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr 1fr', md: 'repeat(6, 1fr)' }, gap: 2, mt: 2 }}>
          <Info rotulo="Admissão" valor={fmt.data(c.dataAdmissao)} />
          <Info rotulo="Tempo de empresa" valor={`${Math.floor(c.tempoEmpresaMeses / 12)}a ${c.tempoEmpresaMeses % 12}m`} />
          <Info rotulo="Contrato" valor={rotulo(TIPOS_CONTRATO, c.tipoContrato)} />
          <Info rotulo="Salário" valor={fmt.moeda(c.salario)} />
          <Info rotulo="Jornada" valor={`${c.jornadaSemanal}h/semana`} />
          <Info rotulo="Gestor" valor={c.gestorNome} />
          {c.contratoExperiencia && <Info rotulo="Fim experiência (1º / 2º)" valor={`${fmt.data(c.fimExperiencia1)} / ${fmt.data(c.fimExperiencia2)}`} />}
          <Info rotulo="Idade" valor={c.idade} />
          {c.dataDesligamento && <Info rotulo="Desligamento" valor={fmt.data(c.dataDesligamento)} />}
        </Box>
      </Paper>

      <Tabs value={aba} onChange={(_, v) => setAba(v)} variant="scrollable" sx={{ mb: 2, borderBottom: 1, borderColor: 'divider' }}>
        {['Dados cadastrais', 'Salários', 'Movimentações', 'Férias', 'Afastamentos', 'Dependentes', 'Desligamento'].map((t) => <Tab key={t} label={t} />)}
      </Tabs>

      {aba === 0 && form && (
        <Stack spacing={2}>
          <Alert severity="info">Lotação, cargo e salário mudam pelas abas Movimentações e Salários, para manter o histórico.</Alert>
          <Paper variant="outlined" sx={{ p: 2 }}><Formulario campos={[...camposPessoais, { nome: 'jornadaSemanal', rotulo: 'Jornada semanal (h)', tipo: 'numero' }]} valores={form} onChange={setForm} /></Paper>
          <Paper variant="outlined" sx={{ p: 2 }}><Formulario campos={camposEndereco} valores={form} onChange={setForm} /></Paper>
          <Paper variant="outlined" sx={{ p: 2 }}><Formulario campos={camposBancarios} valores={form} onChange={setForm} /></Paper>
          {extras.length > 0 && <Paper variant="outlined" sx={{ p: 2 }}><Typography variant="subtitle2" sx={{ mb: 1 }}>Campos personalizados</Typography><Formulario campos={extras} valores={form} onChange={setForm} /></Paper>}
          <Typography variant="caption" color="text.secondary">
            Criado em {fmt.dataHora(c.criadoEm)} por {c.criadoPor ?? '—'} · Atualizado em {fmt.dataHora(c.atualizadoEm)} por {c.atualizadoPor ?? '—'}
          </Typography>
          {editar && !desligado && <Box><Button variant="contained" onClick={salvarDados}>Salvar dados</Button></Box>}
        </Stack>
      )}

      {aba === 1 && (
        <SubLista
          titulo="Histórico salarial"
          descricao="Reajustes acima do limite configurado ficam pendentes até aprovação por outro usuário. Reduções só se a empresa permitir (acordo/CCT)."
          url={`${base}/salarios`} recarga={versao} rotuloNovo="Nova alteração salarial" podeNovo={!desligado} aoSalvar={carregar}
          colunas={[
            { campo: 'dataVigencia', rotulo: 'Vigência', formato: fmt.data },
            { campo: 'salarioAnterior', rotulo: 'Anterior', formato: fmt.moeda },
            { campo: 'salarioNovo', rotulo: 'Novo', formato: fmt.moeda },
            { campo: 'percentual', rotulo: '%', formato: (v) => (v == null ? '' : `${Number(v).toFixed(2)}%`) },
            { campo: 'motivo', rotulo: 'Motivo', formato: (v) => rotulo(MOTIVOS_SALARIO, v) },
            { campo: 'status', rotulo: 'Status', formato: (v, l) => <Tooltip title={l.motivoRejeicao ?? ''}><Chip size="small" label={v} color={v === 'APLICADO' ? 'success' : v === 'PENDENTE_APROVACAO' ? 'warning' : v === 'REJEITADO' ? 'error' : 'info'} /></Tooltip> },
            { campo: 'solicitadoPor', rotulo: 'Solicitado por' },
            { campo: 'aprovadoPor', rotulo: 'Aprovado por' },
          ]}
          campos={[
            { nome: 'salarioNovo', rotulo: 'Novo salário', tipo: 'numero', obrigatorio: true },
            { nome: 'dataVigencia', rotulo: 'Vigência', tipo: 'data', obrigatorio: true },
            { nome: 'motivo', rotulo: 'Motivo', tipo: 'select', opcoes: MOTIVOS_SALARIO, obrigatorio: true },
            { nome: 'observacao', rotulo: 'Observação', tipo: 'textarea', largura: 6 },
          ]}
          novo={() => ({ dataVigencia: hoje(), motivo: 'REAJUSTE', salarioNovo: c.salario })}
        />
      )}

      {aba === 2 && (
        <SubLista
          titulo="Movimentações"
          descricao="Transferência de filial/departamento, promoção (mudança de cargo, com salário opcional) e troca de gestor."
          url={`${base}/movimentacoes`} recarga={versao} rotuloNovo="Nova movimentação" podeNovo={!desligado} aoSalvar={carregar}
          colunas={[
            { campo: 'dataEfetiva', rotulo: 'Data', formato: fmt.data },
            { campo: 'tipo', rotulo: 'Tipo' },
            { campo: 'filialNovo', rotulo: 'Filial', formato: (_, l) => (l.filialNova ? `${l.filialAnterior} → ${l.filialNova}` : '') },
            { campo: 'departamentoNovo', rotulo: 'Departamento', formato: (v, l) => (v ? `${l.departamentoAnterior ?? '—'} → ${v}` : '') },
            { campo: 'cargoNovo', rotulo: 'Cargo', formato: (v, l) => (v ? `${l.cargoAnterior} → ${v}` : '') },
            { campo: 'gestorNovo', rotulo: 'Gestor', formato: (v, l) => (v || l.gestorAnterior ? `${l.gestorAnterior ?? '—'} → ${v ?? '—'}` : '') },
            { campo: 'registradoPor', rotulo: 'Por' },
          ]}
          campos={[
            { nome: 'dataEfetiva', rotulo: 'Data efetiva', tipo: 'data', obrigatorio: true },
            { nome: 'filialId', rotulo: 'Nova filial', tipo: 'select', opcoes: filiais, vazio: 'Manter' },
            { nome: 'departamentoId', rotulo: 'Novo departamento', tipo: 'select', opcoes: departamentos, vazio: 'Manter' },
            { nome: 'cargoId', rotulo: 'Novo cargo', tipo: 'select', opcoes: cargos, vazio: 'Manter' },
            { nome: 'novoSalario', rotulo: 'Novo salário (promoção)', tipo: 'numero' },
            { nome: 'gestorId', rotulo: 'Novo gestor', tipo: 'select', opcoes: gestores.filter((g) => g.valor !== id), vazio: 'Manter' },
            { nome: 'removerGestor', rotulo: 'Remover gestor', tipo: 'bool' },
            { nome: 'observacao', rotulo: 'Observação', tipo: 'textarea', largura: 4 },
          ]}
          novo={() => ({ dataEfetiva: hoje() })}
        />
      )}

      {aba === 3 && (
        <>
          <SubLista
            titulo="Períodos aquisitivos"
            descricao="Direito conforme faltas injustificadas (CLT art. 130). Afastamento previdenciário > 180 dias no período faz perder o direito (art. 133)."
            url={`${base}/periodos-aquisitivos`} recarga={versao}
            colunas={[
              { campo: 'inicio', rotulo: 'Início', formato: fmt.data },
              { campo: 'fim', rotulo: 'Fim', formato: fmt.data },
              { campo: 'limiteConcessao', rotulo: 'Limite p/ gozo', formato: fmt.data },
              { campo: 'faltasInjustificadas', rotulo: 'Faltas' },
              { campo: 'diasDireito', rotulo: 'Direito' },
              { campo: 'diasProgramados', rotulo: 'Programados' },
              { campo: 'diasAbono', rotulo: 'Abono' },
              { campo: 'saldo', rotulo: 'Saldo' },
              { campo: 'status', rotulo: 'Status', formato: (v) => <Chip size="small" label={v} /> },
            ]}
            acoes={(l, recarregar) => (
              <Button size="small" onClick={async () => {
                const f = prompt('Faltas injustificadas no período:', String(l.faltasInjustificadas))
                if (f == null) return
                if (await acao(() => api.put(`/api/periodos-aquisitivos/${l.id}/faltas`, { faltasInjustificadas: Number(f) }), 'Faltas atualizadas.') !== undefined) recarregar()
              }}>Faltas</Button>
            )}
          />
          <SubLista
            titulo="Férias programadas"
            descricao="Mín. 5 dias por período, um deles com 14+; até 3 períodos; abono até 1/3; não pode iniciar nos 2 dias antes de feriado ou DSR."
            url={`${base}/ferias`} recarga={versao} rotuloNovo="Programar férias" podeNovo={!desligado} aoSalvar={carregar}
            colunas={[
              { campo: 'dataInicio', rotulo: 'Início', formato: fmt.data },
              { campo: 'dataFim', rotulo: 'Fim', formato: fmt.data },
              { campo: 'dias', rotulo: 'Dias' },
              { campo: 'diasAbono', rotulo: 'Abono' },
              { campo: 'adiantarDecimoTerceiro', rotulo: 'Adiant. 13º', formato: simNao },
              { campo: 'emDobro', rotulo: 'Em dobro', formato: (v) => (v ? <Chip size="small" color="error" label="Sim" /> : 'Não') },
              { campo: 'status', rotulo: 'Status', formato: (v) => <Chip size="small" label={v} /> },
            ]}
            campos={[
              { nome: 'dataInicio', rotulo: 'Início', tipo: 'data', obrigatorio: true },
              { nome: 'dias', rotulo: 'Dias de gozo', tipo: 'numero', obrigatorio: true },
              { nome: 'diasAbono', rotulo: 'Dias de abono (venda)', tipo: 'numero' },
              { nome: 'adiantarDecimoTerceiro', rotulo: 'Adiantar 1ª parcela do 13º', tipo: 'bool', largura: 3 },
              { nome: 'observacao', rotulo: 'Observação', tipo: 'textarea', largura: 6 },
            ]}
            novo={() => ({ dias: 30, diasAbono: 0 })}
            acoes={(l, recarregar) => l.status === 'PROGRAMADA' && (
              <Button size="small" color="error" onClick={async () => {
                if (!confirm('Cancelar estas férias?')) return
                if (await acao(() => api.post(`/api/ferias/${l.id}/cancelar`), 'Férias canceladas.') !== undefined) { recarregar(); carregar() }
              }}>Cancelar</Button>
            )}
          />
        </>
      )}

      {aba === 4 && (
        <SubLista
          titulo="Afastamentos"
          descricao="Doença/acidente acima de 15 dias é marcado para encaminhamento ao INSS. Licenças-maternidade/paternidade usam a duração legal (Empresa Cidadã amplia)."
          url={`${base}/afastamentos`} recarga={versao} rotuloNovo="Registrar afastamento" podeNovo={!desligado} aoSalvar={carregar}
          colunas={[
            { campo: 'tipo', rotulo: 'Tipo', formato: (v) => rotulo(TIPOS_AFASTAMENTO, v) },
            { campo: 'dataInicio', rotulo: 'Início', formato: fmt.data },
            { campo: 'dataFim', rotulo: 'Fim', formato: (v) => fmt.data(v) || 'em aberto' },
            { campo: 'dias', rotulo: 'Dias' },
            { campo: 'cid', rotulo: 'CID' },
            { campo: 'encaminhadoInss', rotulo: 'INSS', formato: simNao },
          ]}
          campos={[
            { nome: 'tipo', rotulo: 'Tipo', tipo: 'select', opcoes: TIPOS_AFASTAMENTO, obrigatorio: true },
            { nome: 'dataInicio', rotulo: 'Início', tipo: 'data', obrigatorio: true },
            { nome: 'dataFim', rotulo: 'Fim (vazio = em aberto)', tipo: 'data' },
            { nome: 'cid', rotulo: 'CID' },
            { nome: 'observacao', rotulo: 'Observação', tipo: 'textarea', largura: 4 },
          ]}
          novo={() => ({ tipo: 'DOENCA', dataInicio: hoje() })}
          acoes={(l, recarregar) => (
            <>
              {!l.dataFim && <Button size="small" onClick={async () => {
                const d = prompt('Data de retorno/fim (AAAA-MM-DD):', hoje())
                if (!d) return
                if (await acao(() => api.post(`/api/afastamentos/${l.id}/encerrar`, { dataFim: d }), 'Afastamento encerrado.') !== undefined) { recarregar(); carregar() }
              }}>Encerrar</Button>}
              <Button size="small" color="error" onClick={async () => {
                if (!confirm('Excluir este afastamento (lançamento indevido)?')) return
                if (await acao(() => api.del(`/api/afastamentos/${l.id}`), 'Excluído.') !== undefined) { recarregar(); carregar() }
              }}>Excluir</Button>
            </>
          )}
        />
      )}

      {aba === 5 && (
        <CrudPage
          titulo="Dependentes"
          descricao="IRRF: filhos até 21 anos (24 se universitário) e cônjuge. Salário-família: filhos até 14 anos."
          url={`${base}/dependentes`}
          excluir
          colunas={[
            { campo: 'nome', rotulo: 'Nome' },
            { campo: 'parentesco', rotulo: 'Parentesco', formato: (v) => rotulo(PARENTESCOS, v) },
            { campo: 'dataNascimento', rotulo: 'Nascimento', formato: fmt.data },
            { campo: 'idade', rotulo: 'Idade' },
            { campo: 'dependenteIrrf', rotulo: 'IRRF', formato: simNao },
            { campo: 'dependenteSalarioFamilia', rotulo: 'Sal.-família', formato: simNao },
            { campo: 'ativo', rotulo: 'Ativo', formato: simNao },
          ]}
          campos={[
            { nome: 'nome', rotulo: 'Nome', obrigatorio: true, largura: 3 },
            { nome: 'cpf', rotulo: 'CPF' },
            { nome: 'dataNascimento', rotulo: 'Nascimento', tipo: 'data', obrigatorio: true, largura: 1 },
            { nome: 'parentesco', rotulo: 'Parentesco', tipo: 'select', opcoes: PARENTESCOS, obrigatorio: true },
            { nome: 'dependenteIrrf', rotulo: 'Dependente de IRRF', tipo: 'bool' },
            { nome: 'dependenteSalarioFamilia', rotulo: 'Salário-família', tipo: 'bool' },
            { nome: 'universitario', rotulo: 'Universitário', tipo: 'bool' },
            { nome: 'ativo', rotulo: 'Ativo', tipo: 'bool' },
          ]}
          novo={() => ({ parentesco: 'FILHO', ativo: true })}
          largura="md"
        />
      )}

      {aba === 6 && (
        <Box sx={{ maxWidth: 800 }}>
          {deslig ? (
            <Paper variant="outlined" sx={{ p: 2 }}>
              <Typography variant="subtitle1" sx={{ fontWeight: 600, mb: 1 }}>Desligamento registrado</Typography>
              <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 2 }}>
                <Info rotulo="Data" valor={fmt.data(deslig.dataDesligamento)} />
                <Info rotulo="Motivo" valor={rotulo(MOTIVOS_DESLIGAMENTO, deslig.motivo)} />
                <Info rotulo="Aviso prévio" valor={`${rotulo(AVISOS, deslig.avisoPrevio)} (${deslig.diasAviso} dias)`} />
                <Info rotulo="Data projetada (aviso)" valor={fmt.data(deslig.dataProjetada)} />
                <Info rotulo="Prazo de pagamento" valor={fmt.data(deslig.prazoPagamento)} />
                <Info rotulo="Observação" valor={deslig.observacao} />
              </Box>
              {editar && <Button color="error" sx={{ mt: 2 }} onClick={async () => {
                if (!confirm('Cancelar o desligamento e reativar o colaborador?')) return
                if (await acao(() => api.del(`${base}/desligamento`), 'Desligamento cancelado.') !== undefined) carregar()
              }}>Cancelar desligamento</Button>}
            </Paper>
          ) : (
            <Paper variant="outlined" sx={{ p: 2 }}>
              <Typography variant="subtitle1" sx={{ fontWeight: 600 }}>Desligar colaborador</Typography>
              <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
                O sistema calcula o aviso prévio proporcional (30 + 3 dias/ano, até 90), o prazo de pagamento (10 dias) e bloqueia
                dispensa sem justa causa em estabilidade (afastamento ativo, pós-acidente 12 meses, gestante até 5 meses após o parto).
              </Typography>
              {editar && !formDeslig && <Button variant="contained" color="error" onClick={() => setFormDeslig({ dataDesligamento: hoje(), motivo: 'SEM_JUSTA_CAUSA', avisoPrevio: 'INDENIZADO' })}>Iniciar desligamento</Button>}
              {formDeslig && (
                <>
                  <Formulario valores={formDeslig} onChange={setFormDeslig} campos={[
                    { nome: 'dataDesligamento', rotulo: 'Data do desligamento', tipo: 'data', obrigatorio: true },
                    { nome: 'motivo', rotulo: 'Motivo', tipo: 'select', opcoes: MOTIVOS_DESLIGAMENTO, obrigatorio: true },
                    { nome: 'avisoPrevio', rotulo: 'Aviso prévio', tipo: 'select', opcoes: AVISOS, obrigatorio: true },
                    { nome: 'observacao', rotulo: 'Observação', tipo: 'textarea', largura: 6 },
                  ]} />
                  <Stack direction="row" spacing={1} sx={{ mt: 2 }}>
                    <Button onClick={() => setFormDeslig(null)}>Cancelar</Button>
                    <Button variant="contained" color="error" onClick={async () => {
                      if (await acao(() => api.post(`${base}/desligamento`, formDeslig), 'Desligamento registrado.') !== undefined) { setFormDeslig(null); carregar() }
                    }}>Confirmar desligamento</Button>
                  </Stack>
                </>
              )}
            </Paper>
          )}
        </Box>
      )}
    </Box>
  )
}
