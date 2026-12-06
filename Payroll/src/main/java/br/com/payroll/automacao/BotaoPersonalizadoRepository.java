package br.com.payroll.automacao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface BotaoPersonalizadoRepository extends JpaRepository<BotaoPersonalizado, Long> {
    @Query("select b from BotaoPersonalizado b where b.ativo = true and b.entidade = :entidade and (b.empresaId is null or b.empresaId = :empresaId) order by b.ordem, b.id")
    List<BotaoPersonalizado> ativos(EntidadeAutomacao entidade, Long empresaId);

    @Query("select b from BotaoPersonalizado b where (:empresaId is null or b.empresaId is null or b.empresaId = :empresaId) order by b.entidade, b.ordem")
    List<BotaoPersonalizado> listar(Long empresaId);
}
