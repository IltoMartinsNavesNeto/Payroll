import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Alert, Box, Button, Card, CardActionArea, CardContent, LinearProgress, Paper, Stack, Typography } from '@mui/material'
import { api, fmt, qs } from '../api'
import { useApp } from '../contexto'
import { Cabecalho } from '../components/CrudPage'
import { SITUACOES, rotulo } from '../rotulos'

function Kpi({ titulo, valor, rota, alerta }: { titulo: string; valor: React.ReactNode; rota?: string; alerta?: boolean }) {
  const navegar = useNavigate()
  return (
    <Card variant="outlined" sx={{ borderColor: alerta ? 'warning.main' : undefined }}>
      <CardActionArea disabled={!rota} onClick={() => rota && navegar(rota)}>
        <CardContent>
          <Typography variant="body2" color="text.secondary">{titulo}</Typography>
          <Typography variant="h5" sx={{ fontWeight: 600 }}>{valor}</Typography>
        </CardContent>
      </CardActionArea>
    </Card>
  )
}

function Barras({ titulo, itens }: { titulo: string; itens: { rotulo: string; valor: number }[] }) {
  const max = Math.max(1, ...itens.map((i) => i.valor))
  return (
    <Paper variant="outlined" sx={{ p: 2 }}>
      <Typography variant="subtitle1" sx={{ fontWeight: 600, mb: 1 }}>{titulo}</Typography>
      {itens.length === 0 && <Typography variant="body2" color="text.secondary">Sem dados.</Typography>}
      <Stack spacing={1}>
        {itens.map((i) => (
          <Box key={i.rotulo}>
            <Stack direction="row" sx={{ justifyContent: 'space-between' }}><Typography variant="body2">{i.rotulo}</Typography><Typography variant="body2" sx={{ fontWeight: 600 }}>{i.valor}</Typography></Stack>
            <LinearProgress variant="determinate" value={(i.valor / max) * 100} sx={{ height: 8, borderRadius: 4 }} />
          </Box>
        ))}
      </Stack>
    </Paper>
  )
}

export function Painel() {
  const { empresaId, pode } = useApp()
  const [p, setP] = useState<any>(null)
  const [cfg, setCfg] = useState<any>(null)
  const navegar = useNavigate()
  useEffect(() => {
    api.get('/api/painel' + qs({ empresaId })).then(setP).catch(() => setP(null))
    if (pode('ADMIN', 'RH')) api.get('/api/configuracao/status' + qs({ empresaId })).then(setCfg).catch(() => {})
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [empresaId])

  const pendentesCfg = cfg ? cfg.passos.filter((x: any) => !x.concluido && !x.opcional).length : 0
  return (
    <Box>
      <Cabecalho titulo="Painel" descricao="Visão geral do quadro de pessoal." />
      {pendentesCfg > 0 && (
        <Alert severity="info" sx={{ mb: 2 }} action={<Button color="inherit" onClick={() => navegar('/configuracao')}>Abrir guia</Button>}>
          A configuração inicial tem {pendentesCfg} passo(s) obrigatório(s) pendente(s) ({cfg.concluidos}/{cfg.total} concluídos).
        </Alert>
      )}
      {!p ? <LinearProgress /> : (
        <Stack spacing={2}>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr 1fr', md: 'repeat(5, 1fr)' }, gap: 2 }}>
            <Kpi titulo="Colaboradores ativos" valor={p.ativos} rota="/colaboradores" />
            <Kpi titulo="Admissões no mês" valor={p.admissoesMes} />
            <Kpi titulo="Desligamentos no mês" valor={p.desligamentosMes} />
            <Kpi titulo="Folha base (salários)" valor={fmt.moeda(p.folhaBase)} />
            <Kpi titulo="Tarefas abertas" valor={p.tarefasAbertas} rota="/caixa" />
            <Kpi titulo="Experiências vencendo (30d)" valor={p.experienciasVencendo30d} alerta={p.experienciasVencendo30d > 0} rota="/colaboradores" />
            <Kpi titulo="Férias vencendo (60d)" valor={p.feriasVencendo60d} alerta={p.feriasVencendo60d > 0} />
            <Kpi titulo="Férias nos próximos 30d" valor={p.feriasProximos30d} />
            <Kpi titulo="Alterações salariais pendentes" valor={p.alteracoesPendentes} alerta={p.alteracoesPendentes > 0} rota="/aprovacoes" />
          </Box>
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: 'repeat(3, 1fr)' }, gap: 2 }}>
            <Barras titulo="Por situação" itens={Object.entries(p.porSituacao).map(([k, v]) => ({ rotulo: rotulo(SITUACOES, k), valor: v as number }))} />
            <Barras titulo="Por filial" itens={p.porFilial.map((i: any) => ({ rotulo: i.rotulo, valor: i.valor }))} />
            <Barras titulo="Por departamento" itens={p.porDepartamento.map((i: any) => ({ rotulo: i.rotulo, valor: i.valor }))} />
          </Box>
        </Stack>
      )}
    </Box>
  )
}
