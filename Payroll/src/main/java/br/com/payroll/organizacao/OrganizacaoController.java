package br.com.payroll.organizacao;

import br.com.payroll.common.Status;
import br.com.payroll.organizacao.OrganizacaoDto.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class OrganizacaoController {

    private static final String LEITURA = "hasAnyRole('ADMIN','RH','GESTOR')";
    private static final String ESCRITA = "hasAnyRole('ADMIN','RH')";

    private final EmpresaService empresas;
    private final EstruturaService estrutura;
    private final EstadoRepository estados;

    public OrganizacaoController(EmpresaService empresas, EstruturaService estrutura, EstadoRepository estados) {
        this.empresas = empresas;
        this.estrutura = estrutura;
        this.estados = estados;
    }

    @GetMapping("/estados")
    public List<Estado> estados() {
        return estados.findAll();
    }

    // ---- Empresas ----
    @GetMapping("/empresas")
    @PreAuthorize(LEITURA)
    public List<EmpresaResposta> empresas() {
        return empresas.listar();
    }

    @GetMapping("/empresas/{id}")
    @PreAuthorize(LEITURA)
    public EmpresaResposta empresa(@PathVariable Long id) {
        return empresas.buscar(id);
    }

    @PostMapping("/empresas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public EmpresaResposta criarEmpresa(@Valid @RequestBody EmpresaRequisicao req) {
        return empresas.criar(req);
    }

    @PutMapping("/empresas/{id}")
    @PreAuthorize(ESCRITA)
    public EmpresaResposta atualizarEmpresa(@PathVariable Long id, @Valid @RequestBody EmpresaRequisicao req) {
        return empresas.atualizar(id, req);
    }

    @PatchMapping("/empresas/{id}/status/{status}")
    @PreAuthorize("hasRole('ADMIN')")
    public EmpresaResposta statusEmpresa(@PathVariable Long id, @PathVariable Status status) {
        return empresas.alterarStatus(id, status);
    }

    @GetMapping("/empresas/{id}/parametros")
    @PreAuthorize(LEITURA)
    public Parametros parametros(@PathVariable Long id) {
        return empresas.parametros(id);
    }

    @PutMapping("/empresas/{id}/parametros")
    @PreAuthorize(ESCRITA)
    public Parametros atualizarParametros(@PathVariable Long id, @Valid @RequestBody Parametros req) {
        return empresas.atualizarParametros(id, req);
    }

    // ---- Filiais ----
    @GetMapping("/filiais")
    @PreAuthorize(LEITURA)
    public List<FilialResposta> filiais(@RequestParam(required = false) Long empresaId) {
        return estrutura.listarFiliais(empresaId);
    }

    @PostMapping("/filiais")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ESCRITA)
    public FilialResposta criarFilial(@Valid @RequestBody FilialRequisicao req) {
        return estrutura.criarFilial(req);
    }

    @PutMapping("/filiais/{id}")
    @PreAuthorize(ESCRITA)
    public FilialResposta atualizarFilial(@PathVariable Long id, @Valid @RequestBody FilialRequisicao req) {
        return estrutura.atualizarFilial(id, req);
    }

    @PatchMapping("/filiais/{id}/status/{status}")
    @PreAuthorize(ESCRITA)
    public FilialResposta statusFilial(@PathVariable Long id, @PathVariable Status status) {
        return estrutura.statusFilial(id, status);
    }

    // ---- Departamentos ----
    @GetMapping("/departamentos")
    @PreAuthorize(LEITURA)
    public List<DepartamentoResposta> departamentos(@RequestParam(required = false) Long empresaId) {
        return estrutura.listarDepartamentos(empresaId);
    }

    @PostMapping("/departamentos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ESCRITA)
    public DepartamentoResposta criarDepartamento(@Valid @RequestBody DepartamentoRequisicao req) {
        return estrutura.criarDepartamento(req);
    }

    @PutMapping("/departamentos/{id}")
    @PreAuthorize(ESCRITA)
    public DepartamentoResposta atualizarDepartamento(@PathVariable Long id, @Valid @RequestBody DepartamentoRequisicao req) {
        return estrutura.atualizarDepartamento(id, req);
    }

    @PatchMapping("/departamentos/{id}/status/{status}")
    @PreAuthorize(ESCRITA)
    public DepartamentoResposta statusDepartamento(@PathVariable Long id, @PathVariable Status status) {
        return estrutura.statusDepartamento(id, status);
    }

    // ---- Cargos ----
    @GetMapping("/cargos")
    @PreAuthorize(LEITURA)
    public List<CargoResposta> cargos(@RequestParam(required = false) Long empresaId) {
        return estrutura.listarCargos(empresaId);
    }

    @PostMapping("/cargos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ESCRITA)
    public CargoResposta criarCargo(@Valid @RequestBody CargoRequisicao req) {
        return estrutura.criarCargo(req);
    }

    @PutMapping("/cargos/{id}")
    @PreAuthorize(ESCRITA)
    public CargoResposta atualizarCargo(@PathVariable Long id, @Valid @RequestBody CargoRequisicao req) {
        return estrutura.atualizarCargo(id, req);
    }

    @PatchMapping("/cargos/{id}/status/{status}")
    @PreAuthorize(ESCRITA)
    public CargoResposta statusCargo(@PathVariable Long id, @PathVariable Status status) {
        return estrutura.statusCargo(id, status);
    }

    // ---- Feriados ----
    @GetMapping("/feriados")
    @PreAuthorize(LEITURA)
    public List<FeriadoResposta> feriados(@RequestParam(required = false) Long empresaId) {
        return estrutura.listarFeriados(empresaId);
    }

    @PostMapping("/feriados")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ESCRITA)
    public FeriadoResposta criarFeriado(@Valid @RequestBody FeriadoRequisicao req) {
        return estrutura.salvarFeriado(null, req);
    }

    @PutMapping("/feriados/{id}")
    @PreAuthorize(ESCRITA)
    public FeriadoResposta atualizarFeriado(@PathVariable Long id, @Valid @RequestBody FeriadoRequisicao req) {
        return estrutura.salvarFeriado(id, req);
    }

    @DeleteMapping("/feriados/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(ESCRITA)
    public void excluirFeriado(@PathVariable Long id) {
        estrutura.excluirFeriado(id);
    }
}
