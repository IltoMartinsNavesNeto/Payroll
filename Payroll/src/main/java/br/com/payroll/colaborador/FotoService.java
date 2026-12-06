package br.com.payroll.colaborador;

import br.com.payroll.common.NaoEncontradoException;
import br.com.payroll.common.RegraNegocioException;
import br.com.payroll.seguranca.ContextoSeguranca;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;

/** Foto do colaborador: valida o tipo real do arquivo (assinatura dos bytes) e o tamanho. */
@Service
public class FotoService {

    /** Limite após o recorte feito no navegador (512×512 JPEG fica bem abaixo disso). */
    static final int TAMANHO_MAXIMO = 2 * 1024 * 1024;

    private final ColaboradorFotoRepository repo;
    private final Colaboradores colaboradores;
    private final ContextoSeguranca ctx;

    public FotoService(ColaboradorFotoRepository repo, Colaboradores colaboradores, ContextoSeguranca ctx) {
        this.repo = repo;
        this.colaboradores = colaboradores;
        this.ctx = ctx;
    }

    public record Foto(byte[] conteudo, String tipo, Long versao) {
    }

    @Transactional
    public long salvar(Long colaboradorId, byte[] bytes) {
        Colaborador c = colaboradores.carregar(colaboradorId);
        if (bytes == null || bytes.length == 0) throw new RegraNegocioException("Envie uma imagem.");
        if (bytes.length > TAMANHO_MAXIMO) throw new RegraNegocioException("A foto deve ter no máximo 2 MB.");
        String tipo = tipoImagem(bytes);
        if (tipo == null) throw new RegraNegocioException("Formato não suportado. Use JPG, PNG ou WebP.");
        ColaboradorFoto f = repo.findById(colaboradorId).orElseGet(ColaboradorFoto::new);
        f.setColaboradorId(colaboradorId);
        f.setConteudo(bytes);
        f.setTipo(tipo);
        f.setTamanho(bytes.length);
        f.setAtualizadoEm(LocalDateTime.now());
        f.setAtualizadoPor(ctx.login());
        repo.save(f);
        long versao = System.currentTimeMillis();
        c.setFotoVersao(versao);
        return versao;
    }

    @Transactional(readOnly = true)
    public Foto obter(Long colaboradorId) {
        Colaborador c = colaboradores.carregar(colaboradorId);
        ColaboradorFoto f = repo.findById(colaboradorId).orElseThrow(() -> new NaoEncontradoException("Foto do colaborador", colaboradorId));
        return new Foto(f.getConteudo(), f.getTipo(), c.getFotoVersao());
    }

    @Transactional
    public void remover(Long colaboradorId) {
        Colaborador c = colaboradores.carregar(colaboradorId);
        repo.deleteById(colaboradorId);
        c.setFotoVersao(null);
    }

    /** Identifica a imagem pelos primeiros bytes; o Content-Type enviado pelo cliente não é confiável. */
    static String tipoImagem(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "image/jpeg";
        if (b.length >= 8 && Arrays.equals(Arrays.copyOf(b, 8), new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A})) return "image/png";
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return "image/webp";
        return null;
    }
}
