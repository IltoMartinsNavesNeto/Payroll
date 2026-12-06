import { useCallback, useEffect, useState, type ReactNode } from 'react'
import {
  Box, Button, Chip, LinearProgress, Dialog, DialogActions, DialogContent, DialogTitle, IconButton, Paper, Stack, Table, TableBody,
  TableCell, TableContainer, TableHead, TableRow, Tooltip, Typography,
} from '@mui/material'
import AddIcon from '@mui/icons-material/Add'
import EditIcon from '@mui/icons-material/Edit'
import BlockIcon from '@mui/icons-material/Block'
import CheckCircleIcon from '@mui/icons-material/CheckCircle'
import DeleteIcon from '@mui/icons-material/Delete'
import { api, qs } from '../api'
import { useAcao, useApp } from '../contexto'
import { Formulario, type Campo } from './Formulario'

export type Coluna = { campo: string; rotulo: string; formato?: (valor: any, linha: any) => ReactNode }

export function Cabecalho({ titulo, descricao, acoes }: { titulo: string; descricao?: string; acoes?: ReactNode }) {
  return (
    <Stack direction={{ xs: 'column', sm: 'row' }} sx={{ alignItems: { sm: 'flex-end' }, justifyContent: 'space-between', mb: 2 }} spacing={1}>
      <Box>
        <Typography variant="h5" sx={{ fontWeight: 600 }}>{titulo}</Typography>
        {descricao && <Typography variant="body2" color="text.secondary">{descricao}</Typography>}
      </Box>
      <Stack direction="row" spacing={1}>{acoes}</Stack>
    </Stack>
  )
}

export function Tabela({ colunas, linhas, acoes, vazio, carregando }: { colunas: Coluna[]; linhas: any[] | null; acoes?: (l: any) => ReactNode; vazio?: string; carregando?: boolean }) {
  const lista = linhas ?? []
  const esperando = carregando || linhas === null
  return (
    <TableContainer component={Paper} variant="outlined">
      <Table size="small">
        <TableHead>
          <TableRow>
            {colunas.map((c) => <TableCell key={c.campo} sx={{ fontWeight: 600 }}>{c.rotulo}</TableCell>)}
            {acoes && <TableCell align="right" />}
          </TableRow>
        </TableHead>
        <TableBody>
          {esperando && lista.length === 0 && (
            <TableRow><TableCell colSpan={colunas.length + 1} sx={{ py: 4 }}><LinearProgress sx={{ maxWidth: 240, mx: 'auto' }} /></TableCell></TableRow>
          )}
          {!esperando && lista.length === 0 && (
            <TableRow><TableCell colSpan={colunas.length + 1} align="center" sx={{ color: 'text.secondary', py: 4 }}>{vazio ?? 'Nenhum registro.'}</TableCell></TableRow>
          )}
          {lista.map((l, i) => (
            <TableRow key={l.id ?? i} hover>
              {colunas.map((c) => {
                const v = c.campo.split('.').reduce((o: any, k) => o?.[k], l)
                return <TableCell key={c.campo}>{c.formato ? c.formato(v, l) : v}</TableCell>
              })}
              {acoes && <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>{acoes(l)}</TableCell>}
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </TableContainer>
  )
}

export const chipStatus = (s: string) => <Chip size="small" label={s === 'ATIVO' ? 'Ativo' : 'Inativo'} color={s === 'ATIVO' ? 'success' : 'default'} />

/** Tela genérica de cadastro: lista + diálogo de criação/edição + ativar/inativar/excluir. */
export function CrudPage(props: {
  titulo: string
  descricao?: string
  url: string
  porEmpresa?: boolean
  colunas: Coluna[]
  campos: Campo[] | ((valores: any) => Campo[])
  novo?: () => Record<string, any>
  paraForm?: (linha: any) => Record<string, any>
  paraApi?: (valores: any) => any
  statusUrl?: (linha: any, status: string) => string
  excluir?: boolean
  podeEditar?: boolean
  extras?: (linha: any, recarregar: () => void) => ReactNode
  largura?: 'sm' | 'md' | 'lg'
  aoSalvar?: () => void
}) {
  const { empresaId, pode } = useApp()
  const acao = useAcao()
  const [linhas, setLinhas] = useState<any[] | null>(null)
  const [dialogo, setDialogo] = useState<{ id?: number; valores: Record<string, any> } | null>(null)
  const editar = props.podeEditar ?? pode('ADMIN', 'RH')

  const carregar = useCallback(() => {
    acao(() => api.get(props.url + (props.porEmpresa ? qs({ empresaId }) : ''))).then((r) => r && setLinhas(r))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [props.url, props.porEmpresa, empresaId])

  useEffect(carregar, [carregar])

  const salvar = async () => {
    const corpo = props.paraApi ? props.paraApi(dialogo!.valores) : dialogo!.valores
    const ok = await acao(() => (dialogo!.id ? api.put(`${props.url}/${dialogo!.id}`, corpo) : api.post(props.url, corpo)), 'Salvo com sucesso.')
    if (ok !== undefined) {
      setDialogo(null)
      carregar()
      props.aoSalvar?.()
    }
  }

  const campos = typeof props.campos === 'function' ? props.campos(dialogo?.valores ?? {}) : props.campos

  return (
    <Box>
      <Cabecalho titulo={props.titulo} descricao={props.descricao}
        acoes={editar && <Button variant="contained" startIcon={<AddIcon />} onClick={() => setDialogo({ valores: { empresaId, ...(props.novo?.() ?? {}) } })}>Novo</Button>} />
      <Tabela colunas={props.colunas} linhas={linhas} acoes={(l) => (
        <>
          {props.extras?.(l, carregar)}
          {editar && (
            <Tooltip title="Editar"><IconButton size="small" onClick={() => setDialogo({ id: l.id, valores: props.paraForm ? props.paraForm(l) : structuredClone(l) })}><EditIcon fontSize="small" /></IconButton></Tooltip>
          )}
          {editar && props.statusUrl && l.status && (
            <Tooltip title={l.status === 'ATIVO' ? 'Inativar' : 'Reativar'}>
              <IconButton size="small" onClick={async () => {
                const novo = l.status === 'ATIVO' ? 'INATIVO' : 'ATIVO'
                if (await acao(() => api.patch(props.statusUrl!(l, novo)), novo === 'ATIVO' ? 'Reativado.' : 'Inativado.') !== undefined) carregar()
              }}>
                {l.status === 'ATIVO' ? <BlockIcon fontSize="small" /> : <CheckCircleIcon fontSize="small" />}
              </IconButton>
            </Tooltip>
          )}
          {editar && props.excluir && (
            <Tooltip title="Excluir">
              <IconButton size="small" onClick={async () => {
                if (!confirm('Excluir este registro?')) return
                if (await acao(() => api.del(`${props.url}/${l.id}`), 'Excluído.') !== undefined) carregar()
              }}><DeleteIcon fontSize="small" /></IconButton>
            </Tooltip>
          )}
        </>
      )} />
      <Dialog open={!!dialogo} onClose={() => setDialogo(null)} fullWidth maxWidth={props.largura ?? 'md'}>
        <DialogTitle>{dialogo?.id ? 'Editar' : 'Novo'} — {props.titulo}</DialogTitle>
        <DialogContent>
          {dialogo && <Formulario campos={campos} valores={dialogo.valores} edicao={!!dialogo.id} onChange={(v) => setDialogo({ ...dialogo, valores: v })} />}
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogo(null)}>Cancelar</Button>
          <Button variant="contained" onClick={salvar}>Salvar</Button>
        </DialogActions>
      </Dialog>
    </Box>
  )
}
