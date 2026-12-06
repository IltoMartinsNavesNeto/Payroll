package br.com.payroll.automacao;

import br.com.payroll.common.RegraNegocioException;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.PropertyAccessorFactory;
import org.springframework.format.support.DefaultFormattingConversionService;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Faz a ponte entre uma entidade de negócio e o motor de automação:
 * expõe os campos usados nas condições/modelos e os campos que ATUALIZAR_CAMPO pode alterar.
 */
public interface AdaptadorEntidade<T> {

    DefaultFormattingConversionService CONVERSAO = new DefaultFormattingConversionService();

    EntidadeAutomacao entidade();

    Class<T> tipo();

    /** Campos disponíveis nas expressões e modelos {{campo}} (valores simples: texto, número, data, booleano). */
    Map<String, Object> mapa(T obj);

    /** Descrição dos campos para a tela de automações. */
    Map<String, String> campos();

    /** Campos que as automações podem alterar (lista fechada por segurança). */
    Set<String> camposEditaveis();

    Optional<T> carregar(Long id);

    List<Long> ids(Long empresaId);

    Long empresaId(T obj);

    Long id(T obj);

    String rotulo(T obj);

    default void definir(T obj, String campo, Object valor) {
        if (!camposEditaveis().contains(campo)) {
            throw new RegraNegocioException("O campo '" + campo + "' não pode ser alterado por automação. Permitidos: " + camposEditaveis());
        }
        BeanWrapper bw = PropertyAccessorFactory.forBeanPropertyAccess(obj);
        bw.setConversionService(CONVERSAO);
        bw.setPropertyValue(campo, valor);
    }
}
