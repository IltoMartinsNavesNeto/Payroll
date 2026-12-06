package br.com.payroll.automacao;

import br.com.payroll.colaborador.Colaborador;
import br.com.payroll.colaborador.ColaboradorRepository;
import br.com.payroll.colaborador.RegrasTrabalhistas;
import br.com.payroll.colaborador.Situacao;
import br.com.payroll.common.JsonUtil;
import br.com.payroll.common.RegraNegocioException;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Component
public class AdaptadorColaborador implements AdaptadorEntidade<Colaborador> {

    private static final Set<String> EDITAVEIS = Set.of("nomeSocial", "email", "telefone", "banco", "agencia", "conta", "chavePix");

    private final ColaboradorRepository repo;
    private final JsonUtil json;

    public AdaptadorColaborador(ColaboradorRepository repo, JsonUtil json) {
        this.repo = repo;
        this.json = json;
    }

    @Override
    public EntidadeAutomacao entidade() {
        return EntidadeAutomacao.COLABORADOR;
    }

    @Override
    public Class<Colaborador> tipo() {
        return Colaborador.class;
    }

    @Override
    public Map<String, Object> mapa(Colaborador c) {
        LocalDate hoje = LocalDate.now();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("matricula", c.getMatricula());
        m.put("nome", c.getNome());
        m.put("nomeSocial", c.getNomeSocial());
        m.put("cpf", c.getCpf());
        m.put("email", c.getEmail());
        m.put("telefone", c.getTelefone());
        m.put("dataNascimento", c.getDataNascimento());
        m.put("idade", c.getDataNascimento() == null ? null : RegrasTrabalhistas.idade(c.getDataNascimento(), hoje));
        m.put("aniversarioHoje", c.getDataNascimento() != null && c.getDataNascimento().getMonth() == hoje.getMonth()
                && c.getDataNascimento().getDayOfMonth() == hoje.getDayOfMonth());
        m.put("sexo", c.getSexo() == null ? null : c.getSexo().name());
        m.put("estadoCivil", c.getEstadoCivil() == null ? null : c.getEstadoCivil().name());
        m.put("dataAdmissao", c.getDataAdmissao());
        m.put("tempoEmpresaMeses", c.getDataAdmissao() == null ? null : RegrasTrabalhistas.mesesCompletos(c.getDataAdmissao(), hoje));
        m.put("tempoEmpresaAnos", c.getDataAdmissao() == null ? null : RegrasTrabalhistas.anosCompletos(c.getDataAdmissao(), hoje));
        m.put("tipoColaborador", c.getTipoColaborador() == null ? null : c.getTipoColaborador().name());
        m.put("tipoContrato", c.getTipoContrato() == null ? null : c.getTipoContrato().name());
        m.put("contratoExperiencia", c.isContratoExperiencia());
        m.put("fimExperiencia1", c.getFimExperiencia1());
        m.put("fimExperiencia2", c.getFimExperiencia2());
        LocalDate fimExp = proximoFimExperiencia(c, hoje);
        m.put("diasParaFimExperiencia", fimExp == null ? null : ChronoUnit.DAYS.between(hoje, fimExp));
        m.put("jornadaSemanal", c.getJornadaSemanal());
        m.put("salario", c.getSalario());
        m.put("situacao", c.getSituacao() == null ? null : c.getSituacao().name());
        m.put("ativo", c.getSituacao() != Situacao.DESLIGADO);
        m.put("dataDesligamento", c.getDataDesligamento());
        m.put("empresaId", c.getEmpresa() == null ? null : c.getEmpresa().getId());
        m.put("empresaNome", c.getEmpresa() == null ? null : c.getEmpresa().getNomeExibicao());
        m.put("filialId", c.getFilial() == null ? null : c.getFilial().getId());
        m.put("filialNome", c.getFilial() == null ? null : c.getFilial().getNome());
        m.put("departamentoId", c.getDepartamento() == null ? null : c.getDepartamento().getId());
        m.put("departamentoNome", c.getDepartamento() == null ? null : c.getDepartamento().getNome());
        m.put("cargoId", c.getCargo() == null ? null : c.getCargo().getId());
        m.put("cargoNome", c.getCargo() == null ? null : c.getCargo().getNome());
        m.put("cargoCbo", c.getCargo() == null ? null : c.getCargo().getCbo());
        m.put("gestorId", c.getGestor() == null ? null : c.getGestor().getId());
        m.put("gestorNome", c.getGestor() == null ? null : c.getGestor().getNome());
        m.put("cidade", c.getEndereco() == null ? null : c.getEndereco().getCidade());
        m.put("uf", c.getEndereco() == null ? null : c.getEndereco().getUf());
        m.put("extras", json.mapa(c.getCamposExtras()));
        return m;
    }

    private static LocalDate proximoFimExperiencia(Colaborador c, LocalDate hoje) {
        if (!c.isContratoExperiencia()) return null;
        if (c.getFimExperiencia1() != null && !c.getFimExperiencia1().isBefore(hoje)) return c.getFimExperiencia1();
        if (c.getFimExperiencia2() != null && !c.getFimExperiencia2().isBefore(hoje)) return c.getFimExperiencia2();
        return null;
    }

    @Override
    public Map<String, String> campos() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("id", "Código");
        m.put("matricula", "Matrícula");
        m.put("nome", "Nome");
        m.put("nomeSocial", "Nome social");
        m.put("cpf", "CPF (só dígitos)");
        m.put("email", "E-mail");
        m.put("telefone", "Telefone");
        m.put("dataNascimento", "Data de nascimento");
        m.put("idade", "Idade em anos");
        m.put("aniversarioHoje", "Faz aniversário hoje (true/false)");
        m.put("sexo", "MASCULINO, FEMININO, OUTRO, NAO_INFORMADO");
        m.put("estadoCivil", "Estado civil");
        m.put("dataAdmissao", "Data de admissão");
        m.put("tempoEmpresaMeses", "Meses de casa");
        m.put("tempoEmpresaAnos", "Anos de casa");
        m.put("tipoColaborador", "EMPREGADO, PARCEIRO, TERCEIRO, OUTRO");
        m.put("tipoContrato", "CLT_INDETERMINADO, CLT_DETERMINADO, CLT_INTERMITENTE, APRENDIZ, ESTAGIO, TEMPORARIO, PJ, AUTONOMO");
        m.put("contratoExperiencia", "Em contrato de experiência (true/false)");
        m.put("fimExperiencia1", "Fim do 1º período de experiência");
        m.put("fimExperiencia2", "Fim da prorrogação da experiência");
        m.put("diasParaFimExperiencia", "Dias até o próximo fim de experiência");
        m.put("jornadaSemanal", "Horas semanais");
        m.put("salario", "Salário atual");
        m.put("situacao", "ATIVO, FERIAS, AFASTADO, DESLIGADO");
        m.put("ativo", "Não desligado (true/false)");
        m.put("dataDesligamento", "Data de desligamento");
        m.put("empresaId", "Empresa");
        m.put("empresaNome", "Nome da empresa");
        m.put("filialId", "Filial");
        m.put("filialNome", "Nome da filial");
        m.put("departamentoId", "Departamento");
        m.put("departamentoNome", "Nome do departamento");
        m.put("cargoId", "Cargo");
        m.put("cargoNome", "Nome do cargo");
        m.put("cargoCbo", "CBO do cargo");
        m.put("gestorId", "Gestor");
        m.put("gestorNome", "Nome do gestor");
        m.put("cidade", "Cidade");
        m.put("uf", "UF");
        m.put("extras", "Campos personalizados: extras['chave']");
        return m;
    }

    @Override
    public Set<String> camposEditaveis() {
        Set<String> s = new LinkedHashSet<>(EDITAVEIS);
        s.add("extras.<chave>");
        return s;
    }

    @Override
    public void definir(Colaborador c, String campo, Object valor) {
        if (campo.startsWith("extras.")) {
            String chave = campo.substring("extras.".length());
            if (chave.isBlank()) throw new RegraNegocioException("Informe a chave do campo personalizado: extras.<chave>.");
            Map<String, Object> extras = json.mapa(c.getCamposExtras());
            if (valor == null) extras.remove(chave);
            else extras.put(chave, valor instanceof LocalDate d ? d.toString() : valor);
            c.setCamposExtras(json.escrever(extras));
            return;
        }
        if (!EDITAVEIS.contains(campo)) {
            throw new RegraNegocioException("O campo '" + campo + "' não pode ser alterado por automação. Permitidos: " + camposEditaveis());
        }
        AdaptadorEntidade.super.definir(c, campo, valor);
    }

    @Override
    public Optional<Colaborador> carregar(Long id) {
        return repo.findById(id);
    }

    @Override
    public List<Long> ids(Long empresaId) {
        return repo.ids(empresaId);
    }

    @Override
    public Long empresaId(Colaborador c) {
        return c.getEmpresa().getId();
    }

    @Override
    public Long id(Colaborador c) {
        return c.getId();
    }

    @Override
    public String rotulo(Colaborador c) {
        return c.getMatricula() + " - " + c.getNome();
    }
}
