package br.com.payroll.automacao;

import br.com.payroll.common.RegraNegocioException;
import br.com.payroll.common.Texto;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionException;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.DataBindingPropertyAccessor;
import org.springframework.expression.spel.support.MapAccessor;
import org.springframework.expression.spel.support.SimpleEvaluationContext;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Avalia condições e valores das automações com SpEL em modo restrito (SimpleEvaluationContext):
 * sem acesso a classes, construtores, beans ou escrita. Exemplos:
 * <pre>
 *   salario > 5000 and tipoContrato == 'CLT_INDETERMINADO'
 *   dados.percentual > 15
 *   anterior?.cargoId != cargoId
 *   extras['tamanhoCamiseta'] == 'G'
 *   dataAdmissao.isBefore(hoje.minusYears(5))
 * </pre>
 */
@Component
public class AvaliadorExpressao {

    private static final Pattern MARCADOR = Pattern.compile("\\{\\{\\s*([\\w.\\[\\]']+)\\s*}}");
    private static final DateTimeFormatter BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ExpressionParser parser = new SpelExpressionParser();
    private final Map<String, Expression> cache = new ConcurrentHashMap<>();

    public void validarSintaxe(String expressao) {
        if (Texto.vazio(expressao)) return;
        try {
            parser.parseExpression(expressao);
        } catch (ExpressionException e) {
            throw new RegraNegocioException("Expressão inválida '" + expressao + "': " + e.getMessage());
        }
    }

    public Object avaliar(String expressao, Map<String, Object> raiz) {
        Expression exp = cache.computeIfAbsent(expressao, parser::parseExpression);
        EvaluationContext ctx = SimpleEvaluationContext
                .forPropertyAccessors(new MapAccessor(false), DataBindingPropertyAccessor.forReadOnlyAccess())
                .withInstanceMethods()
                .withAssignmentDisabled()
                .build();
        ctx.setVariable("hoje", LocalDate.now());
        try {
            return exp.getValue(ctx, raiz);
        } catch (ExpressionException e) {
            throw new RegraNegocioException("Erro ao avaliar '" + expressao + "': " + e.getMessage());
        }
    }

    /** Condição vazia = verdadeira. */
    public boolean condicao(String expressao, Map<String, Object> raiz) {
        if (Texto.vazio(expressao)) return true;
        Object r = avaliar(expressao, raiz);
        if (r instanceof Boolean b) return b;
        throw new RegraNegocioException("A condição '" + expressao + "' não retornou verdadeiro/falso (retornou " + r + ").");
    }

    /** Substitui {{campo}} e {{dados.campo}} pelos valores do contexto. */
    public String modelo(String texto, Map<String, Object> raiz) {
        if (texto == null) return null;
        Matcher m = MARCADOR.matcher(texto);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            Object v = caminho(m.group(1), raiz);
            m.appendReplacement(sb, Matcher.quoteReplacement(formatar(v)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** Valor de ação: "=expr" é avaliado; texto comum passa pelo modelo. */
    public Object valor(Object bruto, Map<String, Object> raiz) {
        if (bruto instanceof String s) {
            if (s.startsWith("=")) return avaliar(s.substring(1), raiz);
            return modelo(s, raiz);
        }
        return bruto;
    }

    @SuppressWarnings("unchecked")
    private static Object caminho(String caminho, Map<String, Object> raiz) {
        Object atual = raiz;
        for (String parte : caminho.replace("['", ".").replace("']", "").split("\\.")) {
            if (!(atual instanceof Map)) return null;
            atual = ((Map<String, Object>) atual).get(parte);
        }
        return atual;
    }

    public static String formatar(Object v) {
        if (v == null) return "";
        if (v instanceof LocalDate d) return d.format(BR);
        if (v instanceof BigDecimal b) return b.toPlainString();
        return String.valueOf(v);
    }
}
