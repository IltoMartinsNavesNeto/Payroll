package br.com.payroll.colaborador;

import br.com.payroll.common.Documentos;
import br.com.payroll.common.RegraNegocioException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RegrasTrabalhistasTest {

    @Test
    void avisoPrevioProporcional() {
        LocalDate adm = LocalDate.of(2020, 3, 10);
        assertEquals(30, RegrasTrabalhistas.diasAvisoPrevio(adm, LocalDate.of(2021, 3, 9)));
        assertEquals(33, RegrasTrabalhistas.diasAvisoPrevio(adm, LocalDate.of(2021, 3, 10)));
        assertEquals(45, RegrasTrabalhistas.diasAvisoPrevio(adm, LocalDate.of(2025, 6, 1)));
        assertEquals(90, RegrasTrabalhistas.diasAvisoPrevio(LocalDate.of(1990, 1, 1), LocalDate.of(2026, 1, 1)));
    }

    @Test
    void feriasPorFaltas() {
        assertEquals(30, RegrasTrabalhistas.diasFeriasPorFaltas(5));
        assertEquals(24, RegrasTrabalhistas.diasFeriasPorFaltas(6));
        assertEquals(18, RegrasTrabalhistas.diasFeriasPorFaltas(23));
        assertEquals(12, RegrasTrabalhistas.diasFeriasPorFaltas(32));
        assertEquals(0, RegrasTrabalhistas.diasFeriasPorFaltas(33));
    }

    @Test
    void salarioMinimoProporcional() {
        BigDecimal min = new BigDecimal("1621.00");
        assertEquals(new BigDecimal("1621.00"), RegrasTrabalhistas.salarioMinimoProporcional(min, new BigDecimal("44")));
        assertEquals(new BigDecimal("810.50"), RegrasTrabalhistas.salarioMinimoProporcional(min, new BigDecimal("22")));
    }

    @Test
    void inicioDeFerias() {
        // 2026-12-04 é sexta: domingo dia 6 está a 2 dias -> proibido
        assertFalse(RegrasTrabalhistas.inicioDeFeriasPermitido(LocalDate.of(2026, 12, 4), d -> false));
        assertFalse(RegrasTrabalhistas.inicioDeFeriasPermitido(LocalDate.of(2026, 12, 5), d -> false));
        // segunda-feira, sem feriado
        assertTrue(RegrasTrabalhistas.inicioDeFeriasPermitido(LocalDate.of(2026, 12, 7), d -> false));
        // quarta 23/12 com Natal na sexta 25/12 -> proibido
        assertFalse(RegrasTrabalhistas.inicioDeFeriasPermitido(LocalDate.of(2026, 12, 23), d -> d.getMonthValue() == 12 && d.getDayOfMonth() == 25));
    }

    @Test
    void fracionamento() {
        Ferias dez = new Ferias();
        dez.setDias(10);
        assertThrows(RegraNegocioException.class, () -> FeriasService.validarFracionamento(List.of(), 4, 26));
        assertThrows(RegraNegocioException.class, () -> FeriasService.validarFracionamento(List.of(), 10, 3));
        // 10 + 10 + 10: nenhum período com 14 dias
        assertThrows(RegraNegocioException.class, () -> FeriasService.validarFracionamento(List.of(dez), 10, 10));
        assertDoesNotThrow(() -> FeriasService.validarFracionamento(List.of(), 14, 16));
        assertDoesNotThrow(() -> FeriasService.validarFracionamento(List.of(dez), 5, 15));
    }

    @Test
    void documentos() {
        assertTrue(Documentos.cpfValido("529.982.247-25"));
        assertFalse(Documentos.cpfValido("111.111.111-11"));
        assertFalse(Documentos.cpfValido("529.982.247-24"));
        assertTrue(Documentos.cnpjValido("11.222.333/0001-81"));
        assertFalse(Documentos.cnpjValido("11.222.333/0001-80"));
        assertEquals("11222333", Documentos.raizCnpj("11222333000262"));
        assertTrue(Documentos.pisValido("12056412545"));
    }
}
