import { useCallback, useEffect, useState } from 'react'
import {
  Alert, Box, Button, Chip, Dialog, DialogActions, DialogContent, DialogTitle, Divider, IconButton, MenuItem, Paper, Stack,
  Tab, Tabs, TextField, Tooltip, Typography,
} from '@mui/material'
import AddIcon from '@mui/icons-material/Add'
import EditIcon from '@mui/icons-material/Edit'
import DeleteIcon from '@mui/icons-material/Delete'
import PlayArrowIcon from '@mui/icons-material/PlayArrow'
import { api, fmt, qs } from '../api'
import { useAcao, useApp } from '../contexto'
import { Cabecalho, Tabela, type Coluna } from '../components/CrudPage'
import { Formulario, type Campo } from '../components/Formulario'
import { AcoesEditor } from '../components/AcoesEditor'
import { useOpcoes } from '../components/opcoes'
import { ENTIDADES, MOMENTOS, PAPEIS, rotulo } from '../rotulos'

type Tipo = 'gatilhos' | 'botoes' | 'agendamentos'
const ativoChip = (v: boolean) => <Chip size="small" label={v ? 'Ativo' : 'Inativo'} color={v ? 'success' : 'default'} />

function Lista({ tipo, meta }: { tipo: Tipo; meta: any }) {
  const { pode } = useApp()
  const acao = useAcao()
  const empresas = useOpcoes('empresas')
  const [linhas, setLinhas] = useState<any[] | null>(null)
  const [form, setForm] = useState<any>(null)
  const url = `/api/automacao/${tipo}`
  const carregar = useCallback(() => {
    acao(() => api.get(url)).then((r) => r && setLinhas(r))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [url])
  useEffect(carregar, [carregar])

  const entidade = form?.entidade ?? 'COLABORADOR'
  const eventos = (meta?.eventos?.[entidade] ?? []).map((e: any) => ({ valor: e.valor, rotulo: `${e.valor} — ${e.descricao}` }))
  const empresaCampo: Campo[] = pode('ADMIN') ? [{ nome: 'empresaId', rotulo: 'Empresa', tipo: 'select', opcoes: empresas, vazio: 'Todas (global)' }] : []

  const campos: Record<Tipo, Campo[]> = {
    gatilhos: [
      { nome: 'nome', rotulo: 'Nome', obrigatorio: true, largura: 3 },
      ...empresaCampo,
      { nome: 'ativo', rotulo: 'Ativo', tipo: 'bool', largura: 1 },
      { nome: 'entidade', rotulo: 'Entidade', tipo: 'select', opcoes: ENTIDADES, obrigatorio: true },
      { nome: 'evento', rotulo: 'Evento', tipo: 'select', opcoes: eventos, obrigatorio: true },
      { nome: 'momento', rotulo: 'Momento', tipo: 'select', opcoes: MOMENTOS, obrigatorio: true },
      { nome: 'condicao', rotulo: 'Condição (expressão; vazio = sempre)', largura: 4, ajuda: "Ex.: tipoContrato == 'CLT_INDETERMINADO' and salario > 5000" },
      { nome: 'camposMonitorados', rotulo: 'Só se mudar os campos', largura: 1, ajuda: 'ex.: salario,cargoId' },
      { nome: 'ordem', rotulo: 'Ordem', tipo: 'numero', largura: 1 },
      { nome: 'descricao', rotulo: 'Descrição', tipo: 'textarea', largura: 6 },
    ],
    botoes: [
      { nome: 'nome', rotulo: 'Texto do botão', obrigatorio: true, largura: 2 },
      { nome: 'entidade', rotulo: 'Entidade', tipo: 'select', opcoes: ENTIDADES.filter((e) => e.valor === 'COLABORADOR'), obrigatorio: true, largura: 1 },
      ...empresaCampo,
      { nome: 'ativo', rotulo: 'Ativo', tipo: 'bool', largura: 1 },
      { nome: 'cor', rotulo: 'Cor', tipo: 'select', opcoes: ['primary', 'secondary', 'success', 'warning', 'error', 'info'].map((c) => ({ valor: c, rotulo: c })), largura: 1 },
      { nome: 'papeis', rotulo: 'Papéis que podem usar', largura: 2, ajuda: `vazio = todos; ex.: ${PAPEIS.map((p) => p.valor).slice(1, 3).join(',')}` },
      { nome: 'condicaoVisibilidade', rotulo: 'Mostrar somente quando (expressão)', largura: 3, ajuda: "Ex.: situacao == 'ATIVO'" },
      { nome: 'mensagemConfirmacao', rotulo: 'Pergunta de confirmação', largura: 3 },
      { nome: 'ordem', rotulo: 'Ordem', tipo: 'numero', largura: 1 },
      { nome: 'descricao', rotulo: 'Descrição (dica)', largura: 5 },
    ],
    agendamentos: [
      { nome: 'nome', rotulo: 'Nome', obrigatorio: true, largura: 3 },
      ...empresaCampo,
      { nome: 'ativo', rotulo: 'Ativo', tipo: 'bool', largura: 1 },
      { nome: 'cron', rotulo: 'Agenda (cron 6 campos)', obrigatorio: true, largura: 2, ajuda: 'seg min hora dia mês dia-semana. Ex.: 0 0 8 * * MON-FRI' },
      { nome: 'entidade', rotulo: 'Para cada registro de', tipo: 'select', opcoes: ENTIDADES, largura: 2, visivel: (v) => !v.sistema },
      { nome: 'filtro', rotulo: 'Filtro (expressão)', largura: 2, visivel: (v) => !v.sistema, ajuda: "Ex.: situacao == 'ATIVO' and dataNascimento.dayOfYear == hoje.dayOfYear" },
      { nome: 'descricao', rotulo: 'Descrição', tipo: 'textarea', largura: 6 },
    ],
  }

  const colunas: Record<Tipo, Coluna[]> = {
    gatilhos: [
      { campo: 'nome', rotulo: 'Nome' },
      { campo: 'entidade', rotulo: 'Entidade', formato: (v) => rotulo(ENTIDADES, v) },
      { campo: 'evento', rotulo: 'Evento' },
      { campo: 'momento', rotulo: 'Momento' },
      { campo: 'condicao', rotulo: 'Condição', formato: (v) => <code>{v}</code> },
      { campo: 'acoes', rotulo: 'Ações', formato: (v) => (v ?? []).map((a: any) => a.tipo).join(', ') },
      { campo: 'ativo', rotulo: 'Status', formato: ativoChip },
    ],
    botoes: [
      { campo: 'nome', rotulo: 'Botão' },
      { campo: 'entidade', rotulo: 'Entidade', formato: (v) => rotulo(ENTIDADES, v) },
      { campo: 'papeis', rotulo: 'Papéis', formato: (v) => v || 'todos' },
      { campo: 'condicaoVisibilidade', rotulo: 'Visível quando', formato: (v) => <code>{v}</code> },
      { campo: 'acoes', rotulo: 'Ações', formato: (v) => (v ?? []).map((a: any) => a.tipo).join(', ') },
      { campo: 'ativo', rotulo: 'Status', formato: ativoChip },
    ],
    agendamentos: [
      { campo: 'nome', rotulo: 'Nome', formato: (v, l) => <>{v} {l.sistema && <Chip size="small" label="sistema" />}</> },
      { campo: 'cron', rotulo: 'Cron', formato: (v) => <code>{v}</code> },
      { campo: 'ultimaExecucao', rotulo: 'Última', formato: fmt.dataHora },
      { campo: 'ultimoStatus', rotulo: 'Resultado', formato: (v, l) => v && <Tooltip title={l.ultimaMensagem ?? ''}><Chip size="small" label={v} color={v === 'SUCESSO' ? 'success' : v === 'ERRO' ? 'error' : 'default'} /></Tooltip> },
      { campo: 'proximaExecucao', rotulo: 'Próxima', formato: fmt.dataHora },
      { campo: 'ativo', rotulo: 'Status', formato: ativoChip },
    ],
  }

  const novo = (): any => ({
    gatilhos: { entidade: 'COLABORADOR', evento: 'ADMITIR', momento: 'DEPOIS', ativo: true, ordem: 0, acoes: [{ tipo: 'NOTIFICAR', destino: 'PAPEL', papel: 'RH', titulo: 'Nova admissão: {{nome}}' }] },
    botoes: { entidade: 'COLABORADOR', ativo: true, cor: 'primary', ordem: 0, acoes: [{ tipo: 'CRIAR_TAREFA', titulo: '{{nome}}: ', papel: 'RH', prazoDias: 5 }] },
    agendamentos: { cron: '0 0 8 * * MON-FRI', entidade: 'COLABORADOR', filtro: "situacao == 'ATIVO'", ativo: true, acoes: [{ tipo: 'NOTIFICAR', destino: 'PAPEL', papel: 'RH', titulo: '{{nome}}' }] },
  })[tipo]

  const salvar = async () => {
    const corpo = { ...form }
    const ok = await acao(() => (form.id ? api.put(`${url}/${form.id}`, corpo) : api.post(url, corpo)), 'Automação salva.')
    if (ok !== undefined) { setForm(null); carregar() }
  }

  return (
    <Box>
      <Stack direction="row" sx={{ justifyContent: 'flex-end', mb: 1 }}>
        <Button variant="contained" startIcon={<AddIcon />} onClick={() => setForm(novo())}>Novo</Button>
      </Stack>
      <Tabela colunas={colunas[tipo]} linhas={linhas} acoes={(l) => (
        <>
          {tipo === 'agendamentos' && (
            <Tooltip title="Executar agora">
              <IconButton size="small" onClick={async () => {
                if (await acao(() => api.post(`${url}/${l.id}/executar`), 'Executado. Veja o resultado e o log de execuções.') !== undefined) carregar()
              }}><PlayArrowIcon fontSize="small" /></IconButton>
            </Tooltip>
          )}
          <Tooltip title="Editar"><IconButton size="small" onClick={() => setForm(structuredClone(l))}><EditIcon fontSize="small" /></IconButton></Tooltip>
          {!l.sistema && (
            <Tooltip title="Excluir"><IconButton size="small" onClick={async () => {
              if (!confirm(`Excluir "${l.nome}"?`)) return
              if (await acao(() => api.del(`${url}/${l.id}`), 'Excluído.') !== undefined) carregar()
            }}><DeleteIcon fontSize="small" /></IconButton></Tooltip>
          )}
        </>
      )} />
      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth maxWidth="lg">
        <DialogTitle>{form?.id ? 'Editar' : 'Nova'} automação</DialogTitle>
        <DialogContent>
          {form && (
            <Stack spacing={2}>
              {form.sistema && <Alert severity="info">Rotina do sistema ({form.operacaoSistema}). Você pode alterar o horário e ativar/desativar.</Alert>}
              <Formulario campos={campos[tipo]} valores={form} onChange={setForm} />
              {!form.sistema && (
                <>
                  <Divider />
                  <AcoesEditor acoes={form.acoes ?? []} onChange={(acoes) => setForm({ ...form, acoes })}
                    camposEditaveis={meta?.camposEditaveis?.[entidade]} permitirBloqueio={tipo === 'gatilhos' && form.momento === 'ANTES'} />
                  <Campos meta={meta} entidade={entidade} />
                </>
              )}
            </Stack>
          )}
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setForm(null)}>Cancelar</Button>
          <Button variant="contained" onClick={salvar}>Salvar</Button>
        </DialogActions>
      </Dialog>
    </Box>
  )
}

/** Referência dos campos disponíveis para expressões e {{modelos}}. */
function Campos({ meta, entidade }: { meta: any; entidade: string }) {
  const campos = meta?.campos?.[entidade] ?? {}
  return (
    <Paper variant="outlined" sx={{ p: 1.5, bgcolor: 'action.hover' }}>
      <Typography variant="caption" sx={{ fontWeight: 600 }}>Campos de {rotulo(ENTIDADES, entidade)} (use em condições e como {'{{campo}}'} nos textos):</Typography>
      <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 0.5, mt: 0.5 }}>
        {Object.entries(campos).map(([k, d]) => <Tooltip key={k} title={String(d)}><Chip size="small" variant="outlined" label={k} /></Tooltip>)}
        {['anterior.<campo>', 'evento', 'hoje', 'dados.<campo>'].map((k) => <Chip key={k} size="small" color="primary" variant="outlined" label={k} />)}
      </Box>
    </Paper>
  )
}

function Execucoes() {
  const acao = useAcao()
  const [filtro, setFiltro] = useState({ origem: '', status: '' })
  const [dados, setDados] = useState<any>({ content: [] })
  useEffect(() => {
    acao(() => api.get('/api/automacao/execucoes' + qs({ ...filtro, sort: 'iniciadoEm,desc' }))).then((r) => r && setDados(r))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filtro])
  return (
    <Box>
      <Stack direction="row" spacing={1} sx={{ mb: 1 }}>
        <TextField select size="small" label="Origem" value={filtro.origem} onChange={(e) => setFiltro({ ...filtro, origem: e.target.value })} sx={{ minWidth: 160 }}>
          {['', 'GATILHO', 'BOTAO', 'AGENDAMENTO'].map((o) => <MenuItem key={o} value={o}>{o || 'Todas'}</MenuItem>)}
        </TextField>
        <TextField select size="small" label="Status" value={filtro.status} onChange={(e) => setFiltro({ ...filtro, status: e.target.value })} sx={{ minWidth: 160 }}>
          {['', 'SUCESSO', 'ERRO', 'BLOQUEADO', 'IGNORADO'].map((o) => <MenuItem key={o} value={o}>{o || 'Todos'}</MenuItem>)}
        </TextField>
      </Stack>
      <Tabela linhas={dados.content} vazio="Nenhuma execução registrada." colunas={[
        { campo: 'iniciadoEm', rotulo: 'Quando', formato: fmt.dataHora },
        { campo: 'origem', rotulo: 'Origem' },
        { campo: 'origemNome', rotulo: 'Automação' },
        { campo: 'entidade', rotulo: 'Registro', formato: (v, l) => (v ? `${rotulo(ENTIDADES, v)} #${l.registroId ?? ''}` : '') },
        { campo: 'status', rotulo: 'Status', formato: (v) => <Chip size="small" label={v} color={v === 'SUCESSO' ? 'success' : v === 'ERRO' ? 'error' : v === 'BLOQUEADO' ? 'warning' : 'default'} /> },
        { campo: 'mensagem', rotulo: 'Detalhe' },
        { campo: 'usuario', rotulo: 'Usuário' },
        { campo: 'duracaoMs', rotulo: 'ms' },
      ]} />
    </Box>
  )
}

function Testador({ meta }: { meta: any }) {
  const acao = useAcao()
  const [v, setV] = useState<any>({ entidade: 'COLABORADOR', registroId: '', expressao: "situacao == 'ATIVO' and salario > 3000" })
  const [r, setR] = useState<any>(null)
  return (
    <Stack spacing={2}>
      <Alert severity="info">
        Expressões usam a sintaxe SpEL em modo restrito (somente leitura). Exemplos: <code>salario {'>'} 5000</code>,{' '}
        <code>tipoContrato == 'APRENDIZ'</code>, <code>anterior.salario {'<'} salario</code>, <code>email == null</code>,{' '}
        <code>dataAdmissao.plusDays(90).isBefore(hoje)</code>, <code>extras.tamanhoUniforme == 'G'</code>. Nos textos das ações use{' '}
        <code>{'{{nome}}'}</code>, <code>{'{{matricula}}'}</code>, <code>{'{{anterior.salario}}'}</code>.
      </Alert>
      <Paper variant="outlined" sx={{ p: 2 }}>
        <Formulario valores={v} onChange={setV} campos={[
          { nome: 'entidade', rotulo: 'Entidade', tipo: 'select', opcoes: ENTIDADES, largura: 1 },
          { nome: 'registroId', rotulo: 'ID do registro', tipo: 'numero', largura: 1, ajuda: 'ex.: id do colaborador na URL da ficha' },
          { nome: 'expressao', rotulo: 'Expressão', largura: 4 },
        ]} />
        <Button sx={{ mt: 1 }} variant="contained" onClick={async () => setR(await acao(() => api.post('/api/automacao/testar', v)))}>Testar</Button>
      </Paper>
      {r && (
        <Paper variant="outlined" sx={{ p: 2 }}>
          {r.ok ? <Alert severity="success">Resultado: <b>{JSON.stringify(r.resultado)}</b></Alert> : <Alert severity="error">{r.erro}</Alert>}
          <Typography variant="caption" sx={{ display: 'block', mt: 1 }}>Contexto disponível:</Typography>
          <Box component="pre" sx={{ fontSize: 12, maxHeight: 300, overflow: 'auto', bgcolor: 'action.hover', p: 1, borderRadius: 1 }}>{JSON.stringify(r.contexto, null, 2)}</Box>
        </Paper>
      )}
      {meta && (
        <Paper variant="outlined" sx={{ p: 2 }}>
          <Typography variant="subtitle2">Rotinas do sistema</Typography>
          {meta.operacoes.map((o: any) => <Typography key={o.valor} variant="body2"><code>{o.valor}</code> — {o.descricao}</Typography>)}
          <Typography variant="subtitle2" sx={{ mt: 2 }}>Exemplos de cron</Typography>
          {meta.exemplosCron.map((c: string) => <Typography key={c} variant="body2"><code>{c}</code></Typography>)}
        </Paper>
      )}
    </Stack>
  )
}

export function Automacoes() {
  const [aba, setAba] = useState(0)
  const [meta, setMeta] = useState<any>(null)
  useEffect(() => {
    api.get('/api/automacao/metadados').then(setMeta).catch(() => {})
  }, [])
  return (
    <Box>
      <Cabecalho titulo="Automações" descricao="Personalize as regras sem programar: gatilhos reagem a eventos, botões aparecem na ficha e ações agendadas rodam por horário." />
      <Tabs value={aba} onChange={(_, v) => setAba(v)} sx={{ mb: 2, borderBottom: 1, borderColor: 'divider' }} variant="scrollable">
        <Tab label="Gatilhos (triggers)" />
        <Tab label="Botões personalizados" />
        <Tab label="Ações agendadas" />
        <Tab label="Log de execuções" />
        <Tab label="Testar expressões / ajuda" />
      </Tabs>
      {aba === 0 && <Lista key="g" tipo="gatilhos" meta={meta} />}
      {aba === 1 && <Lista key="b" tipo="botoes" meta={meta} />}
      {aba === 2 && <Lista key="a" tipo="agendamentos" meta={meta} />}
      {aba === 3 && <Execucoes />}
      {aba === 4 && <Testador meta={meta} />}
    </Box>
  )
}
