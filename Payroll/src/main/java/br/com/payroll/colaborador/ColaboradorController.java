package br.com.payroll.colaborador;

import br.com.payroll.automacao.EntidadeAutomacao;
import br.com.payroll.colaborador.ColaboradorDto.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ColaboradorController {

    private static final String LEITURA = "hasAnyRole('ADMIN','RH','GESTOR')";
    private static final String ESCRITA = "hasAnyRole('ADMIN','RH')";

    private final ColaboradorService colaboradores;
    private final SalarioService salarios;
    private final MovimentacaoService movimentacoes;
    private final FeriasService ferias;
    private final AfastamentoService afastamentos;
    private final DesligamentoService desligamentos;
    private final DependenteService dependentes;
    private final CampoPersonalizadoService campos;

    public ColaboradorController(ColaboradorService colaboradores, SalarioService salarios, MovimentacaoService movimentacoes,
                                 FeriasService ferias, AfastamentoService afastamentos, DesligamentoService desligamentos,
                                 DependenteService dependentes, CampoPersonalizadoService campos) {
        this.colaboradores = colaboradores;
        this.salarios = salarios;
        this.movimentacoes = movimentacoes;
        this.ferias = ferias;
        this.afastamentos = afastamentos;
        this.desligamentos = desligamentos;
        this.dependentes = dependentes;
        this.campos = campos;
    }

    // ---------------- Cadastro ----------------
    @GetMapping("/colaboradores")
    @PreAuthorize(LEITURA)
    public Page<Resumo> pesquisar(@RequestParam(required = false) Long empresaId, @RequestParam(required = false) Long filialId,
                                  @RequestParam(required = false) Long departamentoId, @RequestParam(required = false) Long cargoId,
                                  @RequestParam(required = false) Situacao situacao, @RequestParam(required = false) String busca,
                                  @PageableDefault(size = 20, sort = "nome") Pageable pageable) {
        return colaboradores.pesquisar(empresaId, filialId, departamentoId, cargoId, situacao, busca, pageable);
    }

    @GetMapping("/colaboradores/{id}")
    @PreAuthorize(LEITURA)
    public Detalhe detalhe(@PathVariable Long id) {
        return colaboradores.detalhe(id);
    }

    @PostMapping("/colaboradores")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ESCRITA)
    public Detalhe admitir(@Valid @RequestBody Admissao req) {
        return colaboradores.admitir(req);
    }

    @PutMapping("/colaboradores/{id}")
    @PreAuthorize(ESCRITA)
    public Detalhe atualizar(@PathVariable Long id, @Valid @RequestBody Atualizacao req) {
        return colaboradores.atualizar(id, req);
    }

    // ---------------- Salário ----------------
    @GetMapping("/colaboradores/{id}/salarios")
    @PreAuthorize(LEITURA)
    public List<HistoricoSalarialResposta> salarios(@PathVariable Long id) {
        return salarios.historico(id);
    }

    @PostMapping("/colaboradores/{id}/salarios")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ESCRITA)
    public HistoricoSalarialResposta alterarSalario(@PathVariable Long id, @Valid @RequestBody AlteracaoSalarial req) {
        return salarios.solicitar(id, req);
    }

    @GetMapping("/alteracoes-salariais/pendentes")
    @PreAuthorize(ESCRITA)
    public List<HistoricoSalarialResposta> pendentes(@RequestParam(required = false) Long empresaId) {
        return salarios.pendentes(empresaId);
    }

    @PostMapping("/alteracoes-salariais/{id}/aprovar")
    @PreAuthorize(ESCRITA)
    public HistoricoSalarialResposta aprovar(@PathVariable Long id) {
        return salarios.aprovar(id);
    }

    @PostMapping("/alteracoes-salariais/{id}/rejeitar")
    @PreAuthorize(ESCRITA)
    public HistoricoSalarialResposta rejeitar(@PathVariable Long id, @Valid @RequestBody Rejeicao req) {
        return salarios.rejeitar(id, req.motivo());
    }

    // ---------------- Movimentações ----------------
    @GetMapping("/colaboradores/{id}/movimentacoes")
    @PreAuthorize(LEITURA)
    public List<MovimentacaoResposta> movimentacoes(@PathVariable Long id) {
        return movimentacoes.listar(id);
    }

    @PostMapping("/colaboradores/{id}/movimentacoes")
    @PreAuthorize(ESCRITA)
    public MovimentacaoResposta movimentar(@PathVariable Long id, @Valid @RequestBody MovimentacaoRequisicao req) {
        return movimentacoes.movimentar(id, req);
    }

    // ---------------- Férias ----------------
    @GetMapping("/colaboradores/{id}/periodos-aquisitivos")
    @PreAuthorize(LEITURA)
    public List<PeriodoResposta> periodos(@PathVariable Long id) {
        return ferias.periodos(id);
    }

    @PutMapping("/periodos-aquisitivos/{id}/faltas")
    @PreAuthorize(ESCRITA)
    public PeriodoResposta faltas(@PathVariable Long id, @Valid @RequestBody Faltas req) {
        return ferias.registrarFaltas(id, req.faltasInjustificadas());
    }

    @GetMapping("/colaboradores/{id}/ferias")
    @PreAuthorize(LEITURA)
    public List<FeriasResposta> ferias(@PathVariable Long id) {
        return ferias.ferias(id);
    }

    @PostMapping("/colaboradores/{id}/ferias")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ESCRITA)
    public FeriasResposta programarFerias(@PathVariable Long id, @Valid @RequestBody ProgramacaoFerias req) {
        return ferias.programar(id, req);
    }

    @PostMapping("/ferias/{id}/cancelar")
    @PreAuthorize(ESCRITA)
    public FeriasResposta cancelarFerias(@PathVariable Long id) {
        return ferias.cancelar(id);
    }

    // ---------------- Afastamentos ----------------
    @GetMapping("/colaboradores/{id}/afastamentos")
    @PreAuthorize(LEITURA)
    public List<AfastamentoResposta> afastamentos(@PathVariable Long id) {
        return afastamentos.listar(id);
    }

    @PostMapping("/colaboradores/{id}/afastamentos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ESCRITA)
    public AfastamentoResposta afastar(@PathVariable Long id, @Valid @RequestBody AfastamentoRequisicao req) {
        return afastamentos.registrar(id, req);
    }

    @PostMapping("/afastamentos/{id}/encerrar")
    @PreAuthorize(ESCRITA)
    public AfastamentoResposta encerrar(@PathVariable Long id, @Valid @RequestBody Encerramento req) {
        return afastamentos.encerrar(id, req.dataFim());
    }

    @DeleteMapping("/afastamentos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ESCRITA)
    public void excluirAfastamento(@PathVariable Long id) {
        afastamentos.excluir(id);
    }

    // ---------------- Desligamento ----------------
    @GetMapping("/colaboradores/{id}/desligamento")
    @PreAuthorize(LEITURA)
    public DesligamentoResposta desligamento(@PathVariable Long id) {
        return desligamentos.buscar(id);
    }

    @PostMapping("/colaboradores/{id}/desligamento")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ESCRITA)
    public DesligamentoResposta desligar(@PathVariable Long id, @Valid @RequestBody DesligamentoRequisicao req) {
        return desligamentos.desligar(id, req);
    }

    @DeleteMapping("/colaboradores/{id}/desligamento")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ESCRITA)
    public void cancelarDesligamento(@PathVariable Long id) {
        desligamentos.cancelar(id);
    }

    // ---------------- Dependentes ----------------
    @GetMapping("/colaboradores/{id}/dependentes")
    @PreAuthorize(LEITURA)
    public List<DependenteResposta> dependentes(@PathVariable Long id) {
        return dependentes.listar(id);
    }

    @PostMapping("/colaboradores/{id}/dependentes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ESCRITA)
    public DependenteResposta criarDependente(@PathVariable Long id, @Valid @RequestBody DependenteRequisicao req) {
        return dependentes.salvar(id, null, req);
    }

    @PutMapping("/colaboradores/{id}/dependentes/{dependenteId}")
    @PreAuthorize(ESCRITA)
    public DependenteResposta atualizarDependente(@PathVariable Long id, @PathVariable Long dependenteId,
                                                  @Valid @RequestBody DependenteRequisicao req) {
        return dependentes.salvar(id, dependenteId, req);
    }

    @DeleteMapping("/colaboradores/{id}/dependentes/{dependenteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ESCRITA)
    public void excluirDependente(@PathVariable Long id, @PathVariable Long dependenteId) {
        dependentes.excluir(id, dependenteId);
    }

    // ---------------- Campos personalizados ----------------
    @GetMapping("/campos-personalizados")
    @PreAuthorize(LEITURA)
    public List<CampoResposta> campos(@RequestParam(required = false) Long empresaId) {
        return campos.listar(empresaId);
    }

    @GetMapping("/campos-personalizados/ativos")
    @PreAuthorize(LEITURA)
    public List<CampoResposta> camposAtivos(@RequestParam EntidadeAutomacao entidade, @RequestParam Long empresaId) {
        return campos.ativos(entidade, empresaId);
    }

    @PostMapping("/campos-personalizados")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ESCRITA)
    public CampoResposta criarCampo(@Valid @RequestBody CampoRequisicao req) {
        return campos.salvar(null, req);
    }

    @PutMapping("/campos-personalizados/{id}")
    @PreAuthorize(ESCRITA)
    public CampoResposta atualizarCampo(@PathVariable Long id, @Valid @RequestBody CampoRequisicao req) {
        return campos.salvar(id, req);
    }

    @DeleteMapping("/campos-personalizados/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ESCRITA)
    public void excluirCampo(@PathVariable Long id) {
        campos.excluir(id);
    }
}
