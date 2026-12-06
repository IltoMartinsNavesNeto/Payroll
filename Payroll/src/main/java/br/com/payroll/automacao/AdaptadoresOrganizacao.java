package br.com.payroll.automacao;

import br.com.payroll.organizacao.*;
import org.springframework.stereotype.Component;

import java.util.*;

/** Adaptadores de Empresa, Filial, Departamento e Cargo para o motor de automação. */
@Component
public class AdaptadoresOrganizacao {

    private final EmpresaRepository empresas;
    private final FilialRepository filiais;
    private final DepartamentoRepository departamentos;
    private final CargoRepository cargos;

    public AdaptadoresOrganizacao(EmpresaRepository empresas, FilialRepository filiais,
                                  DepartamentoRepository departamentos, CargoRepository cargos) {
        this.empresas = empresas;
        this.filiais = filiais;
        this.departamentos = departamentos;
        this.cargos = cargos;
    }

    public List<AdaptadorEntidade<?>> todos() {
        return List.of(empresa(), filial(), departamento(), cargo());
    }

    private static Map<String, String> descricoes(String... pares) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) m.put(pares[i], pares[i + 1]);
        return m;
    }

    AdaptadorEntidade<Empresa> empresa() {
        return new AdaptadorEntidade<>() {
            public EntidadeAutomacao entidade() { return EntidadeAutomacao.EMPRESA; }
            public Class<Empresa> tipo() { return Empresa.class; }
            public Map<String, Object> mapa(Empresa e) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", e.getId());
                m.put("empresaId", e.getId());
                m.put("razaoSocial", e.getRazaoSocial());
                m.put("nomeFantasia", e.getNomeFantasia());
                m.put("nome", e.getNomeExibicao());
                m.put("cnpj", e.getCnpj());
                m.put("regimeTributario", e.getRegimeTributario() == null ? null : e.getRegimeTributario().name());
                m.put("email", e.getEmail());
                m.put("telefone", e.getTelefone());
                m.put("cidade", e.getEndereco() == null ? null : e.getEndereco().getCidade());
                m.put("uf", e.getEndereco() == null ? null : e.getEndereco().getUf());
                m.put("status", e.getStatus().name());
                return m;
            }
            public Map<String, String> campos() {
                return descricoes("id", "Código", "razaoSocial", "Razão social", "nomeFantasia", "Nome fantasia", "nome", "Nome de exibição",
                        "cnpj", "CNPJ", "regimeTributario", "Regime tributário", "email", "E-mail", "telefone", "Telefone",
                        "cidade", "Cidade", "uf", "UF", "status", "ATIVO/INATIVO");
            }
            public Set<String> camposEditaveis() { return Set.of("nomeFantasia", "email", "telefone"); }
            public Optional<Empresa> carregar(Long id) { return empresas.findById(id); }
            public List<Long> ids(Long empresaId) {
                return empresaId != null ? List.of(empresaId) : empresas.findAll().stream().map(Empresa::getId).toList();
            }
            public Long empresaId(Empresa e) { return e.getId(); }
            public Long id(Empresa e) { return e.getId(); }
            public String rotulo(Empresa e) { return e.getNomeExibicao(); }
        };
    }

    AdaptadorEntidade<Filial> filial() {
        return new AdaptadorEntidade<>() {
            public EntidadeAutomacao entidade() { return EntidadeAutomacao.FILIAL; }
            public Class<Filial> tipo() { return Filial.class; }
            public Map<String, Object> mapa(Filial f) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", f.getId());
                m.put("empresaId", f.getEmpresa().getId());
                m.put("empresaNome", f.getEmpresa().getNomeExibicao());
                m.put("nome", f.getNome());
                m.put("cnpj", f.getCnpj());
                m.put("matriz", f.isMatriz());
                m.put("email", f.getEmail());
                m.put("telefone", f.getTelefone());
                m.put("cidade", f.getEndereco() == null ? null : f.getEndereco().getCidade());
                m.put("uf", f.getEndereco() == null ? null : f.getEndereco().getUf());
                m.put("status", f.getStatus().name());
                return m;
            }
            public Map<String, String> campos() {
                return descricoes("id", "Código", "empresaId", "Empresa", "empresaNome", "Nome da empresa", "nome", "Nome", "cnpj", "CNPJ",
                        "matriz", "É matriz (true/false)", "email", "E-mail", "telefone", "Telefone", "cidade", "Cidade", "uf", "UF",
                        "status", "ATIVO/INATIVO");
            }
            public Set<String> camposEditaveis() { return Set.of("email", "telefone"); }
            public Optional<Filial> carregar(Long id) { return filiais.findById(id); }
            public List<Long> ids(Long empresaId) { return filiais.listar(empresaId).stream().map(Filial::getId).toList(); }
            public Long empresaId(Filial f) { return f.getEmpresa().getId(); }
            public Long id(Filial f) { return f.getId(); }
            public String rotulo(Filial f) { return f.getNome(); }
        };
    }

    AdaptadorEntidade<Departamento> departamento() {
        return new AdaptadorEntidade<>() {
            public EntidadeAutomacao entidade() { return EntidadeAutomacao.DEPARTAMENTO; }
            public Class<Departamento> tipo() { return Departamento.class; }
            public Map<String, Object> mapa(Departamento d) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", d.getId());
                m.put("empresaId", d.getEmpresa().getId());
                m.put("nome", d.getNome());
                m.put("codigo", d.getCodigo());
                m.put("centroCusto", d.getCentroCusto());
                m.put("filialId", d.getFilial() == null ? null : d.getFilial().getId());
                m.put("filialNome", d.getFilial() == null ? null : d.getFilial().getNome());
                m.put("departamentoPaiId", d.getDepartamentoPai() == null ? null : d.getDepartamentoPai().getId());
                m.put("responsavelId", d.getResponsavel() == null ? null : d.getResponsavel().getId());
                m.put("responsavelNome", d.getResponsavel() == null ? null : d.getResponsavel().getNome());
                m.put("status", d.getStatus().name());
                return m;
            }
            public Map<String, String> campos() {
                return descricoes("id", "Código", "empresaId", "Empresa", "nome", "Nome", "codigo", "Código interno", "centroCusto", "Centro de custo",
                        "filialId", "Filial", "filialNome", "Nome da filial", "departamentoPaiId", "Departamento superior",
                        "responsavelId", "Responsável", "responsavelNome", "Nome do responsável", "status", "ATIVO/INATIVO");
            }
            public Set<String> camposEditaveis() { return Set.of("codigo", "centroCusto"); }
            public Optional<Departamento> carregar(Long id) { return departamentos.findById(id); }
            public List<Long> ids(Long empresaId) { return departamentos.listar(empresaId).stream().map(Departamento::getId).toList(); }
            public Long empresaId(Departamento d) { return d.getEmpresa().getId(); }
            public Long id(Departamento d) { return d.getId(); }
            public String rotulo(Departamento d) { return d.getNome(); }
        };
    }

    AdaptadorEntidade<Cargo> cargo() {
        return new AdaptadorEntidade<>() {
            public EntidadeAutomacao entidade() { return EntidadeAutomacao.CARGO; }
            public Class<Cargo> tipo() { return Cargo.class; }
            public Map<String, Object> mapa(Cargo c) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", c.getId());
                m.put("empresaId", c.getEmpresa().getId());
                m.put("nome", c.getNome());
                m.put("cbo", c.getCbo());
                m.put("descricao", c.getDescricao());
                m.put("salarioMinimo", c.getSalarioMinimo());
                m.put("salarioMaximo", c.getSalarioMaximo());
                m.put("comissionado", c.isComissionado());
                m.put("departamentoId", c.getDepartamento() == null ? null : c.getDepartamento().getId());
                m.put("status", c.getStatus().name());
                return m;
            }
            public Map<String, String> campos() {
                return descricoes("id", "Código", "empresaId", "Empresa", "nome", "Nome", "cbo", "CBO", "descricao", "Descrição",
                        "salarioMinimo", "Piso salarial", "salarioMaximo", "Teto salarial", "comissionado", "Comissionado (true/false)",
                        "departamentoId", "Departamento", "status", "ATIVO/INATIVO");
            }
            public Set<String> camposEditaveis() { return Set.of("descricao", "comissionado"); }
            public Optional<Cargo> carregar(Long id) { return cargos.findById(id); }
            public List<Long> ids(Long empresaId) { return cargos.listar(empresaId).stream().map(Cargo::getId).toList(); }
            public Long empresaId(Cargo c) { return c.getEmpresa().getId(); }
            public Long id(Cargo c) { return c.getId(); }
            public String rotulo(Cargo c) { return c.getNome(); }
        };
    }
}
