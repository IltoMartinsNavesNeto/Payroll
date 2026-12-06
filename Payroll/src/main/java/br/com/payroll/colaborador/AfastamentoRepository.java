package br.com.payroll.colaborador;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface AfastamentoRepository extends JpaRepository<Afastamento, Long> {
    List<Afastamento> findByColaboradorIdOrderByDataInicioDesc(Long colaboradorId);

    @Query("select a from Afastamento a where a.colaboradorId = :colaboradorId and a.dataInicio <= :fim and (a.dataFim is null or a.dataFim >= :inicio) and (:ignorar is null or a.id <> :ignorar)")
    List<Afastamento> sobrepostos(Long colaboradorId, LocalDate inicio, LocalDate fim, Long ignorar);
}
