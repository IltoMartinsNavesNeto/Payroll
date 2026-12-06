import { Box, Checkbox, FormControlLabel, MenuItem, TextField } from '@mui/material'
import type { Opcao } from '../rotulos'

export type Campo = {
  nome: string
  rotulo: string
  tipo?: 'texto' | 'numero' | 'data' | 'bool' | 'select' | 'textarea' | 'senha'
  opcoes?: Opcao[]
  obrigatorio?: boolean
  ajuda?: string
  /** colunas ocupadas numa grade de 6 (padrão 2 = três campos por linha) */
  largura?: number
  somenteNovo?: boolean
  visivel?: (valores: Record<string, any>) => boolean
  vazio?: string
}

export const ler = (obj: any, caminho: string) => caminho.split('.').reduce((o, k) => (o == null ? undefined : o[k]), obj)

export const gravar = (obj: any, caminho: string, valor: any) => {
  const copia = structuredClone(obj ?? {})
  const partes = caminho.split('.')
  let atual = copia
  partes.slice(0, -1).forEach((p) => {
    atual[p] = atual[p] ?? {}
    atual = atual[p]
  })
  atual[partes[partes.length - 1]] = valor
  return copia
}

export function Formulario({ campos, valores, onChange, edicao }: {
  campos: Campo[]
  valores: Record<string, any>
  onChange: (v: Record<string, any>) => void
  edicao?: boolean
}) {
  return (
    <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(6, 1fr)' }, gap: 2, pt: 1 }}>
      {campos.filter((c) => !c.visivel || c.visivel(valores)).map((c) => {
        const valor = ler(valores, c.nome)
        const span = { gridColumn: { xs: 'span 1', sm: `span ${c.largura ?? 2}` } }
        const desabilitado = edicao && c.somenteNovo
        const mudar = (v: any) => onChange(gravar(valores, c.nome, v))
        if (c.tipo === 'bool') {
          return (
            <Box key={c.nome} sx={span}>
              <FormControlLabel control={<Checkbox checked={!!valor} disabled={desabilitado} onChange={(e) => mudar(e.target.checked)} />} label={c.rotulo} />
            </Box>
          )
        }
        return (
          <TextField
            key={c.nome}
            sx={span}
            size="small"
            label={c.rotulo}
            required={c.obrigatorio}
            disabled={desabilitado}
            helperText={c.ajuda}
            select={c.tipo === 'select'}
            multiline={c.tipo === 'textarea'}
            minRows={c.tipo === 'textarea' ? 2 : undefined}
            type={c.tipo === 'numero' ? 'number' : c.tipo === 'data' ? 'date' : c.tipo === 'senha' ? 'password' : 'text'}
            value={valor == null ? '' : c.tipo === 'select' ? String(valor) : valor}
            onChange={(e) => {
              const v = e.target.value
              mudar(v === '' ? null : c.tipo === 'numero' || (c.tipo === 'select' && /^\d+$/.test(v)) ? Number(v) : v)
            }}
            slotProps={{ inputLabel: { shrink: c.tipo === 'data' || valor != null ? true : undefined } }}
          >
            {c.tipo === 'select' && [
              <MenuItem key="" value="">
                <em>{c.vazio ?? '—'}</em>
              </MenuItem>,
              ...(c.opcoes ?? []).map((o) => (
                <MenuItem key={o.valor} value={o.valor}>
                  {o.rotulo}
                </MenuItem>
              )),
            ]}
          </TextField>
        )
      })}
    </Box>
  )
}

export const camposEndereco: Campo[] = [
  { nome: 'endereco.cep', rotulo: 'CEP', largura: 1 },
  { nome: 'endereco.logradouro', rotulo: 'Logradouro', largura: 3 },
  { nome: 'endereco.numero', rotulo: 'Número', largura: 1 },
  { nome: 'endereco.complemento', rotulo: 'Complemento', largura: 1 },
  { nome: 'endereco.bairro', rotulo: 'Bairro', largura: 2 },
  { nome: 'endereco.cidade', rotulo: 'Cidade', largura: 3 },
  { nome: 'endereco.uf', rotulo: 'UF', largura: 1 },
]
