package br.com.payroll.colaborador;

import br.com.payroll.automacao.EntidadeAutomacao;
import br.com.payroll.colaborador.ColaboradorDto.CampoRequisicao;
import br.com.payroll.colaborador.ColaboradorDto.CampoResposta;
import br.com.payroll.common.AcessoNegadoException;
import br.com.payroll.common.NaoEncontradoException;
import br.com.payroll.common.RegraNegocioException;
import br.com.payroll.common.Texto;
import br.com.payroll.seguranca.ContextoSeguranca;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class CampoPersonalizadoService {

    private final CampoPersonalizadoRepository repo;
    private final ContextoSeguranca ctx;

    public CampoPersonalizadoService(CampoPersonalizadoRepository repo, ContextoSeguranca ctx) {
        this.repo = repo;
        this.ctx = ctx;
    }

    @Transactional(readOnly = true)
    public List<CampoResposta> listar(Long empresaId) {
        return repo.listar(ctx.filtroEmpresa(empresaId)).stream().map(CampoResposta::de).toList();
    }

    @Transactional(readOnly = true)
    public List<CampoResposta> ativos(EntidadeAutomacao entidade, Long empresaId) {
        ctx.exigirEmpresa(empresaId);
        return repo.daEmpresa(entidade, empresaId).stream().filter(CampoPersonalizado::isAtivo).map(CampoResposta::de).toList();
    }

    @Transactional
    public CampoResposta salvar(Long id, CampoRequisicao req) {
        CampoPersonalizado c = id == null ? new CampoPersonalizado()
                : repo.findById(id).orElseThrow(() -> new NaoEncontradoException("Campo personalizado", id));
        Long empresaId = ctx.isAdmin() ? req.empresaId() : ctx.empresaId();
        if (id != null) exigirEdicao(c);
        if (repo.chaveEmUso(req.entidade(), req.chave(), empresaId, id)) {
            throw new RegraNegocioException("Já existe campo com a chave '" + req.chave() + "'.");
        }
        if (req.tipo() == TipoCampo.LISTA && Texto.lista(req.opcoes()).isEmpty()) {
            throw new RegraNegocioException("Campos do tipo LISTA precisam de opções separadas por vírgula.");
        }
        c.setEmpresaId(empresaId);
        c.setEntidade(req.entidade());
        c.setChave(req.chave());
        c.setRotulo(req.rotulo().trim());
        c.setTipo(req.tipo());
        c.setOpcoes(Texto.limpo(req.opcoes()));
        c.setObrigatorio(req.obrigatorio());
        if (req.ativo() != null) c.setAtivo(req.ativo());
        c.setOrdem(req.ordem() == null ? 0 : req.ordem());
        return CampoResposta.de(repo.save(c));
    }

    @Transactional
    public void excluir(Long id) {
        CampoPersonalizado c = repo.findById(id).orElseThrow(() -> new NaoEncontradoException("Campo personalizado", id));
        exigirEdicao(c);
        repo.delete(c);
    }

    private void exigirEdicao(CampoPersonalizado c) {
        if (c.getEmpresaId() == null && !ctx.isAdmin()) throw new AcessoNegadoException("Somente administradores alteram campos globais.");
        if (c.getEmpresaId() != null) ctx.exigirEmpresa(c.getEmpresaId());
    }

    /** Valida e normaliza os valores conforme a definição dos campos ativos da empresa. */
    public Map<String, Object> validar(EntidadeAutomacao entidade, Long empresaId, Map<String, Object> valores) {
        Map<String, Object> entrada = valores == null ? Map.of() : valores;
        Map<String, Object> saida = new LinkedHashMap<>();
        for (CampoPersonalizado campo : repo.daEmpresa(entidade, empresaId)) {
            if (!campo.isAtivo()) continue;
            Object v = entrada.get(campo.getChave());
            boolean vazio = v == null || (v instanceof String s && s.isBlank());
            if (vazio) {
                if (campo.isObrigatorio()) throw new RegraNegocioException("Campo obrigatório não informado: " + campo.getRotulo());
                continue;
            }
            saida.put(campo.getChave(), converter(campo, v));
        }
        return saida;
    }

    private Object converter(CampoPersonalizado campo, Object v) {
        String texto = String.valueOf(v).trim();
        try {
            return switch (campo.getTipo()) {
                case TEXTO -> texto;
                case NUMERO -> new BigDecimal(texto.replace(",", "."));
                case DATA -> LocalDate.parse(texto).toString();
                case BOOLEANO -> v instanceof Boolean b ? b : Boolean.parseBoolean(texto);
                case LISTA -> {
                    Set<String> opcoes = Texto.lista(campo.getOpcoes());
                    if (!opcoes.contains(texto)) {
                        throw new RegraNegocioException(campo.getRotulo() + ": valor deve ser um de " + opcoes);
                    }
                    yield texto;
                }
            };
        } catch (NumberFormatException | DateTimeParseException e) {
            throw new RegraNegocioException(campo.getRotulo() + ": valor inválido para o tipo " + campo.getTipo() + ".");
        }
    }
}
