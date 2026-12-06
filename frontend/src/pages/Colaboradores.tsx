import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Box, Button, Chip, MenuItem, Stack, TablePagination, TextField } from '@mui/material'
import PersonAddIcon from '@mui/icons-material/PersonAdd'
import { api, fmt, qs } from '../api'
import { useAcao, useApp } from '../contexto'
import { Cabecalho, Tabela } from '../components/CrudPage'
import { useOpcoes } from '../components/opcoes'
import { AvatarColaborador } from '../components/Foto'
import { SITUACOES, TIPOS_CONTRATO, corSituacao, rotulo } from '../rotulos'

export function Colaboradores() {
  const { empresaId, pode } = useApp()
  const acao = useAcao()
  const navegar = useNavigate()
  const filiais = useOpcoes('filiais', empresaId)
  const departamentos = useOpcoes('departamentos', empresaId)
  const [filtro, setFiltro] = useState<any>({ busca: '', situacao: '', filialId: '', departamentoId: '' })
  const [pagina, setPagina] = useState(0)
  const [tamanho, setTamanho] = useState(20)
  const [dados, setDados] = useState<any>({ content: [], page: { totalElements: 0 } })
  const [carregando, setCarregando] = useState(true)

  useEffect(() => {
    setCarregando(true)
    const t = setTimeout(() => {
      acao(() => api.get('/api/colaboradores' + qs({ empresaId, ...filtro, page: pagina, size: tamanho, sort: 'nome' })))
        .then((r) => r && setDados(r))
        .finally(() => setCarregando(false))
    }, 250)
    return () => clearTimeout(t)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [empresaId, filtro, pagina, tamanho])

  const filtrar = (k: string, v: string) => { setPagina(0); setFiltro({ ...filtro, [k]: v }) }
  const sel = (k: string, label: string, opcoes: { valor: string; rotulo: string }[]) => (
    <TextField select size="small" label={label} value={filtro[k]} onChange={(e) => filtrar(k, e.target.value)} sx={{ minWidth: 170 }}>
      <MenuItem value="">Todos</MenuItem>
      {opcoes.map((o) => <MenuItem key={o.valor} value={o.valor}>{o.rotulo}</MenuItem>)}
    </TextField>
  )

  return (
    <Box>
      <Cabecalho titulo="Colaboradores" descricao="Cadastro, ficha funcional e movimentações."
        acoes={pode('ADMIN', 'RH') && <Button variant="contained" startIcon={<PersonAddIcon />} onClick={() => navegar('/colaboradores/novo')}>Admitir</Button>} />
      <Stack direction={{ xs: 'column', md: 'row' }} spacing={1} sx={{ mb: 2 }}>
        <TextField size="small" label="Buscar por nome, CPF ou matrícula" value={filtro.busca} onChange={(e) => filtrar('busca', e.target.value)} sx={{ flex: 1 }} />
        {sel('situacao', 'Situação', SITUACOES)}
        {sel('filialId', 'Filial', filiais)}
        {sel('departamentoId', 'Departamento', departamentos)}
      </Stack>
      <Tabela
        linhas={dados.content}
        carregando={carregando}
        colunas={[
          { campo: 'matricula', rotulo: 'Matrícula' },
          { campo: 'nome', rotulo: 'Nome', formato: (v, l) => (
            <Stack direction="row" spacing={1.25} sx={{ alignItems: 'center' }}>
              <AvatarColaborador id={l.id} nome={v} versao={l.fotoVersao} tamanho={32} />
              <span>{v}</span>
            </Stack>
          ) },
          { campo: 'cpf', rotulo: 'CPF', formato: fmt.cpf },
          { campo: 'cargoNome', rotulo: 'Cargo' },
          { campo: 'departamentoNome', rotulo: 'Departamento' },
          { campo: 'filialNome', rotulo: 'Filial' },
          { campo: 'tipoContrato', rotulo: 'Contrato', formato: (v) => rotulo(TIPOS_CONTRATO, v) },
          { campo: 'dataAdmissao', rotulo: 'Admissão', formato: fmt.data },
          { campo: 'situacao', rotulo: 'Situação', formato: (v) => <Chip size="small" label={rotulo(SITUACOES, v)} color={corSituacao(v)} /> },
        ]}
        acoes={(l) => <Button size="small" onClick={() => navegar(`/colaboradores/${l.id}`)}>Abrir ficha</Button>}
        vazio="Nenhum colaborador encontrado."
      />
      <TablePagination component="div" count={dados.page?.totalElements ?? 0} page={pagina} rowsPerPage={tamanho}
        onPageChange={(_, p) => setPagina(p)} onRowsPerPageChange={(e) => { setTamanho(Number(e.target.value)); setPagina(0) }}
        labelRowsPerPage="Por página" rowsPerPageOptions={[10, 20, 50, 100]} />
    </Box>
  )
}
