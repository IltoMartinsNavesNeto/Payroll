package br.com.payroll;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Percorre a configuração e a operação do HCM pela API, contra PostgreSQL real:
 * empresa -> parâmetros -> filial -> departamento -> cargos -> admissões -> salário -> afastamento
 * -> desligamento, além de gatilhos, botões e ações agendadas.
 */
class HcmFluxoCompletoTest extends TesteComBanco {

    @Autowired
    Environment env;
    @Autowired
    ObjectMapper mapper;

    private RestClient http;

    record Resp(int status, JsonNode body) {
        String texto() {
            return body == null ? "" : body.toString();
        }
    }

    private Resp chamar(HttpMethod metodo, String uri, Object corpo, String token) {
        if (http == null) http = RestClient.builder().baseUrl("http://localhost:" + env.getProperty("local.server.port")).build();
        var req = http.method(metodo).uri(uri).contentType(MediaType.APPLICATION_JSON);
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (corpo != null) req.body(mapper.writeValueAsString(corpo));
        return req.exchange((rq, rs) -> {
            byte[] b = rs.getBody().readAllBytes();
            return new Resp(rs.getStatusCode().value(), b.length == 0 ? null : mapper.readTree(b));
        });
    }

    private Resp ok(HttpMethod m, String uri, Object corpo, String token) {
        Resp r = chamar(m, uri, corpo, token);
        assertTrue(r.status() >= 200 && r.status() < 300, () -> m + " " + uri + " -> " + r.status() + " " + r.texto());
        return r;
    }

    private void falha(HttpMethod m, String uri, Object corpo, String token, String trecho) {
        Resp r = chamar(m, uri, corpo, token);
        assertEquals(422, r.status(), () -> m + " " + uri + " devia falhar: " + r.texto());
        assertTrue(r.texto().contains(trecho), () -> "Mensagem esperada '" + trecho + "' em " + r.texto());
    }

    private String login(String email, String senha) {
        return ok(HttpMethod.POST, "/api/auth/login", Map.of("email", email, "senha", senha), null).body().get("token").asString();
    }

    private Map<String, Object> admissao(long empresa, long filial, Long dep, long cargo, Long gestor, String nome,
                                         String cpf, LocalDate nascimento, double salario, boolean experiencia) {
        var m = new java.util.HashMap<String, Object>();
        m.put("empresaId", empresa);
        m.put("filialId", filial);
        m.put("departamentoId", dep);
        m.put("cargoId", cargo);
        m.put("gestorId", gestor);
        m.put("nome", nome);
        m.put("cpf", cpf);
        m.put("dataNascimento", nascimento.toString());
        m.put("email", nome.toLowerCase().replace(' ', '.') + "@teste.local");
        m.put("dataAdmissao", LocalDate.now().minusDays(5).toString());
        m.put("tipoColaborador", "EMPREGADO");
        m.put("tipoContrato", "CLT_INDETERMINADO");
        m.put("contratoExperiencia", experiencia);
        m.put("jornadaSemanal", 44);
        m.put("salario", salario);
        return m;
    }

    @Test
    void fluxoCompleto() {
        LocalDate hoje = LocalDate.now();
        String admin = login("admin@teste.local", "Admin@12345");

        // ---------------- Empresa / parâmetros ----------------
        falha(HttpMethod.POST, "/api/empresas", Map.of("razaoSocial", "X", "cnpj", "11222333000180", "regimeTributario", "LUCRO_REAL"), admin, "CNPJ inválido");
        long empresa = ok(HttpMethod.POST, "/api/empresas", Map.of("razaoSocial", "Acme Indústria Ltda", "nomeFantasia", "Acme",
                "cnpj", "11.222.333/0001-81", "regimeTributario", "LUCRO_PRESUMIDO",
                "endereco", Map.of("cep", "01310-100", "cidade", "São Paulo", "uf", "SP")), admin).body().get("id").asLong();
        JsonNode filiais = ok(HttpMethod.GET, "/api/filiais?empresaId=" + empresa, null, admin).body();
        assertEquals(1, filiais.size());
        assertTrue(filiais.get(0).get("matriz").asBoolean());
        long matriz = filiais.get(0).get("id").asLong();

        @SuppressWarnings("unchecked")
        Map<String, Object> par = mapper.convertValue(ok(HttpMethod.GET, "/api/empresas/" + empresa + "/parametros", null, admin).body(), Map.class);
        par.put("jornadaMaximaClt", 50);
        falha(HttpMethod.PUT, "/api/empresas/" + empresa + "/parametros", par, admin, "44h");
        par.put("jornadaMaximaClt", 44);
        par.put("percentualReajusteSemAprovacao", 10);
        assertTrue(ok(HttpMethod.PUT, "/api/empresas/" + empresa + "/parametros", par, admin).body().get("revisado").asBoolean());

        // ---------------- Filial / departamento / cargos ----------------
        falha(HttpMethod.POST, "/api/filiais", Map.of("empresaId", empresa, "nome", "Outra", "cnpj", "99888777000100"), admin, "mesma raiz");
        ok(HttpMethod.POST, "/api/filiais", Map.of("empresaId", empresa, "nome", "Filial Campinas", "cnpj", "11222333000262"), admin);
        long ti = ok(HttpMethod.POST, "/api/departamentos", Map.of("empresaId", empresa, "nome", "Tecnologia", "centroCusto", "CC-100"), admin).body().get("id").asLong();
        long analista = ok(HttpMethod.POST, "/api/cargos", Map.of("empresaId", empresa, "nome", "Analista", "cbo", "2124-05",
                "salarioMinimo", 3000, "salarioMaximo", 8000), admin).body().get("id").asLong();
        long gerente = ok(HttpMethod.POST, "/api/cargos", Map.of("empresaId", empresa, "nome", "Gerente",
                "salarioMinimo", 8000, "salarioMaximo", 20000), admin).body().get("id").asLong();

        // ---------------- Admissões ----------------
        falha(HttpMethod.POST, "/api/colaboradores", admissao(empresa, matriz, ti, analista, null, "Menor Aprendiz",
                "12345678909", hoje.minusYears(15), 3500, false), admin, "Idade mínima");
        falha(HttpMethod.POST, "/api/colaboradores", admissao(empresa, matriz, ti, analista, null, "Abaixo Piso",
                "12345678909", hoje.minusYears(30), 2000, false), admin, "piso do cargo");
        JsonNode chefe = ok(HttpMethod.POST, "/api/colaboradores", admissao(empresa, matriz, ti, gerente, null, "Gerente Um",
                "98765432100", hoje.minusYears(40), 10000, false), admin).body();
        long chefeId = chefe.get("id").asLong();
        assertEquals("000001", chefe.get("matricula").asString());
        JsonNode ana = ok(HttpMethod.POST, "/api/colaboradores", admissao(empresa, matriz, ti, analista, chefeId, "Ana Analista",
                "12345678909", hoje.minusYears(28), 3500, true), admin).body();
        long anaId = ana.get("id").asLong();
        assertEquals(hoje.minusDays(5).plusDays(44).toString(), ana.get("fimExperiencia1").asString());
        falha(HttpMethod.POST, "/api/colaboradores", admissao(empresa, matriz, ti, analista, null, "Duplicada",
                "12345678909", hoje.minusYears(28), 3500, false), admin, "CPF");
        assertEquals(1, ok(HttpMethod.GET, "/api/colaboradores/" + anaId + "/periodos-aquisitivos", null, admin).body().size());

        // ---------------- Usuário RH e aprovação salarial ----------------
        ok(HttpMethod.POST, "/api/usuarios", Map.of("nome", "Rita RH", "email", "rh@teste.local", "papel", "RH",
                "empresaId", empresa, "senha", "Rh@123456"), admin);
        String rh = login("rh@teste.local", "Rh@123456");
        JsonNode pedido = ok(HttpMethod.POST, "/api/colaboradores/" + anaId + "/salarios", Map.of("salarioNovo", 5000,
                "dataVigencia", hoje.toString(), "motivo", "MERITO"), rh).body();
        assertEquals("PENDENTE_APROVACAO", pedido.get("status").asString());
        long pedidoId = pedido.get("id").asLong();
        falha(HttpMethod.POST, "/api/alteracoes-salariais/" + pedidoId + "/aprovar", null, rh, "não pode aprová-la");
        assertEquals("APLICADO", ok(HttpMethod.POST, "/api/alteracoes-salariais/" + pedidoId + "/aprovar", null, admin).body().get("status").asString());
        assertEquals(5000, ok(HttpMethod.GET, "/api/colaboradores/" + anaId, null, rh).body().get("salario").asDouble());
        falha(HttpMethod.POST, "/api/colaboradores/" + anaId + "/salarios", Map.of("salarioNovo", 4000,
                "dataVigencia", hoje.toString(), "motivo", "CORRECAO"), rh, "Redução salarial");

        // ---------------- Férias / afastamento / desligamento ----------------
        falha(HttpMethod.POST, "/api/colaboradores/" + anaId + "/ferias", Map.of("dataInicio", hoje.plusDays(40).toString(), "dias", 30), rh,
                "período aquisitivo");
        JsonNode afast = ok(HttpMethod.POST, "/api/colaboradores/" + anaId + "/afastamentos", Map.of("tipo", "DOENCA",
                "dataInicio", hoje.toString(), "dataFim", hoje.plusDays(19).toString()), rh).body();
        assertTrue(afast.get("encaminhadoInss").asBoolean());
        assertEquals("AFASTADO", ok(HttpMethod.GET, "/api/colaboradores/" + anaId, null, rh).body().get("situacao").asString());
        falha(HttpMethod.POST, "/api/colaboradores/" + chefeId + "/desligamento", Map.of("dataDesligamento", hoje.toString(),
                "motivo", "SEM_JUSTA_CAUSA", "avisoPrevio", "INDENIZADO"), rh, "gestor de 1");
        falha(HttpMethod.POST, "/api/colaboradores/" + anaId + "/desligamento", Map.of("dataDesligamento", hoje.toString(),
                "motivo", "SEM_JUSTA_CAUSA", "avisoPrevio", "INDENIZADO"), rh, "afastado");

        // ---------------- Gatilho ANTES (bloqueio) ----------------
        ok(HttpMethod.POST, "/api/automacao/gatilhos", Map.of("nome", "Teto de admissão", "entidade", "COLABORADOR",
                "evento", "ADMITIR", "momento", "ANTES", "condicao", "salario > 15000", "ativo", true,
                "acoes", List.of(Map.of("tipo", "BLOQUEAR", "mensagem", "Admissão de {{nome}} acima de 15 mil exige diretoria."))), rh);
        falha(HttpMethod.POST, "/api/colaboradores", admissao(empresa, matriz, ti, gerente, null, "Diretor Caro",
                "11144477735", hoje.minusYears(45), 16000, false), rh, "Admissão de Diretor Caro acima de 15 mil");
        JsonNode bloqueios = ok(HttpMethod.GET, "/api/automacao/execucoes?status=BLOQUEADO", null, rh).body();
        assertEquals(1, bloqueios.get("page").get("totalElements").asInt());

        // ---------------- Gatilho DEPOIS (notificação) ----------------
        ok(HttpMethod.POST, "/api/automacao/gatilhos", Map.of("nome", "Avisar RH de reajuste", "entidade", "COLABORADOR",
                "evento", "ALTERAR_SALARIO", "momento", "DEPOIS", "ativo", true,
                "acoes", List.of(Map.of("tipo", "NOTIFICAR", "destino", "PAPEL", "papel", "RH",
                        "titulo", "Reajuste de {{nome}}", "mensagem", "Novo salário {{dados.salarioNovo}} ({{dados.percentual}}%)"))), admin);
        ok(HttpMethod.POST, "/api/colaboradores/" + chefeId + "/salarios", Map.of("salarioNovo", 11000,
                "dataVigencia", hoje.toString(), "motivo", "REAJUSTE"), admin);
        JsonNode notifs = ok(HttpMethod.GET, "/api/notificacoes", null, rh).body();
        assertTrue(notifs.toString().contains("Reajuste de Gerente Um"), notifs::toString);

        // ---------------- Botão personalizado ----------------
        long botao = ok(HttpMethod.POST, "/api/automacao/botoes", Map.of("nome", "Pedir exame", "entidade", "COLABORADOR",
                "condicaoVisibilidade", "situacao == 'ATIVO'", "papeis", "ADMIN,RH", "ativo", true,
                "acoes", List.of(Map.of("tipo", "CRIAR_TAREFA", "titulo", "Exame periódico de {{nome}}", "papel", "RH", "prazoDias", 10))), rh)
                .body().get("id").asLong();
        JsonNode disponiveis = ok(HttpMethod.GET, "/api/automacao/botoes/disponiveis?entidade=COLABORADOR&registroId=" + chefeId, null, rh).body();
        assertTrue(disponiveis.toString().contains("Pedir exame"));
        // Ana está AFASTADA: o botão não aparece
        assertFalse(ok(HttpMethod.GET, "/api/automacao/botoes/disponiveis?entidade=COLABORADOR&registroId=" + anaId, null, rh).body()
                .toString().contains("Pedir exame"));
        assertTrue(ok(HttpMethod.POST, "/api/automacao/botoes/" + botao + "/executar/" + chefeId, null, rh).body().get("sucesso").asBoolean());
        assertTrue(ok(HttpMethod.GET, "/api/tarefas/minhas", null, rh).body().toString().contains("Exame periódico de Gerente Um"));

        // ---------------- Ação agendada por registro ----------------
        long agenda = ok(HttpMethod.POST, "/api/automacao/agendamentos", Map.of("nome", "Marcar revisados", "cron", "0 0 6 * * *",
                "entidade", "COLABORADOR", "filtro", "salario > 1000 and ativo", "ativo", true,
                "acoes", List.of(Map.of("tipo", "ATUALIZAR_CAMPO", "campo", "extras.revisado", "valor", "sim"))), rh).body().get("id").asLong();
        JsonNode exec = ok(HttpMethod.POST, "/api/automacao/agendamentos/" + agenda + "/executar", null, rh).body();
        assertEquals("SUCESSO", exec.get("ultimoStatus").asString(), exec::toString);
        assertEquals("sim", ok(HttpMethod.GET, "/api/colaboradores/" + chefeId, null, rh).body().get("camposExtras").get("revisado").asString());
        falha(HttpMethod.POST, "/api/automacao/agendamentos", Map.of("nome", "Cron ruim", "cron", "todo dia",
                "entidade", "COLABORADOR", "acoes", List.of(Map.of("tipo", "NOTIFICAR", "titulo", "x"))), rh, "Cron inválido");

        // ---------------- Rotinas do sistema ----------------
        for (JsonNode a : ok(HttpMethod.GET, "/api/automacao/agendamentos", null, admin).body()) {
            if (a.get("sistema").asBoolean()) {
                JsonNode r = ok(HttpMethod.POST, "/api/automacao/agendamentos/" + a.get("id").asLong() + "/executar", null, admin).body();
                assertEquals("SUCESSO", r.get("ultimoStatus").asString(), r::toString);
            }
        }

        // ---------------- Desligamento válido ----------------
        JsonNode desl = ok(HttpMethod.POST, "/api/colaboradores/" + anaId + "/desligamento", Map.of("dataDesligamento", hoje.toString(),
                "motivo", "PEDIDO_DEMISSAO", "avisoPrevio", "TRABALHADO"), rh).body();
        assertEquals(hoje.plusDays(10).toString(), desl.get("prazoPagamento").asString());
        assertEquals("DESLIGADO", ok(HttpMethod.GET, "/api/colaboradores/" + anaId, null, rh).body().get("situacao").asString());

        // ---------------- Painel, checklist, teste de expressão, isolamento ----------------
        assertTrue(ok(HttpMethod.GET, "/api/painel", null, rh).body().get("ativos").asLong() >= 1);
        JsonNode cfg = ok(HttpMethod.GET, "/api/configuracao/status", null, rh).body();
        assertTrue(cfg.get("concluidos").asInt() >= 6, cfg::toString);
        JsonNode teste = ok(HttpMethod.POST, "/api/automacao/testar", Map.of("entidade", "COLABORADOR", "registroId", chefeId,
                "expressao", "salario > 10000 and cargoNome == 'Gerente'"), rh).body();
        assertTrue(teste.get("resultado").asBoolean(), teste::toString);

        long outra = ok(HttpMethod.POST, "/api/empresas", Map.of("razaoSocial", "Outra SA", "cnpj", "99888777000100",
                "regimeTributario", "LUCRO_REAL"), admin).body().get("id").asLong();
        assertEquals(403, chamar(HttpMethod.GET, "/api/empresas/" + outra, null, rh).status());
        assertEquals(403, chamar(HttpMethod.POST, "/api/empresas", Map.of("razaoSocial", "X", "cnpj", "11222333000181",
                "regimeTributario", "MEI"), rh).status());
        assertEquals(401, chamar(HttpMethod.GET, "/api/colaboradores", null, null).status());
    }
}
