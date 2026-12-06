package br.com.payroll.automacao;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ExecucaoAutomacaoRepository extends JpaRepository<ExecucaoAutomacao, Long> {
    @Query("select e from ExecucaoAutomacao e where (:empresaId is null or e.empresaId is null or e.empresaId = :empresaId) and (:origem is null or e.origem = :origem) and (:status is null or e.status = :status) order by e.iniciadoEm desc")
    Page<ExecucaoAutomacao> pesquisar(Long empresaId, OrigemExecucao origem, StatusExecucao status, Pageable pageable);
}
