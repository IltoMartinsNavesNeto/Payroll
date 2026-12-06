import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Alert, Box, Button, Card, CardActionArea, CardContent, LinearProgress, Paper, Stack, Typography, alpha } from '@mui/material'
import GroupsIcon from '@mui/icons-material/GroupsOutlined'
import PersonAddIcon from '@mui/icons-material/PersonAddAltOutlined'
import PersonRemoveIcon from '@mui/icons-material/PersonRemoveOutlined'
import PaymentsIcon from '@mui/icons-material/PaymentsOutlined'
import TaskIcon from '@mui/icons-material/TaskAltOutlined'
import HourglassIcon from '@mui/icons-material/HourglassBottomOutlined'
import BeachIcon from '@mui/icons-material/BeachAccessOutlined'
import FlightIcon from '@mui/icons-material/FlightTakeoffOutlined'
import PriceCheckIcon from '@mui/icons-material/PriceCheckOutlined'
import { api, fmt, qs } from '../api'
import { useApp } from '../contexto'
import { Cabecalho } from '../components/CrudPage'
import { SITUACOES, rotulo } from '../rotulos'

function Kpi({ titulo, valor, rota, alerta, icone, cor = 'primary' }: { titulo: string; valor: React.ReactNode; rota?: string; alerta?: boolean; icone: React.ReactNode; cor?: 'primary' | 'secondary' | 'warning' | 'info' | 'error' }) {
  const navegar = useNavigate()
  return (
    <Card sx={{ borderColor: alerta ? 'warning.main' : undefined, transition: 'box-shadow .2s, transform .2s', '&:hover': rota ? { boxShadow: '0 6px 20px rgba(16,24,40,0.08)', transform: 'translateY(-1px)' } : undefined }}>
      <CardActionArea disabled={!rota} onClick={() => rota && navegar(rota)} sx={{ height: '100%' }}>
        <CardContent sx={{ display: 'flex', gap: 1.5, alignItems: 'flex-start' }}>
          <Box sx={{ width: 40, height: 40, borderRadius: 2, display: 'grid', placeItems: 'center', flexShrink: 0, color: `${alerta ? 'warning' : cor}.main`, bgcolor: (t) => alpha(t.palette[alerta ? 'warning' : cor].main, 0.1) }}>{icone}</Box>
          <Box sx={{ minWidth: 0 }}>
            <Typography variant="body2" color="text.secondary" sx={{ lineHeight: 1.3 }}>{titulo}</Typography>
            <Typography variant="h5" sx={{ mt: 0.5 }}>{valor}</Typography>
          </Box>
        </CardContent>
      </CardActionArea>
    </Card>
  )
}

function Barras({ titulo, itens }: { titulo: string; itens: { rotulo: string; valor: number }[] }) {
  const max = Math.max(1, ...itens.map((i) => i.valor))
  return (
    <Paper variant="outlined" sx={{ p: 2.5 }}>
      <Typography variant="subtitle1" sx={{ mb: 2 }}>{titulo}</Typography>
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
          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', lg: 'repeat(3, 1fr)', xl: 'repeat(5, 1fr)' }, gap: 2 }}>
            <Kpi icone={<GroupsIcon />} titulo="Colaboradores ativos" valor={p.ativos} rota="/colaboradores" />
            <Kpi icone={<PersonAddIcon />} cor="secondary" titulo="Admissões no mês" valor={p.admissoesMes} />
            <Kpi icone={<PersonRemoveIcon />} cor="error" titulo="Desligamentos no mês" valor={p.desligamentosMes} />
            <Kpi icone={<PaymentsIcon />} cor="secondary" titulo="Folha base (salários)" valor={fmt.moeda(p.folhaBase)} />
            <Kpi icone={<TaskIcon />} cor="info" titulo="Tarefas abertas" valor={p.tarefasAbertas} rota="/caixa" />
            <Kpi icone={<HourglassIcon />} titulo="Experiências vencendo (30d)" valor={p.experienciasVencendo30d} alerta={p.experienciasVencendo30d > 0} rota="/colaboradores" />
            <Kpi icone={<BeachIcon />} titulo="Férias vencendo (60d)" valor={p.feriasVencendo60d} alerta={p.feriasVencendo60d > 0} />
            <Kpi icone={<FlightIcon />} cor="info" titulo="Férias nos próximos 30d" valor={p.feriasProximos30d} />
            <Kpi icone={<PriceCheckIcon />} titulo="Alterações salariais pendentes" valor={p.alteracoesPendentes} alerta={p.alteracoesPendentes > 0} rota="/aprovacoes" />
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
