import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Box, Button, Chip, LinearProgress, Paper, Stack, Typography } from '@mui/material'
import CheckCircleIcon from '@mui/icons-material/CheckCircle'
import RadioButtonUncheckedIcon from '@mui/icons-material/RadioButtonUnchecked'
import { api, qs } from '../api'
import { useApp } from '../contexto'
import { Cabecalho } from '../components/CrudPage'

/** Checklist guiado de implantação, calculado pelo backend a partir dos dados reais. */
export function Configuracao() {
  const { empresaId } = useApp()
  const [cfg, setCfg] = useState<any>(null)
  const navegar = useNavigate()
  useEffect(() => {
    api.get('/api/configuracao/status' + qs({ empresaId })).then(setCfg)
  }, [empresaId])
  if (!cfg) return <LinearProgress />
  return (
    <Box sx={{ maxWidth: 900 }}>
      <Cabecalho titulo="Guia de configuração" descricao={cfg.empresaNome ? `Empresa: ${cfg.empresaNome}` : 'Nenhuma empresa cadastrada ainda.'} />
      <Stack direction="row" spacing={2} sx={{ alignItems: 'center', mb: 2 }}>
        <LinearProgress variant="determinate" value={(cfg.concluidos / cfg.total) * 100} sx={{ flex: 1, height: 10, borderRadius: 5 }} />
        <Typography variant="body2" sx={{ fontWeight: 600 }}>{cfg.concluidos}/{cfg.total}</Typography>
      </Stack>
      <Stack spacing={1.5}>
        {cfg.passos.map((p: any) => (
          <Paper key={p.ordem} variant="outlined" sx={{ p: 2, display: 'flex', gap: 2, alignItems: 'center', opacity: p.concluido ? 0.75 : 1 }}>
            {p.concluido ? <CheckCircleIcon color="success" /> : <RadioButtonUncheckedIcon color="disabled" />}
            <Box sx={{ flex: 1 }}>
              <Stack direction="row" spacing={1} sx={{ alignItems: 'center' }}>
                <Typography sx={{ fontWeight: 600 }}>{p.ordem}. {p.titulo}</Typography>
                {p.opcional && <Chip size="small" label="opcional" />}
              </Stack>
              <Typography variant="body2" color="text.secondary">{p.descricao}</Typography>
            </Box>
            <Button variant={p.concluido ? 'text' : 'contained'} onClick={() => navegar(p.rota)}>{p.concluido ? 'Revisar' : 'Fazer'}</Button>
          </Paper>
        ))}
      </Stack>
    </Box>
  )
}
