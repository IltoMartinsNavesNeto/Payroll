package br.com.payroll.colaborador;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ColaboradorRepository extends JpaRepository<Colaborador, Long> {

    @Query(value = """
            select c from Colaborador c join fetch c.empresa e join fetch c.filial f join fetch c.cargo cg
            left join fetch c.departamento d
            where (:empresaId is null or e.id = :empresaId)
              and (:filialId is null or f.id = :filialId)
              and (:departamentoId is null or d.id = :departamentoId)
              and (:cargoId is null or cg.id = :cargoId)
              and (:situacao is null or c.situacao = :situacao)
              and (lower(c.nome) like :busca or c.matricula like :busca or c.cpf like :busca)""",
            countQuery = """
            select count(c) from Colaborador c left join c.departamento d
            where (:empresaId is null or c.empresa.id = :empresaId)
              and (:filialId is null or c.filial.id = :filialId)
              and (:departamentoId is null or d.id = :departamentoId)
              and (:cargoId is null or c.cargo.id = :cargoId)
              and (:situacao is null or c.situacao = :situacao)
              and (lower(c.nome) like :busca or c.matricula like :busca or c.cpf like :busca)""")
    Page<Colaborador> pesquisar(Long empresaId, Long filialId, Long departamentoId, Long cargoId, Situacao situacao,
                                String busca, Pageable pageable);

    @Query("select count(c) from Colaborador c where c.empresa.id = :id and c.situacao <> br.com.payroll.colaborador.Situacao.DESLIGADO")
    long contarAtivosPorEmpresa(Long id);

    @Query("select count(c) from Colaborador c where c.filial.id = :id and c.situacao <> br.com.payroll.colaborador.Situacao.DESLIGADO")
    long contarAtivosPorFilial(Long id);

    @Query("select count(c) from Colaborador c where c.departamento.id = :id and c.situacao <> br.com.payroll.colaborador.Situacao.DESLIGADO")
    long contarAtivosPorDepartamento(Long id);

    @Query("select count(c) from Colaborador c where c.cargo.id = :id and c.situacao <> br.com.payroll.colaborador.Situacao.DESLIGADO")
    long contarAtivosPorCargo(Long id);

    @Query("select count(c) from Colaborador c where c.gestor.id = :id and c.situacao <> br.com.payroll.colaborador.Situacao.DESLIGADO")
    long contarSubordinadosAtivos(Long id);

    @Query("select count(c) > 0 from Colaborador c where c.empresa.id = :empresaId and c.cpf = :cpf and c.situacao <> br.com.payroll.colaborador.Situacao.DESLIGADO and (:id is null or c.id <> :id)")
    boolean cpfAtivoEmUso(Long empresaId, String cpf, Long id);

    Optional<Colaborador> findFirstByEmpresaIdAndCpfAndSituacaoOrderByDataDesligamentoDesc(Long empresaId, String cpf, Situacao situacao);

    @Query("select c.id from Colaborador c where (:empresaId is null or c.empresa.id = :empresaId) order by c.id")
    List<Long> ids(Long empresaId);

    @Query("select c.id from Colaborador c where c.situacao <> br.com.payroll.colaborador.Situacao.DESLIGADO or (c.dataDesligamento is not null and c.dataDesligamento >= :desde) order by c.id")
    List<Long> idsParaRecalculo(LocalDate desde);

    @Query("select c from Colaborador c join fetch c.empresa where c.contratoExperiencia = true and c.situacao <> br.com.payroll.colaborador.Situacao.DESLIGADO and ((c.fimExperiencia1 between :de and :ate) or (c.fimExperiencia2 between :de and :ate))")
    List<Colaborador> experienciasVencendo(LocalDate de, LocalDate ate);

    long countByEmpresaId(Long empresaId);

    boolean existsByEmpresaIdAndMatricula(Long empresaId, String matricula);

    // ---------- Painel ----------
    @Query("select c.situacao, count(c) from Colaborador c where (:empresaId is null or c.empresa.id = :empresaId) group by c.situacao")
    List<Object[]> porSituacao(Long empresaId);

    @Query("select c.filial.nome, count(c) from Colaborador c where (:empresaId is null or c.empresa.id = :empresaId) and c.situacao <> br.com.payroll.colaborador.Situacao.DESLIGADO group by c.filial.nome order by count(c) desc")
    List<Object[]> porFilial(Long empresaId);

    @Query("select coalesce(d.nome, '(sem departamento)'), count(c) from Colaborador c left join c.departamento d where (:empresaId is null or c.empresa.id = :empresaId) and c.situacao <> br.com.payroll.colaborador.Situacao.DESLIGADO group by d.nome order by count(c) desc")
    List<Object[]> porDepartamento(Long empresaId);

    @Query("select count(c) from Colaborador c where (:empresaId is null or c.empresa.id = :empresaId) and c.dataAdmissao between :de and :ate")
    long admissoesEntre(Long empresaId, LocalDate de, LocalDate ate);

    @Query("select count(c) from Colaborador c where (:empresaId is null or c.empresa.id = :empresaId) and c.dataDesligamento between :de and :ate")
    long desligamentosEntre(Long empresaId, LocalDate de, LocalDate ate);

    @Query("select coalesce(sum(c.salario), 0) from Colaborador c where (:empresaId is null or c.empresa.id = :empresaId) and c.situacao <> br.com.payroll.colaborador.Situacao.DESLIGADO")
    java.math.BigDecimal folhaBase(Long empresaId);
}
