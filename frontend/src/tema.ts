import { alpha, createTheme, type PaletteMode } from '@mui/material'
import { CORES_MARCA } from './components/Logo'

const fonte = "'Inter Variable', Inter, 'Segoe UI', Roboto, Arial, sans-serif"

/** Tokens de superfície de cada modo. O resto do design system é igual nos dois. */
const TOKENS = {
  light: {
    fundo: '#f4f6f9', papel: '#ffffff', borda: '#e3e8ef', bordaInput: '#d5dce5', linha: '#edf1f6',
    cabecalhoTabela: '#f7f9fc', texto: '#1b2733', textoSec: '#5f6b7a', rotuloMenu: '#8a96a6',
    primaria: CORES_MARCA.azul, primariaClara: '#3a6ea5', primariaEscura: CORES_MARCA.azulEscuro, secundaria: CORES_MARCA.verde,
    barra: 'rgba(255,255,255,0.85)', sutil: '#f7f9fc', codigo: '#eef2f7',
  },
  dark: {
    fundo: '#0e1621', papel: '#151f2c', borda: '#243245', bordaInput: '#2e3f56', linha: '#1e2a3a',
    cabecalhoTabela: '#18232f', texto: '#e6edf5', textoSec: '#9aa8b9', rotuloMenu: '#6f7f93',
    primaria: '#6ea8e0', primariaClara: '#9cc6ee', primariaEscura: '#3f7cb8', secundaria: CORES_MARCA.verdeClaro,
    barra: 'rgba(21,31,44,0.85)', sutil: '#18232f', codigo: '#0b121b',
  },
}

export const tokens = (modo: PaletteMode) => TOKENS[modo]

/** Design system do Payroll HCM: superfícies com borda, tipografia Inter, modos claro e escuro. */
export function criarTema(modo: PaletteMode) {
  const t = TOKENS[modo]
  const escuro = modo === 'dark'
  return createTheme({
    palette: {
      mode: modo,
      primary: { main: t.primaria, dark: t.primariaEscura, light: t.primariaClara, contrastText: escuro ? '#0e1621' : '#fff' },
      secondary: { main: t.secundaria, contrastText: escuro ? '#0e1621' : '#fff' },
      success: { main: escuro ? '#66bb6a' : '#2e7d32' },
      warning: { main: escuro ? '#ffb74d' : '#ed8b00' },
      error: { main: escuro ? '#ef5350' : '#d32f2f' },
      info: { main: escuro ? '#4fc3f7' : '#0277bd' },
      background: { default: t.fundo, paper: t.papel },
      text: { primary: t.texto, secondary: t.textoSec },
      divider: t.borda,
    },
    shape: { borderRadius: 10 },
    typography: {
      fontFamily: fonte,
      h4: { fontWeight: 700, letterSpacing: '-0.02em' },
      h5: { fontWeight: 700, letterSpacing: '-0.015em' },
      h6: { fontWeight: 650 },
      subtitle1: { fontWeight: 600 },
      subtitle2: { fontWeight: 600 },
      button: { textTransform: 'none', fontWeight: 600 },
      overline: { fontWeight: 600, letterSpacing: '0.08em' },
    },
    components: {
      MuiCssBaseline: {
        styleOverrides: {
          body: { WebkitFontSmoothing: 'antialiased', colorScheme: modo },
          '::selection': { background: alpha(t.primaria, 0.25) },
        },
      },
      MuiButton: {
        defaultProps: { disableElevation: true },
        styleOverrides: { root: { borderRadius: 8, paddingInline: 16 }, sizeSmall: { paddingInline: 10 } },
      },
      MuiPaper: {
        defaultProps: { elevation: 0 },
        styleOverrides: { root: { backgroundImage: 'none' }, outlined: { borderColor: t.borda } },
      },
      MuiCard: { defaultProps: { variant: 'outlined' }, styleOverrides: { root: { borderColor: t.borda } } },
      MuiAppBar: { defaultProps: { elevation: 0, color: 'inherit' } },
      MuiDrawer: { styleOverrides: { paper: { backgroundColor: t.papel, borderColor: t.borda } } },
      MuiMenu: { styleOverrides: { paper: { border: `1px solid ${t.borda}`, boxShadow: '0 10px 30px rgba(0,0,0,0.12)' } } },
      MuiTextField: { defaultProps: { size: 'small' } },
      MuiOutlinedInput: {
        styleOverrides: {
          root: { backgroundColor: escuro ? t.fundo : '#fff', '& .MuiOutlinedInput-notchedOutline': { borderColor: t.bordaInput } },
        },
      },
      MuiTableHead: {
        styleOverrides: {
          root: {
            '& .MuiTableCell-head': {
              backgroundColor: t.cabecalhoTabela, color: t.textoSec, fontSize: 12, fontWeight: 600,
              textTransform: 'uppercase', letterSpacing: '0.04em', borderBottomColor: t.borda,
            },
          },
        },
      },
      MuiTableCell: { styleOverrides: { root: { borderBottomColor: t.linha } } },
      MuiTableRow: { styleOverrides: { root: { '&:last-child td': { borderBottom: 0 } } } },
      MuiChip: { styleOverrides: { root: { fontWeight: 500 }, sizeSmall: { height: 22 } } },
      MuiTab: { styleOverrides: { root: { textTransform: 'none', fontWeight: 600, minHeight: 44 } } },
      MuiTabs: { styleOverrides: { root: { minHeight: 44 } } },
      MuiDialog: { styleOverrides: { paper: { borderRadius: 14, border: escuro ? `1px solid ${t.borda}` : undefined } } },
      MuiDialogTitle: { styleOverrides: { root: { fontWeight: 700 } } },
      MuiTooltip: { defaultProps: { arrow: true } },
      MuiAlert: { styleOverrides: { root: { borderRadius: 10 } } },
      MuiListSubheader: {
        styleOverrides: { root: { fontSize: 11, fontWeight: 700, letterSpacing: '0.08em', textTransform: 'uppercase', lineHeight: '32px', color: t.rotuloMenu } },
      },
    },
  })
}
