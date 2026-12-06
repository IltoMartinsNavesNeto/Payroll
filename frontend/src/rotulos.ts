// Listas de valores (enums do backend) com rótulos em português.
export type Opcao = { valor: string; rotulo: string }
const op = (o: Record<string, string>): Opcao[] => Object.entries(o).map(([valor, rotulo]) => ({ valor, rotulo }))

export const REGIMES = op({ MEI: 'MEI', SIMPLES_NACIONAL: 'Simples Nacional', LUCRO_PRESUMIDO: 'Lucro Presumido', LUCRO_REAL: 'Lucro Real', IMUNE_ISENTA: 'Imune/Isenta' })
export const PAPEIS = op({ ADMIN: 'Administrador', RH: 'RH', GESTOR: 'Gestor', COLABORADOR: 'Colaborador' })
export const SITUACOES = op({ ATIVO: 'Ativo', FERIAS: 'Férias', AFASTADO: 'Afastado', DESLIGADO: 'Desligado' })
export const TIPOS_COLABORADOR = op({ EMPREGADO: 'Empregado', PARCEIRO: 'Parceiro', TERCEIRO: 'Terceiro', OUTRO: 'Outro' })
export const TIPOS_CONTRATO = op({
  CLT_INDETERMINADO: 'CLT - prazo indeterminado', CLT_DETERMINADO: 'CLT - prazo determinado', CLT_INTERMITENTE: 'CLT - intermitente',
  APRENDIZ: 'Aprendiz', ESTAGIO: 'Estágio', TEMPORARIO: 'Temporário', PJ: 'PJ', AUTONOMO: 'Autônomo',
})
export const SEXOS = op({ MASCULINO: 'Masculino', FEMININO: 'Feminino', OUTRO: 'Outro', NAO_INFORMADO: 'Não informado' })
export const ESTADOS_CIVIS = op({ SOLTEIRO: 'Solteiro(a)', CASADO: 'Casado(a)', UNIAO_ESTAVEL: 'União estável', DIVORCIADO: 'Divorciado(a)', SEPARADO: 'Separado(a)', VIUVO: 'Viúvo(a)' })
export const MOTIVOS_SALARIO = op({
  REAJUSTE: 'Reajuste', DISSIDIO: 'Dissídio', MERITO: 'Mérito', PROMOCAO: 'Promoção', AUMENTO_PRODUTIVIDADE: 'Produtividade',
  MUDANCA_FUNCAO: 'Mudança de função', RESULTADO: 'Resultado', CORRECAO: 'Correção', OUTRO: 'Outro',
})
export const TIPOS_AFASTAMENTO = op({
  DOENCA: 'Doença', ACIDENTE_TRABALHO: 'Acidente de trabalho', LICENCA_MATERNIDADE: 'Licença-maternidade',
  LICENCA_PATERNIDADE: 'Licença-paternidade', SERVICO_MILITAR: 'Serviço militar', LICENCA_NAO_REMUNERADA: 'Licença não remunerada', OUTRO: 'Outro',
})
export const MOTIVOS_DESLIGAMENTO = op({
  SEM_JUSTA_CAUSA: 'Dispensa sem justa causa', JUSTA_CAUSA: 'Justa causa', PEDIDO_DEMISSAO: 'Pedido de demissão',
  ACORDO_MUTUO: 'Acordo (art. 484-A)', TERMINO_CONTRATO: 'Término de contrato', TERMINO_EXPERIENCIA: 'Término de experiência',
  RESCISAO_INDIRETA: 'Rescisão indireta', FALECIMENTO: 'Falecimento', APOSENTADORIA: 'Aposentadoria', OUTRO: 'Outro',
})
export const AVISOS = op({ TRABALHADO: 'Trabalhado', INDENIZADO: 'Indenizado', DISPENSADO: 'Dispensado', NAO_APLICAVEL: 'Não se aplica' })
export const PARENTESCOS = op({ FILHO: 'Filho(a)', ENTEADO: 'Enteado(a)', CONJUGE: 'Cônjuge', COMPANHEIRO: 'Companheiro(a)', PAI: 'Pai', MAE: 'Mãe', OUTRO: 'Outro' })
export const TIPOS_CAMPO = op({ TEXTO: 'Texto', NUMERO: 'Número', DATA: 'Data', BOOLEANO: 'Sim/Não', LISTA: 'Lista de opções' })
export const ENTIDADES = op({ COLABORADOR: 'Colaborador', EMPRESA: 'Empresa', FILIAL: 'Filial', DEPARTAMENTO: 'Departamento', CARGO: 'Cargo' })
export const MOMENTOS = op({ ANTES: 'Antes de gravar (pode bloquear)', DEPOIS: 'Depois de gravar' })

export const rotulo = (lista: Opcao[], valor?: string | null) => lista.find((o) => o.valor === valor)?.rotulo ?? valor ?? ''

export const corSituacao = (s?: string): 'success' | 'info' | 'warning' | 'default' =>
  s === 'ATIVO' ? 'success' : s === 'FERIAS' ? 'info' : s === 'AFASTADO' ? 'warning' : 'default'
