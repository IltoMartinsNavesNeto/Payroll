package br.com.payroll.colaborador;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.function.Predicate;

/** Cálculos da legislação trabalhista usados pelas regras de negócio (funções puras). */
public final class RegrasTrabalhistas {

    public static final BigDecimal JORNADA_REFERENCIA = new BigDecimal("44");

    private RegrasTrabalhistas() {
    }

    public static int idade(LocalDate nascimento, LocalDate referencia) {
        return Period.between(nascimento, referencia).getYears();
    }

    public static int anosCompletos(LocalDate inicio, LocalDate fim) {
        return fim.isBefore(inicio) ? 0 : Period.between(inicio, fim).getYears();
    }

    public static long mesesCompletos(LocalDate inicio, LocalDate fim) {
        return fim.isBefore(inicio) ? 0 : ChronoUnit.MONTHS.between(inicio, fim);
    }

    /** Aviso prévio proporcional: 30 dias + 3 por ano completo, até 90 dias (Lei 12.506/2011). */
    public static int diasAvisoPrevio(LocalDate admissao, LocalDate desligamento) {
        return Math.min(90, 30 + 3 * anosCompletos(admissao, desligamento));
    }

    /** Dias de férias conforme faltas injustificadas no período aquisitivo (CLT art. 130). */
    public static int diasFeriasPorFaltas(int faltas) {
        if (faltas <= 5) return 30;
        if (faltas <= 14) return 24;
        if (faltas <= 23) return 18;
        if (faltas <= 32) return 12;
        return 0;
    }

    /** Salário mínimo proporcional à jornada contratada (OJ 358 SDI-1 do TST). */
    public static BigDecimal salarioMinimoProporcional(BigDecimal salarioMinimo, BigDecimal jornadaSemanal) {
        if (jornadaSemanal == null || jornadaSemanal.compareTo(JORNADA_REFERENCIA) >= 0) return salarioMinimo;
        return salarioMinimo.multiply(jornadaSemanal).divide(JORNADA_REFERENCIA, 2, RoundingMode.HALF_UP);
    }

    public static BigDecimal percentual(BigDecimal anterior, BigDecimal novo) {
        if (anterior == null || anterior.signum() == 0) return null;
        return novo.subtract(anterior).multiply(BigDecimal.valueOf(100)).divide(anterior, 2, RoundingMode.HALF_UP);
    }

    /**
     * Férias não podem começar nos dois dias que antecedem feriado ou DSR (CLT art. 134, §3º),
     * nem no próprio DSR/feriado. O DSR considerado é o domingo.
     */
    public static boolean inicioDeFeriasPermitido(LocalDate inicio, Predicate<LocalDate> ehFeriado) {
        for (int i = 0; i <= 2; i++) {
            LocalDate d = inicio.plusDays(i);
            if (d.getDayOfWeek() == DayOfWeek.SUNDAY || ehFeriado.test(d)) return false;
        }
        return true;
    }
}
