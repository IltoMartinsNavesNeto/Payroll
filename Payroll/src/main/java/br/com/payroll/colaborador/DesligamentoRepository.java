package br.com.payroll.colaborador;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DesligamentoRepository extends JpaRepository<Desligamento, Long> {
    Optional<Desligamento> findFirstByColaboradorIdAndCanceladoFalseOrderByIdDesc(Long colaboradorId);
}
