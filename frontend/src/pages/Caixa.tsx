import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Box, Button, Chip, List, ListItemButton, ListItemText, Paper, Stack, Tab, Tabs, Typography } from '@mui/material'
import { api, fmt, qs } from '../api'
import { useAcao, useApp } from '../contexto'
import { Cabecalho, Tabela } from '../components/CrudPage'

export function Caixa() {
  const { pode, empresaId } = useApp()
  const acao = useAcao()
  const navegar = useNavigate()
  const [aba, setAba] = useState(0)
  const [notificacoes, setNotificacoes] = useState<any[]>([])
  const [tarefas, setTarefas] = useState<any[] | null>(null)
  const [status, setStatus] = useState('ABERTA')

  const carregar = useCallback(() => {
    acao(() => api.get('/api/notificacoes')).then((r) => r && setNotificacoes(r))
    const url = aba === 2 ? '/api/tarefas' + qs({ empresaId, status }) : '/api/tarefas/minhas' + qs({ status })
    acao(() => api.get(url)).then((r) => r && setTarefas(r))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [aba, status, empresaId])
  useEffect(carregar, [carregar])

  const abrir = (x: any) => x.entidade === 'COLABORADOR' && x.registroId && pode('ADMIN', 'RH', 'GESTOR') && navegar(`/colaboradores/${x.registroId}`)

  return (
    <Box sx={{ maxWidth: 1100 }}>
      <Cabecalho titulo="Notificações e tarefas" descricao="Gerados pelos gatilhos, botões e ações agendadas." />
      <Tabs value={aba} onChange={(_, v) => setAba(v)} sx={{ mb: 2 }}>
        <Tab label={`Notificações (${notificacoes.filter((n) => !n.lida).length})`} />
        <Tab label="Minhas tarefas" />
        {pode('ADMIN', 'RH') && <Tab label="Todas as tarefas" />}
      </Tabs>
      {aba === 0 && (
        <Paper variant="outlined">
          <Stack direction="row" sx={{ justifyContent: 'flex-end', p: 1 }}>
            <Button size="small" onClick={async () => { await acao(() => api.post('/api/notificacoes/lidas')); carregar() }}>Marcar todas como lidas</Button>
          </Stack>
          {notificacoes.length === 0 && <Typography sx={{ p: 3 }} color="text.secondary" align="center">Nenhuma notificação.</Typography>}
          <List dense>
            {notificacoes.map((n) => (
              <ListItemButton key={n.id} sx={{ bgcolor: n.lida ? undefined : 'action.hover' }} onClick={async () => {
                if (!n.lida) await acao(() => api.post(`/api/notificacoes/${n.id}/lida`))
                carregar()
                abrir(n)
              }}>
                <ListItemText
                  primary={<Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}><Typography sx={{ fontWeight: n.lida ? 400 : 600 }}>{n.titulo}</Typography>{!n.lida && <Chip size="small" color="primary" label="nova" />}</Stack>}
                  secondary={<>{n.mensagem}<br />{fmt.dataHora(n.criadaEm)}</>} />
              </ListItemButton>
            ))}
          </List>
        </Paper>
      )}
      {aba > 0 && (
        <>
          <Stack direction="row" spacing={1} sx={{ mb: 1 }}>
            {['ABERTA', 'CONCLUIDA', ''].map((s) => (
              <Chip key={s} label={s === '' ? 'Todas' : s === 'ABERTA' ? 'Abertas' : 'Concluídas'} color={status === s ? 'primary' : 'default'} onClick={() => setStatus(s)} />
            ))}
          </Stack>
          <Tabela
            linhas={tarefas}
            vazio="Nenhuma tarefa."
            colunas={[
              { campo: 'titulo', rotulo: 'Tarefa' },
              { campo: 'descricao', rotulo: 'Descrição' },
              { campo: 'papel', rotulo: 'Papel' },
              { campo: 'prazo', rotulo: 'Prazo', formato: (v) => <Typography variant="body2" color={v && v < new Date().toISOString().substring(0, 10) ? 'error' : undefined}>{fmt.data(v)}</Typography> },
              { campo: 'status', rotulo: 'Status', formato: (v) => <Chip size="small" label={v} color={v === 'ABERTA' ? 'warning' : 'success'} /> },
              { campo: 'concluidaPor', rotulo: 'Concluída por', formato: (v, l) => (v ? `${v} em ${fmt.dataHora(l.concluidaEm)}` : '') },
            ]}
            acoes={(t) => (
              <>
                {t.entidade === 'COLABORADOR' && pode('ADMIN', 'RH', 'GESTOR') && <Button size="small" onClick={() => abrir(t)}>Abrir</Button>}
                {t.status === 'ABERTA' && <Button size="small" color="success" onClick={async () => {
                  if (await acao(() => api.post(`/api/tarefas/${t.id}/concluir`), 'Tarefa concluída.') !== undefined) carregar()
                }}>Concluir</Button>}
              </>
            )}
          />
        </>
      )}
    </Box>
  )
}
