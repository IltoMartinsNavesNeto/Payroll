package br.com.payroll.organizacao;

import br.com.payroll.common.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface FilialRepository extends JpaRepository<Filial, Long> {
    boolean existsByCnpj(String cnpj);

    @Query("select f from Filial f join fetch f.empresa e where (:empresaId is null or e.id = :empresaId) order by e.razaoSocial, f.matriz desc, f.nome")
    List<Filial> listar(Long empresaId);

    long countByEmpresaIdAndStatus(Long empresaId, Status status);
}
