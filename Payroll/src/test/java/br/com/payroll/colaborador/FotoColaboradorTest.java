package br.com.payroll.colaborador;

import br.com.payroll.TesteComBanco;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Envio, leitura e remoção da foto do colaborador, com validação do tipo real do arquivo. */
class FotoColaboradorTest extends TesteComBanco {

    @Autowired
    Environment env;
    @Autowired
    ObjectMapper mapper;

    record Resp(int status, byte[] corpo, String tipo) {
        JsonNode json(ObjectMapper m) {
            return corpo.length == 0 ? null : m.readTree(corpo);
        }
    }

    private RestClient http() {
        return RestClient.builder().baseUrl("http://localhost:" + env.getProperty("local.server.port")).build();
    }

    private Resp json(String metodo, String uri, Object corpo, String token) {
        var req = http().method(org.springframework.http.HttpMethod.valueOf(metodo)).uri(uri).contentType(MediaType.APPLICATION_JSON);
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (corpo != null) req.body(mapper.writeValueAsString(corpo));
        return req.exchange((rq, rs) -> new Resp(rs.getStatusCode().value(), rs.getBody().readAllBytes(),
                rs.getHeaders().getFirst("Content-Type")));
    }

    private Resp enviar(long id, byte[] bytes, String token) {
        var form = new LinkedMultiValueMap<String, Object>();
        form.add("arquivo", new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return "foto.bin";
            }
        });
        return http().put().uri("/api/colaboradores/" + id + "/foto").header("Authorization", "Bearer " + token)
                .contentType(MediaType.MULTIPART_FORM_DATA).body(form)
                .exchange((rq, rs) -> new Resp(rs.getStatusCode().value(), rs.getBody().readAllBytes(), null));
    }

    private JsonNode ok(Resp r) {
        assertTrue(r.status() >= 200 && r.status() < 300, () -> r.status() + " " + new String(r.corpo()));
        return r.json(mapper);
    }

    @Test
    void identificaTipoPelosBytes() {
        assertEquals("image/jpeg", FotoService.tipoImagem(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00}));
        assertEquals("image/png", FotoService.tipoImagem(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0}));
        assertEquals("image/webp", FotoService.tipoImagem("RIFF0000WEBPVP8 ".getBytes()));
        assertNull(FotoService.tipoImagem("<svg onload=alert(1)>".getBytes()));
        assertNull(FotoService.tipoImagem(new byte[0]));
    }

    @Test
    void enviaLeERemoveFoto() {
        String token = ok(json("POST", "/api/auth/login", Map.of("email", "admin@teste.local", "senha", "Admin@12345"), null))
                .get("token").asString();
        long empresa = ok(json("POST", "/api/empresas", Map.of("razaoSocial", "Foto Teste Ltda", "cnpj", "12345678000195",
                "regimeTributario", "SIMPLES_NACIONAL"), token)).get("id").asLong();
        long filial = ok(json("GET", "/api/filiais?empresaId=" + empresa, null, token)).get(0).get("id").asLong();
        long cargo = ok(json("POST", "/api/cargos", Map.of("empresaId", empresa, "nome", "Assistente"), token)).get("id").asLong();
        var adm = new HashMap<String, Object>(Map.of("empresaId", empresa, "filialId", filial, "cargoId", cargo,
                "nome", "Ana Foto", "cpf", "39053344705", "dataNascimento", "1995-03-02", "email", "ana@teste.local",
                "dataAdmissao", LocalDate.now().minusDays(2).toString(), "tipoColaborador", "EMPREGADO", "tipoContrato", "CLT_INDETERMINADO"));
        adm.put("jornadaSemanal", 44);
        adm.put("salario", 3000);
        long id = ok(json("POST", "/api/colaboradores", adm, token)).get("id").asLong();

        // sem foto
        assertEquals(404, json("GET", "/api/colaboradores/" + id + "/foto", null, token).status());

        // arquivo que não é imagem é recusado mesmo se o nome/tipo disser o contrário
        Resp ruim = enviar(id, "<html><script>alert(1)</script></html>".getBytes(), token);
        assertEquals(422, ruim.status());
        assertTrue(new String(ruim.corpo()).contains("Formato não suportado"));

        // PNG válido (cabeçalho mínimo)
        byte[] png = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4};
        long versao = ok(enviar(id, png, token)).get("fotoVersao").asLong();
        assertTrue(versao > 0);

        Resp foto = json("GET", "/api/colaboradores/" + id + "/foto", null, token);
        assertEquals(200, foto.status());
        assertTrue(foto.tipo().startsWith("image/png"));
        assertArrayEquals(png, foto.corpo());

        assertEquals(versao, ok(json("GET", "/api/colaboradores/" + id, null, token)).get("fotoVersao").asLong());
        JsonNode lista = ok(json("GET", "/api/colaboradores?empresaId=" + empresa, null, token)).get("content");
        assertEquals(versao, lista.get(0).get("fotoVersao").asLong());

        // sem autenticação não lê
        assertEquals(401, json("GET", "/api/colaboradores/" + id + "/foto", null, null).status());

        // remover
        assertEquals(204, json("DELETE", "/api/colaboradores/" + id + "/foto", null, token).status());
        assertEquals(404, json("GET", "/api/colaboradores/" + id + "/foto", null, token).status());
        assertTrue(ok(json("GET", "/api/colaboradores/" + id, null, token)).get("fotoVersao").isNull());
    }
}
