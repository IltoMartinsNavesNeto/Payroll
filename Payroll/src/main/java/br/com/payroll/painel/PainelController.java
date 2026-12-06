package br.com.payroll.painel;

import br.com.payroll.automacao.EmailService;
import br.com.payroll.automacao.GatilhoRepository;
import br.com.payroll.automacao.TarefaRepository;
import br.com.payroll.colaborador.*;
import br.com.payroll.common.Status;
import br.com.payroll.organizacao.*;
import br.com.payroll.seguranca.ContextoSeguranca;
import br.com.payroll.seguranca.Papel;
import br.com.payroll.seguranca.UsuarioRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/** Indicadores do painel e checklist de configuração inicial. */
@RestController
@RequestMapping("/api")
@PreAuthorize("hasAnyRole('ADMIN','RH','GESTOR')")
public class PainelController {

    private final ColaboradorRepository colaboradores;
    private final PeriodoAquisitivoRepository periodos;
    private final FeriasRepository ferias;
    private final HistoricoSalarialRepository historico;
    private final EmpresaRepository empresas;
    private final EmpresaParametrosRepository parametros;
    private final FilialRepository filiais;
    private final DepartamentoRepository departamentos;
    private final CargoRepository cargos;
    private final FeriadoRepository feriados;
    private final UsuarioRepository usuarios;
    private final GatilhoRepository gatilhos;
    private final CampoPersonalizadoRepository campos;
    private final TarefaRepository tarefas;
    private final EmailService emails;
    private final ContextoSeguranca ctx;

    public PainelController(ColaboradorRepository colaboradores, PeriodoAquisitivoRepository periodos, FeriasRepository ferias,
                            HistoricoSalarialRepository historico, EmpresaRepository empresas,
                            EmpresaParametrosRepository parametros, FilialRepository filiais,
                            DepartamentoRepository departamentos, CargoRepository cargos, FeriadoRepository feriados,
                            UsuarioRepository usuarios, GatilhoRepository gatilhos, CampoPersonalizadoRepository campos,
                            TarefaRepository tarefas, EmailService emails, ContextoSeguranca ctx) {
        this.colaboradores = colaboradores;
        this.periodos = periodos;
        this.ferias = ferias;
        this.historico = historico;
        this.empresas = empresas;
        this.parametros = parametros;
        this.filiais = filiais;
        this.departamentos = departamentos;
        this.cargos = cargos;
        this.feriados = feriados;
        this.usuarios = usuarios;
        this.gatilhos = gatilhos;
        this.campos = campos;
        this.tarefas = tarefas;
        this.emails = emails;
        this.ctx = ctx;
    }

    public record Indicador(String rotulo, long valor) {
    }

    public record Painel(Map<String, Long> porSituacao, long ativos, long admissoesMes, long desligamentosMes,
                         long experienciasVencendo30d, long feriasVencendo60d, long feriasProximos30d,
                         long alteracoesPendentes, long tarefasAbertas, BigDecimal folhaBase,
                         List<Indicador> porFilial, List<Indicador> porDepartamento) {
    }

    @GetMapping("/painel")
    @Transactional(readOnly = true)
    public Painel painel(@RequestParam(required = false) Long empresaId) {
        Long e = ctx.filtroEmpresa(empresaId);
        LocalDate hoje = LocalDate.now();
        LocalDate inicioMes = hoje.withDayOfMonth(1);
        LocalDate fimMes = hoje.withDayOfMonth(hoje.lengthOfMonth());
        Map<String, Long> situacoes = new LinkedHashMap<>();
        for (Situacao s : Situacao.values()) situacoes.put(s.name(), 0L);
        colaboradores.porSituacao(e).forEach(r -> situacoes.put(((Situacao) r[0]).name(), (Long) r[1]));
        long ativos = situacoes.entrySet().stream().filter(x -> !x.getKey().equals("DESLIGADO")).mapToLong(Map.Entry::getValue).sum();
        long experiencias = colaboradores.experienciasVencendo(hoje, hoje.plusDays(30)).stream()
                .filter(c -> e == null || c.getEmpresa().getId().equals(e)).count();
        return new Painel(situacoes, ativos,
                colaboradores.admissoesEntre(e, inicioMes, fimMes),
                colaboradores.desligamentosEntre(e, inicioMes, fimMes),
                experiencias,
                periodos.contarVencendoAte(e, hoje.plusDays(60)),
                ferias.programadasEntre(e, hoje, hoje.plusDays(30)),
                historico.pendentes(e).size(),
                tarefas.listar(e, "ABERTA").size(),
                colaboradores.folhaBase(e),
                indicadores(colaboradores.porFilial(e)),
                indicadores(colaboradores.porDepartamento(e)));
    }

    private static List<Indicador> indicadores(List<Object[]> linhas) {
        return linhas.stream().map(r -> new Indicador(String.valueOf(r[0]), (Long) r[1])).toList();
    }

    // ------------------------------------------------------------------ checklist de configuração

    public record Passo(int ordem, String titulo, String descricao, String rota, boolean concluido, boolean opcional) {
    }

    public record Configuracao(Long empresaId, String empresaNome, int concluidos, int total, List<Passo> passos) {
    }

    @GetMapping("/configuracao/status")
    @Transactional(readOnly = true)
    public Configuracao status(@RequestParam(required = false) Long empresaId) {
        Long e = ctx.filtroEmpresa(empresaId);
        Empresa empresa = e != null ? empresas.findById(e).orElse(null)
                : empresas.findAllByOrderByRazaoSocial().stream().findFirst().orElse(null);
        Long id = empresa == null ? null : empresa.getId();
        List<Passo> passos = new ArrayList<>();
        passos.add(new Passo(1, "Cadastrar a empresa",
                "Razão social, CNPJ e regime tributário. A matriz e os parâmetros de RH são criados automaticamente.",
                "/empresas", empresa != null, false));
        passos.add(new Passo(2, "Revisar os parâmetros de RH",
                "Salário mínimo vigente, jornadas, experiência (45+45), limite de reajuste sem aprovação, Empresa Cidadã, alertas e prefixo de matrícula.",
                "/empresas", id != null && parametros.findById(id).map(EmpresaParametros::isRevisado).orElse(false), false));
        passos.add(new Passo(3, "Cadastrar as filiais",
                "Cada estabelecimento com CNPJ próprio (mesma raiz da empresa). A matriz já existe.",
                "/filiais", id != null && filiais.countByEmpresaIdAndStatus(id, Status.ATIVO) > 1, true));
        passos.add(new Passo(4, "Cadastrar departamentos",
                "Estrutura organizacional, centro de custo e hierarquia (departamento superior).",
                "/departamentos", id != null && departamentos.countByEmpresaIdAndStatus(id, Status.ATIVO) > 0, false));
        passos.add(new Passo(5, "Cadastrar cargos com CBO e faixa salarial",
                "O piso/teto do cargo é validado na admissão, promoção e reajuste.",
                "/cargos", id != null && cargos.comFaixaSalarial(id) > 0, false));
        passos.add(new Passo(6, "Cadastrar feriados móveis e locais do ano",
                "Os nacionais fixos já vêm prontos. Inclua Carnaval, Sexta-feira Santa, Corpus Christi e feriados municipais/estaduais (usados na regra de início de férias).",
                "/feriados", id != null && feriados.countByEmpresaId(id) > 0, false));
        passos.add(new Passo(7, "Criar os usuários de RH e gestores",
                "Usuários RH operam a empresa; gestores consultam e usam botões liberados. Vincule o gestor ao seu colaborador para receber avisos.",
                "/usuarios", id != null && usuarios.countByEmpresaIdAndPapelAndAtivoTrue(id, Papel.RH) > 0, false));
        passos.add(new Passo(8, "Criar campos personalizados (opcional)",
                "Campos extras na ficha do colaborador (ex.: tamanho de uniforme, matrícula no sindicato).",
                "/campos", id != null && !campos.daEmpresa(br.com.payroll.automacao.EntidadeAutomacao.COLABORADOR, id).isEmpty(), true));
        passos.add(new Passo(9, "Revisar e ativar as automações",
                "Ative os exemplos de gatilhos e botões ou crie os seus; ajuste o horário das ações agendadas.",
                "/automacoes", gatilhos.countByAtivoTrue() > 0, false));
        passos.add(new Passo(10, "Configurar o SMTP (opcional)",
                "Sem SMTP, os e-mails das automações ficam na fila. Defina MAIL_HOST, MAIL_USER e MAIL_PASSWORD.",
                "/automacoes", emails.configurado(), true));
        passos.add(new Passo(11, "Admitir o primeiro colaborador",
                "A admissão valida CPF, idade, jornada, salário mínimo e faixa do cargo, gera matrícula e o período aquisitivo de férias.",
                "/colaboradores", id != null && colaboradores.countByEmpresaId(id) > 0, false));
        int feitos = (int) passos.stream().filter(Passo::concluido).count();
        return new Configuracao(id, empresa == null ? null : empresa.getNomeExibicao(), feitos, passos.size(), passos);
    }
}
