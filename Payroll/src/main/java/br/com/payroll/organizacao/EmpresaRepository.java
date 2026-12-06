package br.com.payroll.organizacao;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmpresaRepository extends JpaRepository<Empresa, Long> {
    boolean existsByCnpj(String cnpj);

    List<Empresa> findAllByOrderByRazaoSocial();
}
