package br.com.payroll.colaborador;

public enum TipoAfastamento {
    DOENCA,
    ACIDENTE_TRABALHO,
    LICENCA_MATERNIDADE,
    LICENCA_PATERNIDADE,
    SERVICO_MILITAR,
    LICENCA_NAO_REMUNERADA,
    OUTRO;

    /** Afastamentos que vão ao INSS a partir do 16º dia e contam para perda de férias (CLT art. 133, IV). */
    public boolean previdenciario() {
        return this == DOENCA || this == ACIDENTE_TRABALHO;
    }
}
