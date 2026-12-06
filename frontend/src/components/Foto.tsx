import { useEffect, useRef, useState } from 'react'
import {
  Alert, Avatar, Box, Button, Dialog, DialogActions, DialogContent, DialogTitle, IconButton, Slider, Stack, Tooltip, Typography,
} from '@mui/material'
import PhotoCameraIcon from '@mui/icons-material/PhotoCameraOutlined'
import ZoomInIcon from '@mui/icons-material/ZoomIn'
import ZoomOutIcon from '@mui/icons-material/ZoomOut'
import UploadIcon from '@mui/icons-material/FileUploadOutlined'
import DeleteIcon from '@mui/icons-material/DeleteOutlined'
import { api } from '../api'
import { useAcao } from '../contexto'

const iniciais = (nome?: string) => (nome ?? '?').split(' ').filter(Boolean).slice(0, 2).map((p) => p[0]).join('').toUpperCase()

/** Cor estável por nome, para o avatar sem foto. */
const corDoNome = (nome = '') => {
  const cores = ['#1f4e79', '#2e7d32', '#6a1b9a', '#c62828', '#00838f', '#ef6c00', '#4527a0', '#558b2f']
  let h = 0
  for (const c of nome) h = (h * 31 + c.charCodeAt(0)) >>> 0
  return cores[h % cores.length]
}

// Cache de object URLs por colaborador+versão: a lista e a ficha não baixam a mesma foto duas vezes.
const cache = new Map<string, Promise<string>>()

export function useFotoUrl(id?: number | string | null, versao?: number | null) {
  const [url, setUrl] = useState<string | null>(null)
  useEffect(() => {
    setUrl(null)
    if (!id || !versao) return
    const chave = `${id}:${versao}`
    if (!cache.has(chave)) {
      cache.set(chave, api.blob(`/api/colaboradores/${id}/foto?v=${versao}`).then((b) => URL.createObjectURL(b)))
    }
    let vivo = true
    cache.get(chave)!.then((u) => vivo && setUrl(u)).catch(() => cache.delete(chave))
    return () => { vivo = false }
  }, [id, versao])
  return url
}

/** Avatar do colaborador: foto quando houver, senão iniciais numa cor estável. */
export function AvatarColaborador({ id, nome, versao, tamanho = 36, src }: {
  id?: number | string | null
  nome?: string
  versao?: number | null
  tamanho?: number
  src?: string | null
}) {
  const url = useFotoUrl(src ? null : id, versao)
  const imagem = src ?? url
  return (
    <Avatar src={imagem ?? undefined} alt={nome} sx={{ width: tamanho, height: tamanho, fontSize: tamanho * 0.38, fontWeight: 700, bgcolor: imagem ? 'transparent' : corDoNome(nome), color: '#fff' }}>
      {iniciais(nome)}
    </Avatar>
  )
}

const PREVIA = 280
const SAIDA = 512

/** Diálogo para escolher, enquadrar (arrastar + zoom) e recortar a foto em 512×512 JPEG. */
export function EditorFoto({ aberto, temFoto, aoFechar, aoConfirmar, aoRemover }: {
  aberto: boolean
  temFoto?: boolean
  aoFechar: () => void
  aoConfirmar: (foto: Blob, previa: string) => Promise<void> | void
  aoRemover?: () => Promise<void> | void
}) {
  const entrada = useRef<HTMLInputElement>(null)
  const tela = useRef<HTMLCanvasElement>(null)
  const [img, setImg] = useState<HTMLImageElement | null>(null)
  const [zoom, setZoom] = useState(1)
  const [desloc, setDesloc] = useState({ x: 0, y: 0 })
  const [erro, setErro] = useState('')
  const [salvando, setSalvando] = useState(false)
  const arraste = useRef<{ x: number; y: number; ox: number; oy: number } | null>(null)

  useEffect(() => {
    if (!aberto) { setImg(null); setErro(''); setZoom(1); setDesloc({ x: 0, y: 0 }) }
  }, [aberto])

  const medidas = (lado: number, z = zoom) => {
    if (!img) return { w: 0, h: 0, maxX: 0, maxY: 0 }
    const escala = Math.max(lado / img.width, lado / img.height) * z
    const w = img.width * escala, h = img.height * escala
    return { w, h, maxX: (w - lado) / 2, maxY: (h - lado) / 2 }
  }
  const limitar = (d: { x: number; y: number }, z = zoom) => {
    const { maxX, maxY } = medidas(PREVIA, z)
    return { x: Math.max(-maxX, Math.min(maxX, d.x)), y: Math.max(-maxY, Math.min(maxY, d.y)) }
  }

  const desenhar = (canvas: HTMLCanvasElement, lado: number) => {
    const ctx = canvas.getContext('2d')!
    const { w, h } = medidas(lado)
    const f = lado / PREVIA
    ctx.fillStyle = '#ffffff'
    ctx.fillRect(0, 0, lado, lado)
    ctx.imageSmoothingQuality = 'high'
    ctx.drawImage(img!, (lado - w) / 2 + desloc.x * f, (lado - h) / 2 + desloc.y * f, w, h)
  }

  useEffect(() => {
    if (img && tela.current) desenhar(tela.current, PREVIA)
  })

  const escolher = (arquivo?: File) => {
    setErro('')
    if (!arquivo) return
    if (!/^image\/(jpeg|png|webp)$/.test(arquivo.type)) return setErro('Use uma imagem JPG, PNG ou WebP.')
    if (arquivo.size > 15 * 1024 * 1024) return setErro('Imagem grande demais (máximo 15 MB antes do recorte).')
    const url = URL.createObjectURL(arquivo)
    const i = new Image()
    i.onload = () => { setImg(i); setZoom(1); setDesloc({ x: 0, y: 0 }) }
    i.onerror = () => setErro('Não foi possível ler esta imagem.')
    i.src = url
  }

  const confirmar = async () => {
    const c = document.createElement('canvas')
    c.width = c.height = SAIDA
    desenhar(c, SAIDA)
    const blob = await new Promise<Blob | null>((r) => c.toBlob(r, 'image/jpeg', 0.88))
    if (!blob) return setErro('Falha ao gerar a imagem.')
    setSalvando(true)
    try {
      await aoConfirmar(blob, c.toDataURL('image/jpeg', 0.88))
    } finally {
      setSalvando(false)
    }
  }

  return (
    <Dialog open={aberto} onClose={aoFechar} maxWidth="xs" fullWidth>
      <DialogTitle>Foto do colaborador</DialogTitle>
      <DialogContent>
        <input ref={entrada} type="file" accept="image/jpeg,image/png,image/webp" hidden onChange={(e) => { escolher(e.target.files?.[0]); e.target.value = '' }} />
        {erro && <Alert severity="error" sx={{ mb: 2 }}>{erro}</Alert>}
        {!img ? (
          <Box onClick={() => entrada.current?.click()}
            onDragOver={(e) => e.preventDefault()}
            onDrop={(e) => { e.preventDefault(); escolher(e.dataTransfer.files?.[0]) }}
            sx={{ border: 2, borderStyle: 'dashed', borderColor: 'divider', borderRadius: 3, p: 4, textAlign: 'center', cursor: 'pointer', '&:hover': { borderColor: 'primary.main', bgcolor: 'action.hover' } }}>
            <UploadIcon sx={{ fontSize: 40, color: 'primary.main' }} />
            <Typography sx={{ fontWeight: 600, mt: 1 }}>Clique ou arraste uma imagem</Typography>
            <Typography variant="body2" color="text.secondary">JPG, PNG ou WebP. Você ajusta o enquadramento em seguida.</Typography>
          </Box>
        ) : (
          <Stack spacing={2} sx={{ alignItems: 'center' }}>
            <Box sx={{ position: 'relative', width: PREVIA, height: PREVIA, borderRadius: 2, overflow: 'hidden', cursor: 'grab', touchAction: 'none', '&:active': { cursor: 'grabbing' } }}
              onPointerDown={(e) => { (e.target as HTMLElement).setPointerCapture(e.pointerId); arraste.current = { x: e.clientX, y: e.clientY, ox: desloc.x, oy: desloc.y } }}
              onPointerMove={(e) => { const a = arraste.current; if (a) setDesloc(limitar({ x: a.ox + e.clientX - a.x, y: a.oy + e.clientY - a.y })) }}
              onPointerUp={() => { arraste.current = null }}>
              <canvas ref={tela} width={PREVIA} height={PREVIA} style={{ display: 'block' }} />
              {/* máscara circular: mostra como o avatar vai ficar */}
              <Box sx={{ position: 'absolute', inset: 0, borderRadius: '50%', boxShadow: '0 0 0 400px rgba(0,0,0,0.45)', pointerEvents: 'none' }} />
            </Box>
            <Typography variant="caption" color="text.secondary">Arraste para enquadrar o rosto.</Typography>
            <Stack direction="row" spacing={1.5} sx={{ alignItems: 'center', width: '100%' }}>
              <ZoomOutIcon color="action" />
              <Slider value={zoom} min={1} max={3} step={0.01} aria-label="Zoom" onChange={(_, v) => { const z = v as number; setZoom(z); setDesloc((d) => limitar(d, z)) }} />
              <ZoomInIcon color="action" />
            </Stack>
            <Button size="small" onClick={() => entrada.current?.click()}>Escolher outra imagem</Button>
          </Stack>
        )}
      </DialogContent>
      <DialogActions sx={{ justifyContent: 'space-between' }}>
        <Box>
          {temFoto && aoRemover && !img && (
            <Button color="error" startIcon={<DeleteIcon />} onClick={async () => { await aoRemover() }}>Remover foto</Button>
          )}
        </Box>
        <Box>
          <Button onClick={aoFechar}>Cancelar</Button>
          <Button variant="contained" disabled={!img || salvando} onClick={confirmar}>{salvando ? 'Salvando…' : 'Usar esta foto'}</Button>
        </Box>
      </DialogActions>
    </Dialog>
  )
}

/** Avatar grande com botão de câmera, que envia/remove a foto direto na API. */
export function FotoEditavel({ id, nome, versao, tamanho = 88, podeEditar, aoMudar }: {
  id: number | string
  nome?: string
  versao?: number | null
  tamanho?: number
  podeEditar: boolean
  aoMudar: () => void
}) {
  const acao = useAcao()
  const [aberto, setAberto] = useState(false)
  return (
    <Box sx={{ position: 'relative', width: tamanho, height: tamanho, flexShrink: 0 }}>
      <AvatarColaborador id={id} nome={nome} versao={versao} tamanho={tamanho} />
      {podeEditar && (
        <Tooltip title={versao ? 'Trocar foto' : 'Adicionar foto'}>
          <IconButton size="small" onClick={() => setAberto(true)} aria-label="Alterar foto"
            sx={{ position: 'absolute', right: -4, bottom: -4, bgcolor: 'primary.main', color: 'primary.contrastText', border: 3, borderColor: 'background.paper', '&:hover': { bgcolor: 'primary.dark' } }}>
            <PhotoCameraIcon sx={{ fontSize: 18 }} />
          </IconButton>
        </Tooltip>
      )}
      <EditorFoto aberto={aberto} temFoto={!!versao} aoFechar={() => setAberto(false)}
        aoConfirmar={async (foto) => {
          if (await acao(() => api.enviarArquivo(`/api/colaboradores/${id}/foto`, foto, 'arquivo', 'foto.jpg'), 'Foto atualizada.') !== undefined) {
            setAberto(false)
            aoMudar()
          }
        }}
        aoRemover={async () => {
          if (!confirm('Remover a foto deste colaborador?')) return
          if (await acao(() => api.del(`/api/colaboradores/${id}/foto`), 'Foto removida.') !== undefined) {
            setAberto(false)
            aoMudar()
          }
        }} />
    </Box>
  )
}
