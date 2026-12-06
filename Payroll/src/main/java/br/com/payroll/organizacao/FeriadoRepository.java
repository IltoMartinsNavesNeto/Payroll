package br.com.payroll.organizacao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface FeriadoRepository extends JpaRepository<Feriado, Long> {
    @Query("select f from Feriado f where f.empresaId is null or f.empresaId = :empresaId order by f.data")
    List<Feriado> daEmpresa(Long empresaId);

    @Query("select f from Feriado f order by f.data")
    List<Feriado> todos();

    long countByEmpresaId(Long empresaId);
}
