import { useState } from 'react'
import { Box, Button, Paper, Stack, TextField, Typography, Alert } from '@mui/material'
import { api } from '../api'
import { useAcao, useApp } from '../contexto'
import { Cabecalho } from '../components/CrudPage'

export function Login() {
  const { entrar } = useApp()
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)
  return (
    <Box sx={{ minHeight: '100vh', display: 'grid', placeItems: 'center', bgcolor: 'background.default' }}>
      <Paper sx={{ p: 4, width: 380 }} component="form" onSubmit={async (e: React.FormEvent) => {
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
        <Stack spacing={2}>
          <Typography variant="h5" sx={{ fontWeight: 600 }}>Payroll HCM</Typography>
          <Typography variant="body2" color="text.secondary">Entre com seu e-mail e senha.</Typography>
          {erro && <Alert severity="error">{erro}</Alert>}
          <TextField label="E-mail" type="email" value={email} onChange={(e) => setEmail(e.target.value)} required autoFocus />
          <TextField label="Senha" type="password" value={senha} onChange={(e) => setSenha(e.target.value)} required />
          <Button type="submit" variant="contained" size="large" disabled={enviando}>Entrar</Button>
        </Stack>
      </Paper>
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
