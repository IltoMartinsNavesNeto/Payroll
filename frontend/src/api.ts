// Cliente HTTP: injeta o token JWT e transforma erros (ProblemDetail) em mensagens legíveis.
const CHAVE = 'payroll.token'

export class ErroApi extends Error {
  constructor(public status: number, mensagem: string) {
    super(mensagem)
  }
}

export const token = {
  get: () => localStorage.getItem(CHAVE),
  set: (t: string | null) => (t ? localStorage.setItem(CHAVE, t) : localStorage.removeItem(CHAVE)),
}

async function chamar<T>(metodo: string, url: string, corpo?: unknown): Promise<T> {
  const multipart = corpo instanceof FormData
  const headers: Record<string, string> = multipart ? {} : { 'Content-Type': 'application/json' }
  const t = token.get()
  if (t) headers.Authorization = `Bearer ${t}`
  const r = await fetch(url, { method: metodo, headers, body: corpo === undefined ? undefined : multipart ? corpo : JSON.stringify(corpo) })
  if (r.status === 401 && !url.endsWith('/login')) {
    token.set(null)
    window.location.href = '/login'
  }
  const texto = await r.text()
  const dados = texto ? JSON.parse(texto) : null
  if (!r.ok) {
    const msg = dados?.detail || dados?.message || `Erro ${r.status}`
    throw new ErroApi(r.status, msg)
  }
  return dados as T
}

export const api = {
  get: <T = any>(url: string) => chamar<T>('GET', url),
  post: <T = any>(url: string, corpo?: unknown) => chamar<T>('POST', url, corpo ?? {}),
  put: <T = any>(url: string, corpo: unknown) => chamar<T>('PUT', url, corpo),
  patch: <T = any>(url: string, corpo?: unknown) => chamar<T>('PATCH', url, corpo ?? {}),
  del: <T = any>(url: string) => chamar<T>('DELETE', url),
  /** Envia um arquivo como multipart/form-data. */
  enviarArquivo: <T = any>(url: string, arquivo: Blob, campo = 'arquivo', nome = 'arquivo') => {
    const form = new FormData()
    form.append(campo, arquivo, nome)
    return chamar<T>('PUT', url, form)
  },
  /** Baixa um binário autenticado (ex.: foto) e devolve o Blob. */
  blob: async (url: string) => {
    const t = token.get()
    const r = await fetch(url, { headers: t ? { Authorization: `Bearer ${t}` } : {} })
    if (!r.ok) throw new ErroApi(r.status, `Erro ${r.status}`)
    return r.blob()
  },
}

export const qs = (params: Record<string, unknown>) => {
  const p = Object.entries(params).filter(([, v]) => v !== undefined && v !== null && v !== '')
  return p.length ? '?' + p.map(([k, v]) => `${k}=${encodeURIComponent(String(v))}`).join('&') : ''
}

export const fmt = {
  data: (v?: string | null) => (v ? v.substring(0, 10).split('-').reverse().join('/') : ''),
  dataHora: (v?: string | null) => (v ? new Date(v).toLocaleString('pt-BR') : ''),
  moeda: (v?: number | null) => (v == null ? '' : v.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })),
  cpf: (v?: string | null) => (v && v.length === 11 ? v.replace(/(\d{3})(\d{3})(\d{3})(\d{2})/, '$1.$2.$3-$4') : v || ''),
  cnpj: (v?: string | null) =>
    v && v.length === 14 ? v.replace(/(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})/, '$1.$2.$3/$4-$5') : v || '',
}

export const hoje = () => new Date().toISOString().substring(0, 10)
