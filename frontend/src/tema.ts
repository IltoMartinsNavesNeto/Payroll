import { alpha, createTheme } from '@mui/material'
import { CORES_MARCA } from './components/Logo'

const borda = '#e3e8ef'
const fonte = "'Inter Variable', Inter, 'Segoe UI', Roboto, Arial, sans-serif"

/** Design system do Payroll HCM: base clara, superfícies com borda, tipografia Inter. */
export const tema = createTheme({
  palette: {
    primary: { main: CORES_MARCA.azul, dark: CORES_MARCA.azulEscuro, light: '#3a6ea5', contrastText: '#fff' },
    secondary: { main: CORES_MARCA.verde },
    success: { main: '#2e7d32' },
    warning: { main: '#ed8b00' },
    error: { main: '#d32f2f' },
    info: { main: '#0277bd' },
    background: { default: '#f4f6f9', paper: '#ffffff' },
    text: { primary: '#1b2733', secondary: '#5f6b7a' },
    divider: borda,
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
        body: { WebkitFontSmoothing: 'antialiased' },
        '::selection': { background: alpha(CORES_MARCA.azul, 0.18) },
      },
    },
    MuiButton: {
      defaultProps: { disableElevation: true },
      styleOverrides: { root: { borderRadius: 8, paddingInline: 16 }, sizeSmall: { paddingInline: 10 } },
    },
    MuiPaper: {
      defaultProps: { elevation: 0 },
      styleOverrides: { root: { backgroundImage: 'none' }, outlined: { borderColor: borda } },
    },
    MuiCard: { defaultProps: { variant: 'outlined' }, styleOverrides: { root: { borderColor: borda } } },
    MuiAppBar: { defaultProps: { elevation: 0, color: 'inherit' } },
    MuiTextField: { defaultProps: { size: 'small' } },
    MuiOutlinedInput: {
      styleOverrides: {
        root: { backgroundColor: '#fff', '& .MuiOutlinedInput-notchedOutline': { borderColor: '#d5dce5' } },
      },
    },
    MuiTableHead: {
      styleOverrides: {
        root: {
          '& .MuiTableCell-head': {
            backgroundColor: '#f7f9fc', color: '#5f6b7a', fontSize: 12, fontWeight: 600,
            textTransform: 'uppercase', letterSpacing: '0.04em', borderBottomColor: borda,
          },
        },
      },
    },
    MuiTableCell: { styleOverrides: { root: { borderBottomColor: '#edf1f6' } } },
    MuiTableRow: { styleOverrides: { root: { '&:last-child td': { borderBottom: 0 } } } },
    MuiChip: { styleOverrides: { root: { fontWeight: 500 }, sizeSmall: { height: 22 } } },
    MuiTab: { styleOverrides: { root: { textTransform: 'none', fontWeight: 600, minHeight: 44 } } },
    MuiTabs: { styleOverrides: { root: { minHeight: 44 } } },
    MuiDialog: { styleOverrides: { paper: { borderRadius: 14 } } },
    MuiDialogTitle: { styleOverrides: { root: { fontWeight: 700 } } },
    MuiTooltip: { defaultProps: { arrow: true } },
    MuiAlert: { styleOverrides: { root: { borderRadius: 10 } } },
    MuiListSubheader: {
      styleOverrides: { root: { fontSize: 11, fontWeight: 700, letterSpacing: '0.08em', textTransform: 'uppercase', lineHeight: '32px', color: '#8a96a6' } },
    },
  },
})
