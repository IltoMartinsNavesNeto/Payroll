package br.com.payroll.organizacao;

import br.com.payroll.common.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DepartamentoRepository extends JpaRepository<Departamento, Long> {
    @Query("""
            select d from Departamento d join fetch d.empresa e left join fetch d.filial left join fetch d.departamentoPai
            left join fetch d.responsavel where (:empresaId is null or e.id = :empresaId) order by e.razaoSocial, d.nome""")
    List<Departamento> listar(Long empresaId);

    long countByEmpresaIdAndStatus(Long empresaId, Status status);

    long countByDepartamentoPaiIdAndStatus(Long paiId, Status status);

    long countByFilialIdAndStatus(Long filialId, Status status);

    long countByResponsavelIdAndStatus(Long colaboradorId, Status status);

    @Query("select count(d) > 0 from Departamento d where d.empresa.id = :empresaId and d.status = br.com.payroll.common.Status.ATIVO and lower(d.nome) = lower(:nome) and ((:filialId is null and d.filial is null) or d.filial.id = :filialId) and (:id is null or d.id <> :id)")
    boolean nomeEmUso(Long empresaId, Long filialId, String nome, Long id);

    @Query("select count(d) > 0 from Departamento d where d.empresa.id = :empresaId and d.codigo = :codigo and (:id is null or d.id <> :id)")
    boolean codigoEmUso(Long empresaId, String codigo, Long id);
}
