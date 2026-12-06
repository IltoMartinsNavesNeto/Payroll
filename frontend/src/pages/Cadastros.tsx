import { Chip } from '@mui/material'
import { fmt } from '../api'
import { useApp } from '../contexto'
import { CrudPage, chipStatus } from '../components/CrudPage'
import { camposEndereco } from '../components/Formulario'
import { useOpcoes } from '../components/opcoes'
import { ENTIDADES, PAPEIS, TIPOS_CAMPO, rotulo } from '../rotulos'

const simNao = (v: boolean) => (v ? 'Sim' : 'Não')

export function Filiais() {
  return (
    <CrudPage
      titulo="Filiais"
      descricao="Estabelecimentos da empresa. O CNPJ deve ter a mesma raiz (8 primeiros dígitos) da empresa. A matriz é criada com a empresa e não pode ser inativada."
      url="/api/filiais"
      porEmpresa
      colunas={[
        { campo: 'nome', rotulo: 'Nome' },
        { campo: 'cnpj', rotulo: 'CNPJ', formato: fmt.cnpj },
        { campo: 'matriz', rotulo: 'Tipo', formato: (v) => (v ? <Chip size="small" color="primary" label="Matriz" /> : 'Filial') },
        { campo: 'endereco.cidade', rotulo: 'Cidade', formato: (v, l) => (v ? `${v}/${l.endereco?.uf ?? ''}` : '') },
        { campo: 'status', rotulo: 'Status', formato: chipStatus },
      ]}
      campos={[
        { nome: 'nome', rotulo: 'Nome', obrigatorio: true, largura: 3 },
        { nome: 'cnpj', rotulo: 'CNPJ', obrigatorio: true, somenteNovo: true },
        { nome: 'inscricaoEstadual', rotulo: 'Inscrição estadual', largura: 1 },
        { nome: 'email', rotulo: 'E-mail', largura: 3 },
        { nome: 'telefone', rotulo: 'Telefone', largura: 3 },
        ...camposEndereco,
      ]}
      novo={() => ({ endereco: {} })}
      paraForm={(l) => ({ ...l, endereco: l.endereco ?? {} })}
      statusUrl={(l, s) => `/api/filiais/${l.id}/status/${s}`}
    />
  )
}

export function Departamentos() {
  const { empresaId } = useApp()
  const filiais = useOpcoes('filiais', empresaId)
  const departamentos = useOpcoes('departamentos', empresaId)
  const colaboradores = useOpcoes('colaboradores', empresaId)
  return (
    <CrudPage
      titulo="Departamentos"
      descricao="Estrutura organizacional com hierarquia (departamento superior), centro de custo e responsável."
      url="/api/departamentos"
      porEmpresa
      colunas={[
        { campo: 'codigo', rotulo: 'Código' },
        { campo: 'nome', rotulo: 'Nome' },
        { campo: 'departamentoPaiNome', rotulo: 'Superior' },
        { campo: 'filialNome', rotulo: 'Filial' },
        { campo: 'centroCusto', rotulo: 'Centro de custo' },
        { campo: 'responsavelNome', rotulo: 'Responsável' },
        { campo: 'status', rotulo: 'Status', formato: chipStatus },
      ]}
      campos={[
        { nome: 'nome', rotulo: 'Nome', obrigatorio: true, largura: 4 },
        { nome: 'codigo', rotulo: 'Código' },
        { nome: 'departamentoPaiId', rotulo: 'Departamento superior', tipo: 'select', opcoes: departamentos, vazio: 'Nenhum (raiz)' },
        { nome: 'filialId', rotulo: 'Filial', tipo: 'select', opcoes: filiais, vazio: 'Todas' },
        { nome: 'centroCusto', rotulo: 'Centro de custo' },
        { nome: 'responsavelId', rotulo: 'Responsável', tipo: 'select', opcoes: colaboradores, largura: 6 },
      ]}
      statusUrl={(l, s) => `/api/departamentos/${l.id}/status/${s}`}
    />
  )
}

export function Cargos() {
  const { empresaId } = useApp()
  const departamentos = useOpcoes('departamentos', empresaId)
  return (
    <CrudPage
      titulo="Cargos"
      descricao="Cargos com CBO e faixa salarial. A faixa é validada na admissão, promoção e reajuste (se o parâmetro estiver ligado)."
      url="/api/cargos"
      porEmpresa
      colunas={[
        { campo: 'nome', rotulo: 'Cargo' },
        { campo: 'cbo', rotulo: 'CBO' },
        { campo: 'departamentoNome', rotulo: 'Departamento' },
        { campo: 'salarioMinimo', rotulo: 'Piso', formato: fmt.moeda },
        { campo: 'salarioMaximo', rotulo: 'Teto', formato: fmt.moeda },
        { campo: 'comissionado', rotulo: 'Comissionado', formato: simNao },
        { campo: 'status', rotulo: 'Status', formato: chipStatus },
      ]}
      campos={[
        { nome: 'nome', rotulo: 'Nome', obrigatorio: true, largura: 3 },
        { nome: 'cbo', rotulo: 'CBO', ajuda: '6 dígitos (ex.: 2521-05)', largura: 1 },
        { nome: 'departamentoId', rotulo: 'Departamento', tipo: 'select', opcoes: departamentos, vazio: 'Qualquer' },
        { nome: 'salarioMinimo', rotulo: 'Salário mínimo da faixa', tipo: 'numero' },
        { nome: 'salarioMaximo', rotulo: 'Salário máximo da faixa', tipo: 'numero' },
        { nome: 'comissionado', rotulo: 'Comissionado', tipo: 'bool' },
        { nome: 'descricao', rotulo: 'Descrição / atribuições', tipo: 'textarea', largura: 6 },
      ]}
      statusUrl={(l, s) => `/api/cargos/${l.id}/status/${s}`}
    />
  )
}

export function Feriados() {
  return (
    <CrudPage
      titulo="Feriados"
      descricao="Feriados nacionais fixos já vêm cadastrados (globais). Cadastre os móveis (Carnaval, Sexta-feira Santa, Corpus Christi) e os estaduais/municipais de cada ano. São usados na regra de início de férias."
      url="/api/feriados"
      porEmpresa
      excluir
      colunas={[
        { campo: 'data', rotulo: 'Data', formato: fmt.data },
        { campo: 'descricao', rotulo: 'Descrição' },
        { campo: 'recorrente', rotulo: 'Repete todo ano', formato: simNao },
        { campo: 'empresaId', rotulo: 'Abrangência', formato: (v) => (v ? 'Empresa' : 'Nacional') },
      ]}
      campos={[
        { nome: 'data', rotulo: 'Data', tipo: 'data', obrigatorio: true },
        { nome: 'descricao', rotulo: 'Descrição', obrigatorio: true, largura: 3 },
        { nome: 'recorrente', rotulo: 'Repete todo ano', tipo: 'bool', largura: 1 },
      ]}
    />
  )
}

export function Usuarios() {
  const { empresaId, pode } = useApp()
  const empresas = useOpcoes('empresas')
  const colaboradores = useOpcoes('colaboradores', empresaId)
  return (
    <CrudPage
      titulo="Usuários"
      descricao="ADMIN vê todas as empresas; RH opera a própria empresa; GESTOR consulta e usa botões liberados; COLABORADOR vê apenas notificações e tarefas."
      url="/api/usuarios"
      colunas={[
        { campo: 'nome', rotulo: 'Nome' },
        { campo: 'email', rotulo: 'E-mail' },
        { campo: 'papel', rotulo: 'Papel', formato: (v) => rotulo(PAPEIS, v) },
        { campo: 'ativo', rotulo: 'Ativo', formato: (v) => <Chip size="small" label={v ? 'Ativo' : 'Inativo'} color={v ? 'success' : 'default'} /> },
        { campo: 'ultimoAcesso', rotulo: 'Último acesso', formato: fmt.dataHora },
      ]}
      campos={(v) => [
        { nome: 'nome', rotulo: 'Nome', obrigatorio: true, largura: 3 },
        { nome: 'email', rotulo: 'E-mail', obrigatorio: true, largura: 3 },
        { nome: 'papel', rotulo: 'Papel', tipo: 'select', obrigatorio: true, opcoes: pode('ADMIN') ? PAPEIS : PAPEIS.filter((p) => p.valor !== 'ADMIN') },
        { nome: 'empresaId', rotulo: 'Empresa', tipo: 'select', opcoes: empresas, visivel: () => pode('ADMIN') && v.papel !== 'ADMIN' },
        { nome: 'colaboradorId', rotulo: 'Colaborador vinculado', tipo: 'select', opcoes: colaboradores, ajuda: 'Necessário para gestores receberem avisos da equipe' },
        { nome: 'senha', rotulo: 'Senha', tipo: 'senha', ajuda: 'Mín. 8 caracteres. Em edição, deixe vazio para manter.' },
        { nome: 'ativo', rotulo: 'Ativo', tipo: 'bool' },
      ]}
      novo={() => ({ papel: 'RH', ativo: true })}
      paraForm={(l) => ({ ...l, senha: null })}
    />
  )
}

export function Campos() {
  return (
    <CrudPage
      titulo="Campos personalizados"
      descricao="Campos extras que aparecem na ficha do colaborador. Podem ser usados em condições e ações de automação como extras.<chave>."
      url="/api/campos-personalizados"
      porEmpresa
      excluir
      colunas={[
        { campo: 'ordem', rotulo: '#' },
        { campo: 'rotulo', rotulo: 'Rótulo' },
        { campo: 'chave', rotulo: 'Chave' },
        { campo: 'entidade', rotulo: 'Entidade', formato: (v) => rotulo(ENTIDADES, v) },
        { campo: 'tipo', rotulo: 'Tipo', formato: (v) => rotulo(TIPOS_CAMPO, v) },
        { campo: 'obrigatorio', rotulo: 'Obrigatório', formato: simNao },
        { campo: 'ativo', rotulo: 'Ativo', formato: simNao },
      ]}
      campos={(v) => [
        { nome: 'rotulo', rotulo: 'Rótulo', obrigatorio: true, largura: 3 },
        { nome: 'chave', rotulo: 'Chave técnica', obrigatorio: true, somenteNovo: true, ajuda: 'letras, números e _ (ex.: tamanhoUniforme)', largura: 3 },
        { nome: 'entidade', rotulo: 'Entidade', tipo: 'select', opcoes: ENTIDADES.filter((e) => e.valor === 'COLABORADOR') },
        { nome: 'tipo', rotulo: 'Tipo', tipo: 'select', opcoes: TIPOS_CAMPO, obrigatorio: true },
        { nome: 'ordem', rotulo: 'Ordem', tipo: 'numero' },
        { nome: 'opcoes', rotulo: 'Opções (separadas por vírgula)', largura: 6, visivel: () => v.tipo === 'LISTA' },
        { nome: 'obrigatorio', rotulo: 'Obrigatório', tipo: 'bool' },
        { nome: 'ativo', rotulo: 'Ativo', tipo: 'bool' },
      ]}
      novo={() => ({ entidade: 'COLABORADOR', tipo: 'TEXTO', ativo: true, ordem: 0 })}
    />
  )
}
