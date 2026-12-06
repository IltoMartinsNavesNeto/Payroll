package br.com.payroll.common;

/** Violação de regra de negócio: vira HTTP 422 com a mensagem para o usuário. */
public class RegraNegocioException extends RuntimeException {
    private final String codigo;

    public RegraNegocioException(String mensagem) {
        this("REGRA_NEGOCIO", mensagem);
    }

    public RegraNegocioException(String codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
