package br.com.payroll.common;

import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Conversões JSON usadas nos campos texto (ações das automações, campos extras). */
@Component
public class JsonUtil {

    private static final TypeReference<List<Map<String, Object>>> LISTA = new TypeReference<>() {
    };
    private static final TypeReference<Map<String, Object>> MAPA = new TypeReference<>() {
    };

    private final ObjectMapper mapper;

    public JsonUtil(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public List<Map<String, Object>> lista(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        return mapper.readValue(json, LISTA);
    }

    public Map<String, Object> mapa(String json) {
        if (json == null || json.isBlank()) return new LinkedHashMap<>();
        return mapper.readValue(json, MAPA);
    }

    public String escrever(Object valor) {
        return valor == null ? null : mapper.writeValueAsString(valor);
    }
}
