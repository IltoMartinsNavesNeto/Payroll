package br.com.payroll.colaborador;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface PeriodoAquisitivoRepository extends JpaRepository<PeriodoAquisitivo, Long> {
    List<PeriodoAquisitivo> findByColaboradorIdOrderByInicio(Long colaboradorId);

    @Query("select p, c from PeriodoAquisitivo p, Colaborador c where c.id = p.colaboradorId and c.situacao <> br.com.payroll.colaborador.Situacao.DESLIGADO and p.status in (br.com.payroll.colaborador.StatusPeriodoAquisitivo.ABERTO, br.com.payroll.colaborador.StatusPeriodoAquisitivo.VENCIDO) and p.limiteConcessao <= :ate and (p.diasDireito - p.diasProgramados - p.diasAbono) > 0")
    List<Object[]> vencendoAte(LocalDate ate);

    @Query("select count(p) from PeriodoAquisitivo p, Colaborador c where c.id = p.colaboradorId and c.situacao <> br.com.payroll.colaborador.Situacao.DESLIGADO and (:empresaId is null or c.empresa.id = :empresaId) and p.status in (br.com.payroll.colaborador.StatusPeriodoAquisitivo.ABERTO, br.com.payroll.colaborador.StatusPeriodoAquisitivo.VENCIDO) and p.limiteConcessao <= :ate and (p.diasDireito - p.diasProgramados - p.diasAbono) > 0")
    long contarVencendoAte(Long empresaId, LocalDate ate);
}
