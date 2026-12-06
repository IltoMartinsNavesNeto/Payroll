package br.com.payroll.organizacao;

import br.com.payroll.common.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CargoRepository extends JpaRepository<Cargo, Long> {
    @Query("select c from Cargo c join fetch c.empresa e left join fetch c.departamento where (:empresaId is null or e.id = :empresaId) order by e.razaoSocial, c.nome")
    List<Cargo> listar(Long empresaId);

    long countByEmpresaIdAndStatus(Long empresaId, Status status);

    @Query("select count(c) > 0 from Cargo c where c.empresa.id = :empresaId and lower(c.nome) = lower(:nome) and (:id is null or c.id <> :id)")
    boolean nomeEmUso(Long empresaId, String nome, Long id);

    @Query("select count(c) from Cargo c where c.empresa.id = :empresaId and c.status = br.com.payroll.common.Status.ATIVO and c.salarioMinimo is not null and c.salarioMaximo is not null")
    long comFaixaSalarial(Long empresaId);
}
