package br.com.payroll.automacao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AcaoAgendadaRepository extends JpaRepository<AcaoAgendada, Long> {
    List<AcaoAgendada> findByAtivoTrue();

    @Query("select a from AcaoAgendada a where (:empresaId is null or a.empresaId is null or a.empresaId = :empresaId) order by a.sistema desc, a.nome")
    List<AcaoAgendada> listar(Long empresaId);
}
