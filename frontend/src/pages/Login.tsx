import { useState } from 'react'
import { Alert, Box, Button, IconButton, InputAdornment, Stack, TextField, Tooltip, Typography } from '@mui/material'
import VisibilityIcon from '@mui/icons-material/VisibilityOutlined'
import VisibilityOffIcon from '@mui/icons-material/VisibilityOffOutlined'
import CheckCircleIcon from '@mui/icons-material/CheckCircleOutlined'
import DarkModeIcon from '@mui/icons-material/DarkModeOutlined'
import LightModeIcon from '@mui/icons-material/LightModeOutlined'
import { useModo } from '../modo'
import { api } from '../api'
import { useAcao, useApp } from '../contexto'
import { Cabecalho } from '../components/CrudPage'
import { CORES_MARCA, Logo } from '../components/Logo'

const DESTAQUES = [
  'Admissão, férias e desligamento com as regras da CLT',
  'Gatilhos, botões e ações agendadas sem programar',
  'Multiempresa com filiais, cargos e aprovações',
]

export function Login() {
  const { entrar } = useApp()
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [ver, setVer] = useState(false)
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)
  const { modo, alternar } = useModo()

  return (
    <Box sx={{ minHeight: '100vh', display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1.1fr 1fr' } }}>
      <Box sx={{
        display: { xs: 'none', md: 'flex' }, flexDirection: 'column', justifyContent: 'space-between', p: 6, color: '#fff', position: 'relative', overflow: 'hidden',
        background: `radial-gradient(circle at 85% 15%, rgba(102,187,106,0.25) 0, transparent 40%), linear-gradient(150deg, ${CORES_MARCA.azul} 0%, ${CORES_MARCA.azulEscuro} 100%)`,
      }}>
        <Logo tamanho={44} variante="branco" assinatura />
        <Box sx={{ maxWidth: 460 }}>
          <Typography variant="h4" sx={{ fontWeight: 800, lineHeight: 1.2, mb: 2 }}>Pessoas no centro, regras no automático.</Typography>
          <Typography sx={{ opacity: 0.8, mb: 4 }}>A gestão de capital humano da sua empresa em um só lugar, do cadastro ao desligamento.</Typography>
          <Stack spacing={1.5}>
            {DESTAQUES.map((d) => (
              <Stack key={d} direction="row" spacing={1.5} sx={{ alignItems: 'center' }}>
                <CheckCircleIcon sx={{ color: CORES_MARCA.verdeClaro }} />
                <Typography sx={{ opacity: 0.92 }}>{d}</Typography>
              </Stack>
            ))}
          </Stack>
        </Box>
        <Typography variant="caption" sx={{ opacity: 0.6 }}>© {new Date().getFullYear()} Payroll HCM</Typography>
      </Box>

      <Box sx={{ display: 'grid', placeItems: 'center', p: 3, bgcolor: 'background.default', position: 'relative' }}>
        <Tooltip title={modo === 'dark' ? 'Usar modo claro' : 'Usar modo escuro'}>
          <IconButton onClick={alternar} sx={{ position: 'absolute', top: 16, right: 16 }} aria-label="Alternar modo claro/escuro">{modo === 'dark' ? <LightModeIcon /> : <DarkModeIcon />}</IconButton>
        </Tooltip>
        <Box component="form" sx={{ width: '100%', maxWidth: 380 }} onSubmit={async (e: React.FormEvent) => {
          e.preventDefault()
          setEnviando(true)
          setErro('')
          try {
            await entrar(email, senha)
          } catch (x) {
            setErro((x as Error).message)
          } finally {
            setEnviando(false)
          }
        }}>
          <Box sx={{ display: { md: 'none' }, mb: 4 }}><Logo tamanho={40} assinatura /></Box>
          <Typography variant="h5" sx={{ mb: 0.5 }}>Bem-vindo de volta</Typography>
          <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>Entre com seu e-mail corporativo e senha.</Typography>
          <Stack spacing={2}>
            {erro && <Alert severity="error">{erro}</Alert>}
            <TextField label="E-mail" type="email" size="medium" value={email} onChange={(e) => setEmail(e.target.value)} required autoFocus autoComplete="username" fullWidth />
            <TextField label="Senha" type={ver ? 'text' : 'password'} size="medium" value={senha} onChange={(e) => setSenha(e.target.value)} required autoComplete="current-password" fullWidth
              slotProps={{ input: { endAdornment: (
                <InputAdornment position="end">
                  <IconButton onClick={() => setVer(!ver)} edge="end" aria-label={ver ? 'Ocultar senha' : 'Mostrar senha'}>{ver ? <VisibilityOffIcon /> : <VisibilityIcon />}</IconButton>
                </InputAdornment>
              ) } }} />
            <Button type="submit" variant="contained" size="large" disabled={enviando} sx={{ py: 1.25 }}>{enviando ? 'Entrando…' : 'Entrar'}</Button>
          </Stack>
        </Box>
      </Box>
    </Box>
  )
}

export function TrocarSenha() {
  const acao = useAcao()
  const [v, setV] = useState({ senhaAtual: '', novaSenha: '', confirmacao: '' })
  const { avisar } = useApp()
  return (
    <Box sx={{ maxWidth: 420 }}>
      <Cabecalho titulo="Trocar senha" descricao="Mínimo de 8 caracteres." />
      <Stack spacing={2}>
        <TextField label="Senha atual" type="password" value={v.senhaAtual} onChange={(e) => setV({ ...v, senhaAtual: e.target.value })} />
        <TextField label="Nova senha" type="password" value={v.novaSenha} onChange={(e) => setV({ ...v, novaSenha: e.target.value })} />
        <TextField label="Confirme a nova senha" type="password" value={v.confirmacao} onChange={(e) => setV({ ...v, confirmacao: e.target.value })} />
        <Button variant="contained" onClick={async () => {
          if (v.novaSenha !== v.confirmacao) return avisar('As senhas não conferem.', 'error')
          if (await acao(() => api.post('/api/auth/senha', { senhaAtual: v.senhaAtual, novaSenha: v.novaSenha }), 'Senha alterada.') !== undefined) {
            setV({ senhaAtual: '', novaSenha: '', confirmacao: '' })
          }
        }}>Salvar</Button>
      </Stack>
    </Box>
  )
}
