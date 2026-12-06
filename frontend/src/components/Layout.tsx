import { useEffect, useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import {
  AppBar, Avatar, Badge, Box, Divider, Drawer, IconButton, List, ListItemButton, ListItemIcon, ListItemText, ListSubheader,
  Menu, MenuItem, TextField, Toolbar, Tooltip, Typography, alpha,
} from '@mui/material'
import DashboardIcon from '@mui/icons-material/DashboardOutlined'
import ChecklistIcon from '@mui/icons-material/ChecklistOutlined'
import BusinessIcon from '@mui/icons-material/BusinessOutlined'
import StoreIcon from '@mui/icons-material/StoreOutlined'
import AccountTreeIcon from '@mui/icons-material/AccountTreeOutlined'
import WorkIcon from '@mui/icons-material/WorkOutlined'
import EventIcon from '@mui/icons-material/EventOutlined'
import ManageAccountsIcon from '@mui/icons-material/ManageAccountsOutlined'
import TuneIcon from '@mui/icons-material/TuneOutlined'
import PeopleIcon from '@mui/icons-material/PeopleOutlined'
import PriceCheckIcon from '@mui/icons-material/PriceCheckOutlined'
import BoltIcon from '@mui/icons-material/BoltOutlined'
import NotificationsIcon from '@mui/icons-material/NotificationsOutlined'
import MenuIcon from '@mui/icons-material/Menu'
import LogoutIcon from '@mui/icons-material/Logout'
import LockResetIcon from '@mui/icons-material/LockReset'
import DarkModeIcon from '@mui/icons-material/DarkModeOutlined'
import LightModeIcon from '@mui/icons-material/LightModeOutlined'
import ContrastIcon from '@mui/icons-material/Contrast'
import CheckIcon from '@mui/icons-material/Check'
import { useModo, type Preferencia } from '../modo'
import { tokens } from '../tema'
import { Logo } from './Logo'
import { PAPEIS, rotulo } from '../rotulos'
import { api } from '../api'
import { useApp } from '../contexto'

const LARGURA = 264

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

const iniciais = (nome?: string) => (nome ?? '?').split(' ').filter(Boolean).slice(0, 2).map((p) => p[0]).join('').toUpperCase()

export function Layout() {
  const { usuario, sair, empresas, empresaId, setEmpresaId, pode } = useApp()
  const [naoLidas, setNaoLidas] = useState(0)
  const [menu, setMenu] = useState<HTMLElement | null>(null)
  const [aberto, setAberto] = useState(false)
  const navegar = useNavigate()
  const { modo, preferencia, definir, alternar } = useModo()

  useEffect(() => {
    const ler = () => api.get('/api/notificacoes/nao-lidas').then((r) => setNaoLidas(r.total)).catch(() => {})
    ler()
    const t = setInterval(ler, 60000)
    return () => clearInterval(t)
  }, [])

  const empresaAtual = empresas.find((e) => e.id === empresaId)

  const gaveta = (
    <Box sx={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
      <Box sx={{ height: 64, px: 2.5, display: 'flex', alignItems: 'center', cursor: 'pointer', flexShrink: 0 }} onClick={() => navegar('/')}>
        <Logo tamanho={34} />
      </Box>
      <Box sx={{ flex: 1, overflowY: 'auto', px: 1.5, pb: 2 }}>
        {GRUPOS.map((g) => {
          const itens = g.itens.filter((i) => usuario && i.papeis.includes(usuario.papel))
          if (!itens.length) return null
          return (
            <List key={g.titulo} dense disablePadding subheader={<ListSubheader disableSticky sx={{ bgcolor: 'transparent', px: 1.5, mt: 1.5 }}>{g.titulo}</ListSubheader>}>
              {itens.map((i) => (
                <ListItemButton key={i.rota} component={NavLink} to={i.rota} end={i.rota === '/'} onClick={() => setAberto(false)}
                  sx={{
                    borderRadius: 2, mb: 0.25, py: 0.75, color: 'text.secondary',
                    '& .MuiListItemIcon-root': { color: 'inherit', minWidth: 34 },
                    '& .MuiSvgIcon-root': { fontSize: 20 },
                    '&:hover': { bgcolor: (t) => alpha(t.palette.primary.main, 0.05), color: 'text.primary' },
                    '&.active': { bgcolor: (t) => alpha(t.palette.primary.main, 0.09), color: 'primary.main', '& .MuiListItemText-primary': { fontWeight: 650 } },
                  }}>
                  <ListItemIcon>{i.icone}</ListItemIcon>
                  <ListItemText primary={i.rotulo} slotProps={{ primary: { sx: { fontSize: 14, fontWeight: 500 } } }} />
                  {i.rota === '/caixa' && naoLidas > 0 && <Badge badgeContent={naoLidas} color="error" sx={{ mr: 1 }} />}
                </ListItemButton>
              ))}
            </List>
          )
        })}
      </Box>
      <Divider />
      <Box sx={{ p: 1.5, display: 'flex', alignItems: 'center', gap: 1.25 }}>
        <Avatar sx={{ width: 36, height: 36, fontSize: 14, fontWeight: 700, bgcolor: 'primary.main' }}>{iniciais(usuario?.nome)}</Avatar>
        <Box sx={{ minWidth: 0, flex: 1 }}>
          <Typography variant="body2" noWrap sx={{ fontWeight: 600 }}>{usuario?.nome}</Typography>
          <Typography variant="caption" color="text.secondary" noWrap component="div">{rotulo(PAPEIS, usuario?.papel)}</Typography>
        </Box>
        <Tooltip title="Sair"><IconButton size="small" onClick={sair}><LogoutIcon fontSize="small" /></IconButton></Tooltip>
      </Box>
    </Box>
  )

  return (
    <Box sx={{ display: 'flex', minHeight: '100vh' }}>
      <AppBar position="fixed" sx={{ width: { md: `calc(100% - ${LARGURA}px)` }, ml: { md: `${LARGURA}px` }, bgcolor: tokens(modo).barra, backdropFilter: 'blur(8px)', borderBottom: 1, borderColor: 'divider' }}>
        <Toolbar sx={{ gap: 1.5, minHeight: { xs: 64 } }}>
          <IconButton sx={{ display: { md: 'none' } }} onClick={() => setAberto(!aberto)}><MenuIcon /></IconButton>
          <Box sx={{ display: { xs: 'block', md: 'none' } }}><Logo tamanho={28} /></Box>
          <Box sx={{ flexGrow: 1 }} />
          {pode('ADMIN') && empresas.length > 0 ? (
            <TextField select value={empresaId ?? ''} onChange={(e) => setEmpresaId(Number(e.target.value))} sx={{ minWidth: 220 }}
              slotProps={{ input: { startAdornment: <BusinessIcon fontSize="small" sx={{ color: 'text.secondary', mr: 1 }} /> } }}>
              {empresas.map((e) => <MenuItem key={e.id} value={e.id}>{e.nomeFantasia || e.razaoSocial}</MenuItem>)}
            </TextField>
          ) : empresaAtual && (
            <Typography variant="body2" color="text.secondary" sx={{ display: 'flex', alignItems: 'center', gap: 0.75 }}>
              <BusinessIcon fontSize="small" />{empresaAtual.nomeFantasia || empresaAtual.razaoSocial}
            </Typography>
          )}
          <Tooltip title={modo === 'dark' ? 'Usar modo claro' : 'Usar modo escuro'}>
            <IconButton onClick={alternar} aria-label="Alternar modo claro/escuro">{modo === 'dark' ? <LightModeIcon /> : <DarkModeIcon />}</IconButton>
          </Tooltip>
          <Tooltip title="Notificações">
            <IconButton onClick={() => navegar('/caixa')}>
              <Badge badgeContent={naoLidas} color="error"><NotificationsIcon /></Badge>
            </IconButton>
          </Tooltip>
          <IconButton onClick={(e) => setMenu(e.currentTarget)} sx={{ p: 0.5 }}>
            <Avatar sx={{ width: 32, height: 32, fontSize: 13, fontWeight: 700, bgcolor: 'secondary.main' }}>{iniciais(usuario?.nome)}</Avatar>
          </IconButton>
          <Menu anchorEl={menu} open={!!menu} onClose={() => setMenu(null)} anchorOrigin={{ vertical: 'bottom', horizontal: 'right' }} transformOrigin={{ vertical: 'top', horizontal: 'right' }}>
            <Box sx={{ px: 2, py: 1 }}>
              <Typography variant="body2" sx={{ fontWeight: 600 }}>{usuario?.nome}</Typography>
              <Typography variant="caption" color="text.secondary">{usuario?.email}</Typography>
            </Box>
            <Divider />
            <Typography variant="overline" color="text.secondary" sx={{ px: 2, display: 'block', mt: 0.5 }}>Aparência</Typography>
            {([['light', 'Claro', <LightModeIcon fontSize="small" />], ['dark', 'Escuro', <DarkModeIcon fontSize="small" />], ['sistema', 'Igual ao sistema', <ContrastIcon fontSize="small" />]] as [Preferencia, string, React.ReactNode][]).map(([v, r, ic]) => (
              <MenuItem key={v} selected={preferencia === v} onClick={() => definir(v)}>
                <ListItemIcon>{ic}</ListItemIcon>
                <ListItemText>{r}</ListItemText>
                {preferencia === v && <CheckIcon fontSize="small" sx={{ ml: 2, color: 'primary.main' }} />}
              </MenuItem>
            ))}
            <Divider />
            <MenuItem onClick={() => { setMenu(null); navegar('/senha') }}><ListItemIcon><LockResetIcon fontSize="small" /></ListItemIcon>Trocar senha</MenuItem>
            <MenuItem onClick={sair}><ListItemIcon><LogoutIcon fontSize="small" /></ListItemIcon>Sair</MenuItem>
          </Menu>
        </Toolbar>
      </AppBar>
      <Drawer variant="temporary" open={aberto} onClose={() => setAberto(false)} sx={{ display: { md: 'none' }, '& .MuiDrawer-paper': { width: LARGURA } }}>{gaveta}</Drawer>
      <Drawer variant="permanent" sx={{ display: { xs: 'none', md: 'block' }, width: LARGURA, flexShrink: 0, '& .MuiDrawer-paper': { width: LARGURA, boxSizing: 'border-box', borderRightColor: 'divider' } }}>{gaveta}</Drawer>
      <Box component="main" sx={{ flexGrow: 1, minWidth: 0, px: { xs: 2, md: 4 }, py: 3 }}>
        <Toolbar />
        <Box sx={{ maxWidth: 1400, mx: 'auto' }}>
          <Outlet />
        </Box>
      </Box>
    </Box>
  )
}
