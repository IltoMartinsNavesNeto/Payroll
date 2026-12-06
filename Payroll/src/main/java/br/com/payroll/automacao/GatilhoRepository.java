package br.com.payroll.automacao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface GatilhoRepository extends JpaRepository<Gatilho, Long> {
    @Query("select g from Gatilho g where g.ativo = true and g.entidade = :entidade and g.evento = :evento and g.momento = :momento and (g.empresaId is null or g.empresaId = :empresaId) order by g.ordem, g.id")
    List<Gatilho> ativos(EntidadeAutomacao entidade, EventoGatilho evento, MomentoGatilho momento, Long empresaId);

    @Query("select g from Gatilho g where (:empresaId is null or g.empresaId is null or g.empresaId = :empresaId) order by g.entidade, g.evento, g.momento, g.ordem")
    List<Gatilho> listar(Long empresaId);

    long countByAtivoTrue();
}
