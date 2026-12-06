package br.com.payroll.colaborador;

public enum TipoContrato {
    CLT_INDETERMINADO,
    CLT_DETERMINADO,
    CLT_INTERMITENTE,
    APRENDIZ,
    ESTAGIO,
    TEMPORARIO,
    PJ,
    AUTONOMO;

    /** Vínculo empregatício regido pela CLT (férias, aviso prévio, experiência, estabilidades). */
    public boolean regidoPelaClt() {
        return this == CLT_INDETERMINADO || this == CLT_DETERMINADO || this == CLT_INTERMITENTE || this == APRENDIZ;
    }

    /** Salário não pode ficar abaixo do mínimo proporcional à jornada. */
    public boolean exigeSalarioMinimo() {
        return this == CLT_INDETERMINADO || this == CLT_DETERMINADO || this == APRENDIZ || this == TEMPORARIO;
    }

    public boolean temPrazoDeterminado() {
        return this == CLT_DETERMINADO || this == TEMPORARIO || this == ESTAGIO || this == APRENDIZ;
    }
}
