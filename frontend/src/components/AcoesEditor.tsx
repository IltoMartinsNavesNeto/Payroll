import { Box, Button, IconButton, MenuItem, Paper, Stack, TextField, Typography } from '@mui/material'
import DeleteIcon from '@mui/icons-material/Delete'
import AddIcon from '@mui/icons-material/Add'
import ArrowUpwardIcon from '@mui/icons-material/ArrowUpward'

export type Acao = Record<string, any> & { tipo: string }

const TIPOS: { valor: string; rotulo: string; ajuda: string }[] = [
  { valor: 'BLOQUEAR', rotulo: 'Bloquear operação', ajuda: 'Só em gatilho ANTES. Impede a gravação e mostra a mensagem ao usuário.' },
  { valor: 'ATUALIZAR_CAMPO', rotulo: 'Atualizar campo', ajuda: 'Altera um campo permitido. Valor começando com = é expressão (ex.: =nome.toUpperCase()).' },
  { valor: 'NOTIFICAR', rotulo: 'Notificar no sistema', ajuda: 'Aparece no sino do usuário/papel/gestor.' },
  { valor: 'ENVIAR_EMAIL', rotulo: 'Enviar e-mail', ajuda: 'Coloca na fila; o envio ocorre a cada 5 min se o SMTP estiver configurado.' },
  { valor: 'WEBHOOK', rotulo: 'Chamar webhook', ajuda: 'Envia os dados do registro em JSON para a URL (integrações).' },
  { valor: 'CRIAR_TAREFA', rotulo: 'Criar tarefa', ajuda: 'Cria uma tarefa com prazo para um papel, usuário ou para o gestor.' },
]

type Param = { nome: string; rotulo: string; opcoes?: string[]; multilinha?: boolean; ajuda?: string; largura?: number }

const PARAMS: Record<string, Param[]> = {
  BLOQUEAR: [{ nome: 'mensagem', rotulo: 'Mensagem', largura: 6 }],
  ATUALIZAR_CAMPO: [{ nome: 'campo', rotulo: 'Campo', largura: 2 }, { nome: 'valor', rotulo: 'Valor (ou =expressão)', largura: 4 }],
  NOTIFICAR: [
    { nome: 'destino', rotulo: 'Destino', opcoes: ['PAPEL', 'USUARIO', 'GESTOR', 'COLABORADOR'] },
    { nome: 'papel', rotulo: 'Papel (se destino PAPEL)', opcoes: ['RH', 'ADMIN', 'GESTOR', 'COLABORADOR'] },
    { nome: 'usuarioId', rotulo: 'ID do usuário (se USUARIO)' },
    { nome: 'titulo', rotulo: 'Título', largura: 6 },
    { nome: 'mensagem', rotulo: 'Mensagem', multilinha: true, largura: 6 },
  ],
  ENVIAR_EMAIL: [
    { nome: 'para', rotulo: 'Para', ajuda: 'e-mail fixo ou {{email}}', largura: 3 },
    { nome: 'assunto', rotulo: 'Assunto', largura: 3 },
    { nome: 'corpo', rotulo: 'Corpo', multilinha: true, largura: 6 },
  ],
  WEBHOOK: [
    { nome: 'url', rotulo: 'URL', largura: 4 },
    { nome: 'metodo', rotulo: 'Método', opcoes: ['POST', 'PUT', 'PATCH', 'GET'], largura: 2 },
    { nome: 'corpo', rotulo: 'Corpo (vazio = dados do registro)', multilinha: true, largura: 6 },
  ],
  CRIAR_TAREFA: [
    { nome: 'titulo', rotulo: 'Título', largura: 4 },
    { nome: 'prazoDias', rotulo: 'Prazo (dias)', largura: 2 },
    { nome: 'destino', rotulo: 'Destino', opcoes: ['', 'GESTOR'], ajuda: 'GESTOR = gestor do colaborador' },
    { nome: 'papel', rotulo: 'Papel', opcoes: ['', 'RH', 'ADMIN', 'GESTOR'] },
    { nome: 'usuarioId', rotulo: 'ID do usuário' },
    { nome: 'descricao', rotulo: 'Descrição', multilinha: true, largura: 6 },
  ],
}

/** Editor visual da lista de ações de um gatilho, botão ou agendamento. */
export function AcoesEditor({ acoes, onChange, camposEditaveis, permitirBloqueio }: {
  acoes: Acao[]
  onChange: (a: Acao[]) => void
  camposEditaveis?: string[]
  permitirBloqueio?: boolean
}) {
  const mudar = (i: number, chave: string, valor: any) => onChange(acoes.map((a, j) => (j === i ? { ...a, [chave]: valor === '' ? undefined : valor } : a)))
  return (
    <Stack spacing={1.5}>
      <Typography variant="subtitle2">Ações (executadas em ordem)</Typography>
      {acoes.map((a, i) => {
        const tipo = TIPOS.find((t) => t.valor === a.tipo)
        return (
          <Paper key={i} variant="outlined" sx={{ p: 1.5 }}>
            <Stack direction="row" spacing={1} sx={{ alignItems: 'center', mb: 1 }}>
              <Typography variant="body2" sx={{ fontWeight: 600 }}>{i + 1}.</Typography>
              <TextField select size="small" label="Tipo" value={a.tipo} sx={{ minWidth: 220 }}
                onChange={(e) => onChange(acoes.map((x, j) => (j === i ? { tipo: e.target.value } : x)))}>
                {TIPOS.filter((t) => permitirBloqueio || t.valor !== 'BLOQUEAR').map((t) => <MenuItem key={t.valor} value={t.valor}>{t.rotulo}</MenuItem>)}
              </TextField>
              <Typography variant="caption" color="text.secondary" sx={{ flex: 1 }}>{tipo?.ajuda}</Typography>
              <IconButton size="small" disabled={i === 0} onClick={() => { const n = [...acoes]; [n[i - 1], n[i]] = [n[i], n[i - 1]]; onChange(n) }}><ArrowUpwardIcon fontSize="small" /></IconButton>
              <IconButton size="small" onClick={() => onChange(acoes.filter((_, j) => j !== i))}><DeleteIcon fontSize="small" /></IconButton>
            </Stack>
            <Box sx={{ display: 'grid', gridTemplateColumns: 'repeat(6, 1fr)', gap: 1 }}>
              {(PARAMS[a.tipo] ?? []).map((p) => {
                const opcoes = p.nome === 'campo' && a.tipo === 'ATUALIZAR_CAMPO' ? camposEditaveis : p.opcoes
                return (
                  <TextField key={p.nome} size="small" label={p.rotulo} helperText={p.ajuda} sx={{ gridColumn: `span ${p.largura ?? 2}` }}
                    select={!!opcoes && !(p.nome === 'campo')} multiline={p.multilinha} minRows={p.multilinha ? 2 : undefined}
                    value={a[p.nome] ?? ''} onChange={(e) => mudar(i, p.nome, e.target.value)}
                    slotProps={p.nome === 'campo' ? { htmlInput: { list: 'campos-editaveis' } } : undefined}>
                    {opcoes && p.nome !== 'campo' && opcoes.map((o) => <MenuItem key={o} value={o}>{o || '—'}</MenuItem>)}
                  </TextField>
                )
              })}
            </Box>
          </Paper>
        )
      })}
      <datalist id="campos-editaveis">{(camposEditaveis ?? []).map((c) => <option key={c} value={c} />)}</datalist>
      <Box>
        <Button size="small" startIcon={<AddIcon />} onClick={() => onChange([...acoes, { tipo: 'NOTIFICAR', destino: 'PAPEL', papel: 'RH' }])}>Adicionar ação</Button>
      </Box>
    </Stack>
  )
}
