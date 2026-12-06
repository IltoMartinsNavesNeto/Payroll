import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Alert, Box, Button, Paper, Stack, Typography } from '@mui/material'
import { api, hoje } from '../api'
import { useAcao, useApp } from '../contexto'
import { Cabecalho } from '../components/CrudPage'
import { Formulario, camposEndereco, type Campo } from '../components/Formulario'
import { useOpcoes } from '../components/opcoes'
import { useCamposExtras } from '../components/camposExtras'
import { AvatarColaborador, EditorFoto } from '../components/Foto'
import { ESTADOS_CIVIS, SEXOS, TIPOS_COLABORADOR, TIPOS_CONTRATO } from '../rotulos'

export const camposPessoais: Campo[] = [
  { nome: 'nome', rotulo: 'Nome completo', obrigatorio: true, largura: 3 },
  { nome: 'nomeSocial', rotulo: 'Nome social', largura: 3 },
  { nome: 'cpf', rotulo: 'CPF', obrigatorio: true },
  { nome: 'rg', rotulo: 'RG' },
  { nome: 'pis', rotulo: 'PIS/PASEP/NIT' },
  { nome: 'dataNascimento', rotulo: 'Data de nascimento', tipo: 'data', obrigatorio: true },
  { nome: 'sexo', rotulo: 'Sexo', tipo: 'select', opcoes: SEXOS },
  { nome: 'estadoCivil', rotulo: 'Estado civil', tipo: 'select', opcoes: ESTADOS_CIVIS },
  { nome: 'email', rotulo: 'E-mail', largura: 3 },
  { nome: 'telefone', rotulo: 'Telefone', largura: 3 },
]

export const camposBancarios: Campo[] = [
  { nome: 'banco', rotulo: 'Banco', largura: 1 },
  { nome: 'agencia', rotulo: 'Agência', largura: 1 },
  { nome: 'conta', rotulo: 'Conta', largura: 2 },
  { nome: 'chavePix', rotulo: 'Chave PIX', largura: 2 },
]

function Secao({ titulo, children }: { titulo: string; children: React.ReactNode }) {
  return (
    <Paper variant="outlined" sx={{ p: 2 }}>
      <Typography variant="subtitle1" sx={{ fontWeight: 600, mb: 1 }}>{titulo}</Typography>
      {children}
    </Paper>
  )
}

export function Admissao() {
  const { empresaId } = useApp()
  const acao = useAcao()
  const navegar = useNavigate()
  const filiais = useOpcoes('filiais', empresaId)
  const departamentos = useOpcoes('departamentos', empresaId)
  const cargos = useOpcoes('cargos', empresaId)
  const gestores = useOpcoes('colaboradores', empresaId)
  const extras = useCamposExtras(empresaId)
  const [foto, setFoto] = useState<{ blob: Blob; previa: string } | null>(null)
  const [editorFoto, setEditorFoto] = useState(false)
  const [v, setV] = useState<Record<string, any>>({
    dataAdmissao: hoje(), tipoColaborador: 'EMPREGADO', tipoContrato: 'CLT_INDETERMINADO', contratoExperiencia: true,
    jornadaSemanal: 44, endereco: {}, camposExtras: {},
  })

  const contrato: Campo[] = [
    { nome: 'filialId', rotulo: 'Filial', tipo: 'select', opcoes: filiais, obrigatorio: true },
    { nome: 'departamentoId', rotulo: 'Departamento', tipo: 'select', opcoes: departamentos },
    { nome: 'cargoId', rotulo: 'Cargo', tipo: 'select', opcoes: cargos, obrigatorio: true },
    { nome: 'gestorId', rotulo: 'Gestor imediato', tipo: 'select', opcoes: gestores, largura: 3 },
    { nome: 'dataAdmissao', rotulo: 'Data de admissão', tipo: 'data', obrigatorio: true, largura: 1 },
    { nome: 'salario', rotulo: 'Salário (R$)', tipo: 'numero', obrigatorio: true, largura: 1 },
    { nome: 'tipoColaborador', rotulo: 'Tipo de colaborador', tipo: 'select', opcoes: TIPOS_COLABORADOR, obrigatorio: true },
    { nome: 'tipoContrato', rotulo: 'Tipo de contrato', tipo: 'select', opcoes: TIPOS_CONTRATO, obrigatorio: true },
    { nome: 'jornadaSemanal', rotulo: 'Jornada semanal (h)', tipo: 'numero', largura: 1 },
    { nome: 'contratoExperiencia', rotulo: 'Contrato de experiência', tipo: 'bool', largura: 1,
      visivel: (x) => String(x.tipoContrato).startsWith('CLT') },
  ]

  const salvar = async () => {
    const r = await acao(() => api.post('/api/colaboradores', { ...v, empresaId }), 'Colaborador admitido.')
    if (!r) return
    if (foto) await acao(() => api.enviarArquivo(`/api/colaboradores/${r.id}/foto`, foto.blob, 'arquivo', 'foto.jpg'))
    navegar(`/colaboradores/${r.id}`)
  }

  return (
    <Box sx={{ maxWidth: 1100 }}>
      <Cabecalho titulo="Admissão" descricao="A matrícula é gerada automaticamente. O sistema valida CPF, PIS, idade mínima, jornada, salário mínimo proporcional, faixa do cargo e bloqueio de readmissão." />
      {!empresaId && <Alert severity="warning" sx={{ mb: 2 }}>Selecione ou cadastre uma empresa primeiro.</Alert>}
      <Stack spacing={2}>
        <Secao titulo="Foto">
          <Stack direction="row" spacing={2} sx={{ alignItems: 'center' }}>
            <AvatarColaborador nome={v.nome || '?'} src={foto?.previa} tamanho={72} />
            <Box>
              <Stack direction="row" spacing={1}>
                <Button variant="outlined" onClick={() => setEditorFoto(true)}>{foto ? 'Trocar foto' : 'Adicionar foto'}</Button>
                {foto && <Button color="error" onClick={() => setFoto(null)}>Remover</Button>}
              </Stack>
              <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 0.5 }}>Opcional. A foto é recortada em formato quadrado e enviada junto com a admissão.</Typography>
            </Box>
          </Stack>
          <EditorFoto aberto={editorFoto} aoFechar={() => setEditorFoto(false)} aoConfirmar={(blob, previa) => { setFoto({ blob, previa }); setEditorFoto(false) }} />
        </Secao>
        <Secao titulo="Contrato e lotação"><Formulario campos={contrato} valores={v} onChange={setV} /></Secao>
        <Secao titulo="Dados pessoais"><Formulario campos={camposPessoais} valores={v} onChange={setV} /></Secao>
        <Secao titulo="Endereço"><Formulario campos={camposEndereco} valores={v} onChange={setV} /></Secao>
        <Secao titulo="Dados bancários"><Formulario campos={camposBancarios} valores={v} onChange={setV} /></Secao>
        {extras.length > 0 && <Secao titulo="Campos personalizados"><Formulario campos={extras} valores={v} onChange={setV} /></Secao>}
        <Stack direction="row" spacing={1} sx={{ justifyContent: 'flex-end' }}>
          <Button onClick={() => navegar('/colaboradores')}>Cancelar</Button>
          <Button variant="contained" size="large" disabled={!empresaId} onClick={salvar}>Admitir colaborador</Button>
        </Stack>
      </Stack>
    </Box>
  )
}
