import { useEffect, useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import {
  AppBar, Badge, Box, Divider, Drawer, IconButton, List, ListItemButton, ListItemIcon, ListItemText, ListSubheader,
  Menu, MenuItem, TextField, Toolbar, Tooltip, Typography,
} from '@mui/material'
import DashboardIcon from '@mui/icons-material/Dashboard'
import ChecklistIcon from '@mui/icons-material/Checklist'
import BusinessIcon from '@mui/icons-material/Business'
import StoreIcon from '@mui/icons-material/Store'
import AccountTreeIcon from '@mui/icons-material/AccountTree'
import WorkIcon from '@mui/icons-material/Work'
import EventIcon from '@mui/icons-material/Event'
import ManageAccountsIcon from '@mui/icons-material/ManageAccounts'
import TuneIcon from '@mui/icons-material/Tune'
import PeopleIcon from '@mui/icons-material/People'
import PriceCheckIcon from '@mui/icons-material/PriceCheck'
import BoltIcon from '@mui/icons-material/Bolt'
import NotificationsIcon from '@mui/icons-material/Notifications'
import AccountCircleIcon from '@mui/icons-material/AccountCircle'
import MenuIcon from '@mui/icons-material/Menu'
import { api } from '../api'
import { useApp } from '../contexto'

const LARGURA = 250

type Item = { rota: string; rotulo: string; icone: React.ReactNode; papeis: string[] }
const GRUPOS: { titulo: string; itens: Item[] }[] = [
  { titulo: 'Início', itens: [
    { rota: '/', rotulo: 'Painel', icone: <DashboardIcon />, papeis: ['ADMIN', 'RH', 'GESTOR'] },
    { rota: '/configuracao', rotulo: 'Guia de configuração', icone: <ChecklistIcon />, papeis: ['ADMIN', 'RH'] },
    { rota: '/caixa', rotulo: 'Notificações e tarefas', icone: <NotificationsIcon />, papeis: ['ADMIN', 'RH', 'GESTOR', 'COLABORADOR'] },
  ] },
  { titulo: 'Pessoas', itens: [
    { rota: '/colaboradores', rotulo: 'Colaboradores', icone: <PeopleIcon />, papeis: ['ADMIN', 'RH', 'GESTOR'] },
    { rota: '/aprovacoes', rotulo: 'Aprovações salariais', icone: <PriceCheckIcon />, papeis: ['ADMIN', 'RH'] },
  ] },
  { titulo: 'Estrutura', itens: [
    { rota: '/empresas', rotulo: 'Empresas', icone: <BusinessIcon />, papeis: ['ADMIN', 'RH'] },
    { rota: '/filiais', rotulo: 'Filiais', icone: <StoreIcon />, papeis: ['ADMIN', 'RH'] },
    { rota: '/departamentos', rotulo: 'Departamentos', icone: <AccountTreeIcon />, papeis: ['ADMIN', 'RH'] },
    { rota: '/cargos', rotulo: 'Cargos', icone: <WorkIcon />, papeis: ['ADMIN', 'RH'] },
    { rota: '/feriados', rotulo: 'Feriados', icone: <EventIcon />, papeis: ['ADMIN', 'RH'] },
  ] },
  { titulo: 'Personalização', itens: [
    { rota: '/automacoes', rotulo: 'Automações', icone: <BoltIcon />, papeis: ['ADMIN', 'RH'] },
    { rota: '/campos', rotulo: 'Campos personalizados', icone: <TuneIcon />, papeis: ['ADMIN', 'RH'] },
    { rota: '/usuarios', rotulo: 'Usuários', icone: <ManageAccountsIcon />, papeis: ['ADMIN', 'RH'] },
  ] },
]

export function Layout() {
  const { usuario, sair, empresas, empresaId, setEmpresaId, pode } = useApp()
  const [naoLidas, setNaoLidas] = useState(0)
  const [menu, setMenu] = useState<HTMLElement | null>(null)
  const [aberto, setAberto] = useState(false)
  const navegar = useNavigate()

  useEffect(() => {
    const ler = () => api.get('/api/notificacoes/nao-lidas').then((r) => setNaoLidas(r.total)).catch(() => {})
    ler()
    const t = setInterval(ler, 60000)
    return () => clearInterval(t)
  }, [])

  const gaveta = (
    <Box sx={{ overflow: 'auto' }}>
      <Toolbar />
      {GRUPOS.map((g) => {
        const itens = g.itens.filter((i) => usuario && i.papeis.includes(usuario.papel))
        if (!itens.length) return null
        return (
          <List key={g.titulo} dense subheader={<ListSubheader>{g.titulo}</ListSubheader>}>
            {itens.map((i) => (
              <ListItemButton key={i.rota} component={NavLink} to={i.rota} end={i.rota === '/'} onClick={() => setAberto(false)}
                sx={{ '&.active': { bgcolor: 'action.selected', fontWeight: 600 } }}>
                <ListItemIcon sx={{ minWidth: 36 }}>{i.icone}</ListItemIcon>
                <ListItemText primary={i.rotulo} />
              </ListItemButton>
            ))}
          </List>
        )
      })}
    </Box>
  )

  return (
    <Box sx={{ display: 'flex' }}>
      <AppBar position="fixed" sx={{ zIndex: (t) => t.zIndex.drawer + 1 }}>
        <Toolbar sx={{ gap: 2 }}>
          <IconButton color="inherit" sx={{ display: { md: 'none' } }} onClick={() => setAberto(!aberto)}><MenuIcon /></IconButton>
          <Typography variant="h6" sx={{ flexGrow: 1 }}>Payroll HCM</Typography>
          {pode('ADMIN') && empresas.length > 0 && (
            <TextField select size="small" value={empresaId ?? ''} onChange={(e) => setEmpresaId(Number(e.target.value))}
              sx={{ minWidth: 240, bgcolor: 'background.paper', borderRadius: 1 }}>
              {empresas.map((e) => <MenuItem key={e.id} value={e.id}>{e.nomeFantasia || e.razaoSocial}</MenuItem>)}
            </TextField>
          )}
          {!pode('ADMIN') && <Typography variant="body2">{empresas.find((e) => e.id === empresaId)?.nomeFantasia ?? ''}</Typography>}
          <Tooltip title="Notificações">
            <IconButton color="inherit" onClick={() => navegar('/caixa')}>
              <Badge badgeContent={naoLidas} color="error"><NotificationsIcon /></Badge>
            </IconButton>
          </Tooltip>
          <IconButton color="inherit" onClick={(e) => setMenu(e.currentTarget)}><AccountCircleIcon /></IconButton>
          <Menu anchorEl={menu} open={!!menu} onClose={() => setMenu(null)}>
            <MenuItem disabled>{usuario?.nome} ({usuario?.papel})</MenuItem>
            <Divider />
            <MenuItem onClick={() => { setMenu(null); navegar('/senha') }}>Trocar senha</MenuItem>
            <MenuItem onClick={sair}>Sair</MenuItem>
          </Menu>
        </Toolbar>
      </AppBar>
      <Drawer variant="temporary" open={aberto} onClose={() => setAberto(false)} sx={{ display: { md: 'none' }, '& .MuiDrawer-paper': { width: LARGURA } }}>{gaveta}</Drawer>
      <Drawer variant="permanent" sx={{ display: { xs: 'none', md: 'block' }, width: LARGURA, flexShrink: 0, '& .MuiDrawer-paper': { width: LARGURA, boxSizing: 'border-box' } }}>{gaveta}</Drawer>
      <Box component="main" sx={{ flexGrow: 1, p: 3, minWidth: 0 }}>
        <Toolbar />
        <Outlet />
      </Box>
    </Box>
  )
}
