package br.com.payroll.colaborador;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface FeriasRepository extends JpaRepository<Ferias, Long> {
    List<Ferias> findByColaboradorIdOrderByDataInicioDesc(Long colaboradorId);

    List<Ferias> findByPeriodoAquisitivoIdAndStatusNot(Long periodoId, StatusFerias status);

    @Query("select f from Ferias f where f.colaboradorId = :colaboradorId and f.status in (br.com.payroll.colaborador.StatusFerias.PROGRAMADA, br.com.payroll.colaborador.StatusFerias.EM_GOZO) and f.dataInicio <= :fim and f.dataFim >= :inicio")
    List<Ferias> sobrepostas(Long colaboradorId, LocalDate inicio, LocalDate fim);

    List<Ferias> findByColaboradorIdAndStatusIn(Long colaboradorId, List<StatusFerias> status);

    List<Ferias> findByStatusInAndDataInicioLessThanEqual(List<StatusFerias> status, LocalDate data);

    @Query("select count(f) from Ferias f, Colaborador c where c.id = f.colaboradorId and (:empresaId is null or c.empresa.id = :empresaId) and f.status = br.com.payroll.colaborador.StatusFerias.PROGRAMADA and f.dataInicio between :de and :ate")
    long programadasEntre(Long empresaId, LocalDate de, LocalDate ate);
}
