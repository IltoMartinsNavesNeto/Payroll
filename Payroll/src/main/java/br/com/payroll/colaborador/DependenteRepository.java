package br.com.payroll.colaborador;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DependenteRepository extends JpaRepository<Dependente, Long> {
    List<Dependente> findByColaboradorIdOrderByNome(Long colaboradorId);
}
