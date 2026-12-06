package br.com.payroll.automacao;

import br.com.payroll.seguranca.Papel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TarefaRepository extends JpaRepository<Tarefa, Long> {
    @Query("select t from Tarefa t where t.status = :status and (t.usuarioId = :usuarioId or (t.usuarioId is null and t.papel = :papel and (:empresaId is null or t.empresaId = :empresaId))) order by t.prazo nulls last, t.criadaEm")
    List<Tarefa> minhas(Long usuarioId, Papel papel, Long empresaId, String status);

    @Query("select t from Tarefa t where (:empresaId is null or t.empresaId = :empresaId) and (:status is null or t.status = :status) order by t.criadaEm desc")
    List<Tarefa> listar(Long empresaId, String status);
}
