package br.com.payroll.automacao;

import br.com.payroll.common.NaoEncontradoException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;

/** Registro dos adaptadores por entidade. */
@Component
public class Adaptadores {

    private final Map<EntidadeAutomacao, AdaptadorEntidade<?>> mapa = new EnumMap<>(EntidadeAutomacao.class);

    public Adaptadores(AdaptadoresOrganizacao organizacao, AdaptadorColaborador colaborador) {
        organizacao.todos().forEach(a -> mapa.put(a.entidade(), a));
        mapa.put(colaborador.entidade(), colaborador);
    }

    @SuppressWarnings("unchecked")
    public <T> AdaptadorEntidade<T> de(EntidadeAutomacao entidade) {
        return (AdaptadorEntidade<T>) mapa.get(entidade);
    }

    public Object carregar(EntidadeAutomacao entidade, Long id) {
        return de(entidade).carregar(id).orElseThrow(() -> new NaoEncontradoException(entidade.name(), id));
    }

    public Map<String, Object> mapa(EntidadeAutomacao entidade, Object obj) {
        return this.<Object>de(entidade).mapa(obj);
    }

    public Long empresaId(EntidadeAutomacao entidade, Object obj) {
        return this.<Object>de(entidade).empresaId(obj);
    }

    public Map<EntidadeAutomacao, AdaptadorEntidade<?>> todos() {
        return mapa;
    }
}
