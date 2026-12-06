package br.com.payroll.organizacao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface EmpresaParametrosRepository extends JpaRepository<EmpresaParametros, Long> {

    /** Trava a linha para gerar matrícula sequencial sem duplicidade. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from EmpresaParametros p where p.empresaId = :empresaId")
    Optional<EmpresaParametros> travar(Long empresaId);
}
