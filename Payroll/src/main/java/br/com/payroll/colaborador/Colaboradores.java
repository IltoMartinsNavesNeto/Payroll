package br.com.payroll.colaborador;

import br.com.payroll.common.NaoEncontradoException;
import br.com.payroll.common.RegraNegocioException;
import br.com.payroll.organizacao.EmpresaParametros;
import br.com.payroll.organizacao.EmpresaParametrosRepository;
import br.com.payroll.seguranca.ContextoSeguranca;
import org.springframework.stereotype.Component;

/** Acesso comum a colaboradores com checagem de empresa. */
@Component
public class Colaboradores {

    private final ColaboradorRepository repo;
    private final EmpresaParametrosRepository parametros;
    private final ContextoSeguranca ctx;

    public Colaboradores(ColaboradorRepository repo, EmpresaParametrosRepository parametros, ContextoSeguranca ctx) {
        this.repo = repo;
        this.parametros = parametros;
        this.ctx = ctx;
    }

    public Colaborador carregar(Long id) {
        Colaborador c = repo.findById(id).orElseThrow(() -> new NaoEncontradoException("Colaborador", id));
        ctx.exigirEmpresa(c.getEmpresa().getId());
        return c;
    }

    /** Colaborador que ainda não foi desligado (ou cujo desligamento é futuro). */
    public Colaborador carregarAtivo(Long id) {
        Colaborador c = carregar(id);
        if (c.getSituacao() == Situacao.DESLIGADO) {
            throw new RegraNegocioException("Colaborador desligado: operação não permitida.");
        }
        return c;
    }

    public EmpresaParametros parametros(Long empresaId) {
        return parametros.findById(empresaId).orElseThrow(() -> new NaoEncontradoException("Parâmetros da empresa", empresaId));
    }

    public ColaboradorRepository repo() {
        return repo;
    }
}
