package br.com.payroll.colaborador;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MovimentacaoRepository extends JpaRepository<Movimentacao, Long> {
    List<Movimentacao> findByColaboradorIdOrderByDataEfetivaDescIdDesc(Long colaboradorId);

    Optional<Movimentacao> findFirstByColaboradorIdOrderByDataEfetivaDescIdDesc(Long colaboradorId);
}
