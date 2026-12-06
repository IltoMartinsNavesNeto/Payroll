package br.com.payroll.colaborador;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface HistoricoSalarialRepository extends JpaRepository<HistoricoSalarial, Long> {
    List<HistoricoSalarial> findByColaboradorIdOrderByDataVigenciaDescIdDesc(Long colaboradorId);

    boolean existsByColaboradorIdAndStatusIn(Long colaboradorId, Collection<StatusAlteracaoSalarial> status);

    Optional<HistoricoSalarial> findFirstByColaboradorIdAndStatusOrderByDataVigenciaDescIdDesc(Long colaboradorId, StatusAlteracaoSalarial status);

    List<HistoricoSalarial> findByStatusAndDataVigenciaLessThanEqual(StatusAlteracaoSalarial status, LocalDate data);

    @Query("select h from HistoricoSalarial h, Colaborador c where c.id = h.colaboradorId and h.status = br.com.payroll.colaborador.StatusAlteracaoSalarial.PENDENTE_APROVACAO and (:empresaId is null or c.empresa.id = :empresaId) order by h.criadoEm")
    List<HistoricoSalarial> pendentes(Long empresaId);
}
