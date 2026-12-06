import { Box, useTheme } from '@mui/material'

/**
 * Marca do Payroll HCM: um "P" cuja barriga é a cabeça de uma pessoa (verde) e
 * uma seta de crescimento saindo da curva. Desenhada numa grade de 64×64.
 */
export const CORES_MARCA = {
  azul: '#1f4e79',
  azulEscuro: '#163a5c',
  verde: '#2e7d32',
  verdeClaro: '#66bb6a',
}

type Variante = 'cor' | 'branco'

/** Sobre o fundo escuro do modo escuro, a versão colorida vira a versão clara. */
function useVariante(v: Variante): Variante {
  return useTheme().palette.mode === 'dark' ? 'branco' : v
}

export function LogoSimbolo({ tamanho = 40, variante: pedida = 'cor' }: { tamanho?: number; variante?: Variante }) {
  const variante = useVariante(pedida)
  const p = variante === 'branco' ? '#ffffff' : CORES_MARCA.azul
  const destaque = variante === 'branco' ? CORES_MARCA.verdeClaro : CORES_MARCA.verde
  return (
    <svg width={tamanho} height={tamanho} viewBox="0 0 64 64" role="img" aria-label="Payroll HCM">
      <path d="M17 55V13h16a15 15 0 0 1 0 30h-8" fill="none" stroke={p} strokeWidth="9" strokeLinecap="round" strokeLinejoin="round" />
      <circle cx="33" cy="28" r="5" fill={destaque} />
      <path d="M45 18 55 8" stroke={destaque} strokeWidth="5" strokeLinecap="round" />
      <path d="M48 7.5h7.5V15" fill="none" stroke={destaque} strokeWidth="5" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  )
}

/** Ícone de aplicativo: símbolo branco sobre quadrado azul arredondado. */
export function LogoIcone({ tamanho = 40 }: { tamanho?: number }) {
  return (
    <Box sx={{ width: tamanho, height: tamanho, borderRadius: `${tamanho * 0.25}px`, display: 'grid', placeItems: 'center', flexShrink: 0,
      background: `linear-gradient(135deg, ${CORES_MARCA.azul} 0%, ${CORES_MARCA.azulEscuro} 100%)` }}>
      <LogoSimbolo tamanho={tamanho * 0.78} variante="branco" />
    </Box>
  )
}

/** Logo horizontal: símbolo + "Payroll HCM" (+ assinatura opcional). */
export function Logo({ tamanho = 36, variante: pedida = 'cor', assinatura = false, icone = false }: {
  tamanho?: number
  variante?: Variante
  assinatura?: boolean
  icone?: boolean
}) {
  const variante = useVariante(pedida)
  const texto = variante === 'branco' ? '#ffffff' : CORES_MARCA.azul
  return (
    <Box sx={{ display: 'flex', alignItems: 'center', gap: tamanho * 0.3 + 'px', userSelect: 'none' }}>
      {icone ? <LogoIcone tamanho={tamanho} /> : <LogoSimbolo tamanho={tamanho} variante={variante} />}
      <Box sx={{ lineHeight: 1 }}>
        <Box component="span" sx={{ fontSize: tamanho * 0.56, color: texto, letterSpacing: '-0.02em', whiteSpace: 'nowrap' }}>
          <Box component="span" sx={{ fontWeight: 800 }}>Payroll</Box>
          <Box component="span" sx={{ fontWeight: 400, opacity: 0.85, ml: '0.25em' }}>HCM</Box>
        </Box>
        {assinatura && (
          <Box sx={{ fontSize: Math.max(10, tamanho * 0.22), mt: '4px', letterSpacing: '0.16em', fontWeight: 600, color: texto, opacity: 0.6 }}>
            GESTÃO DE PESSOAS
          </Box>
        )}
      </Box>
    </Box>
  )
}
