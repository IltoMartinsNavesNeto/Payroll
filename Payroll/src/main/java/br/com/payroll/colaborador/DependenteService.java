package br.com.payroll.colaborador;

import br.com.payroll.colaborador.ColaboradorDto.DependenteRequisicao;
import br.com.payroll.colaborador.ColaboradorDto.DependenteResposta;
import br.com.payroll.common.Documentos;
import br.com.payroll.common.NaoEncontradoException;
import br.com.payroll.common.RegraNegocioException;
import br.com.payroll.common.Texto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/** Dependentes para IRRF e salário-família. */
@Service
public class DependenteService {

    private static final Set<Parentesco> CONJUGES = Set.of(Parentesco.CONJUGE, Parentesco.COMPANHEIRO);

    private final Colaboradores colaboradores;
    private final DependenteRepository repo;

    public DependenteService(Colaboradores colaboradores, DependenteRepository repo) {
        this.colaboradores = colaboradores;
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    public List<DependenteResposta> listar(Long colaboradorId) {
        colaboradores.carregar(colaboradorId);
        return repo.findByColaboradorIdOrderByNome(colaboradorId).stream().map(DependenteResposta::de).toList();
    }

    @Transactional
    public DependenteResposta salvar(Long colaboradorId, Long id, DependenteRequisicao req) {
        colaboradores.carregar(colaboradorId);
        Dependente d = id == null ? new Dependente() : repo.findById(id)
                .filter(x -> x.getColaboradorId().equals(colaboradorId))
                .orElseThrow(() -> new NaoEncontradoException("Dependente", id));
        String cpf = Texto.vazio(req.cpf()) ? null : Documentos.digitos(req.cpf());
        if (cpf != null && !Documentos.cpfValido(cpf)) throw new RegraNegocioException("CPF do dependente inválido.");
        boolean ativo = req.ativo() == null || req.ativo();
        int idade = RegrasTrabalhistas.idade(req.dataNascimento(), LocalDate.now());

        if (ativo && CONJUGES.contains(req.parentesco())) {
            boolean outro = repo.findByColaboradorIdOrderByNome(colaboradorId).stream()
                    .anyMatch(x -> x.isAtivo() && CONJUGES.contains(x.getParentesco()) && !x.getId().equals(id));
            if (outro) throw new RegraNegocioException("Já existe cônjuge/companheiro(a) ativo cadastrado.");
        }
        if (req.dependenteIrrf()) {
            if (cpf == null) throw new RegraNegocioException("Dependente de IRRF precisa de CPF.");
            if (Set.of(Parentesco.FILHO, Parentesco.ENTEADO).contains(req.parentesco())) {
                int limite = req.universitario() ? 24 : 21;
                if (idade > limite) {
                    throw new RegraNegocioException("Filho/enteado só é dependente de IRRF até " + limite + " anos"
                            + (req.universitario() ? "" : " (24 se universitário)") + ".");
                }
            }
        }
        if (req.dependenteSalarioFamilia()) {
            if (!Set.of(Parentesco.FILHO, Parentesco.ENTEADO).contains(req.parentesco()) || idade >= 14) {
                throw new RegraNegocioException("Salário-família vale só para filho/enteado menor de 14 anos (Lei 8.213/91, art. 65).");
            }
        }

        d.setColaboradorId(colaboradorId);
        d.setNome(req.nome().trim());
        d.setCpf(cpf);
        d.setDataNascimento(req.dataNascimento());
        d.setParentesco(req.parentesco());
        d.setDependenteIrrf(req.dependenteIrrf());
        d.setDependenteSalarioFamilia(req.dependenteSalarioFamilia());
        d.setUniversitario(req.universitario());
        d.setAtivo(ativo);
        return DependenteResposta.de(repo.save(d));
    }

    @Transactional
    public void excluir(Long colaboradorId, Long id) {
        colaboradores.carregar(colaboradorId);
        Dependente d = repo.findById(id).filter(x -> x.getColaboradorId().equals(colaboradorId))
                .orElseThrow(() -> new NaoEncontradoException("Dependente", id));
        repo.delete(d);
    }
}
