package br.com.payroll.colaborador;

import br.com.payroll.seguranca.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/** Calcula a situação do colaborador a partir das datas (desligamento > afastamento > férias > ativo). */
@Service
public class SituacaoService {

    private final AfastamentoRepository afastamentos;
    private final FeriasRepository ferias;
    private final UsuarioRepository usuarios;

    public SituacaoService(AfastamentoRepository afastamentos, FeriasRepository ferias, UsuarioRepository usuarios) {
        this.afastamentos = afastamentos;
        this.ferias = ferias;
        this.usuarios = usuarios;
    }

    public Situacao calcular(Colaborador c, LocalDate hoje) {
        if (c.getDataDesligamento() != null && !c.getDataDesligamento().isAfter(hoje)) return Situacao.DESLIGADO;
        if (!afastamentos.sobrepostos(c.getId(), hoje, hoje, null).isEmpty()) return Situacao.AFASTADO;
        if (!ferias.sobrepostas(c.getId(), hoje, hoje).isEmpty()) return Situacao.FERIAS;
        return Situacao.ATIVO;
    }

    /** Recalcula e devolve true se mudou. Desligado perde o acesso ao sistema. */
    public boolean recalcular(Colaborador c, LocalDate hoje) {
        Situacao nova = calcular(c, hoje);
        if (nova == c.getSituacao()) return false;
        c.setSituacao(nova);
        if (nova == Situacao.DESLIGADO) {
            usuarios.findFirstByColaboradorIdAndAtivoTrue(c.getId()).ifPresent(u -> u.setAtivo(false));
        }
        return true;
    }
}
