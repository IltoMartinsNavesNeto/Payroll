package br.com.payroll.colaborador;

import br.com.payroll.automacao.EntidadeAutomacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CampoPersonalizadoRepository extends JpaRepository<CampoPersonalizado, Long> {
    @Query("select c from CampoPersonalizado c where c.entidade = :entidade and (c.empresaId is null or c.empresaId = :empresaId) order by c.ordem, c.rotulo")
    List<CampoPersonalizado> daEmpresa(EntidadeAutomacao entidade, Long empresaId);

    @Query("select c from CampoPersonalizado c where (:empresaId is null or c.empresaId is null or c.empresaId = :empresaId) order by c.entidade, c.ordem, c.rotulo")
    List<CampoPersonalizado> listar(Long empresaId);

    @Query("select count(c) > 0 from CampoPersonalizado c where c.entidade = :entidade and c.chave = :chave and ((:empresaId is null and c.empresaId is null) or c.empresaId = :empresaId) and (:id is null or c.id <> :id)")
    boolean chaveEmUso(EntidadeAutomacao entidade, String chave, Long empresaId, Long id);
}
