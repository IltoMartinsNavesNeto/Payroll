package br.com.payroll.common;

/** Validação de documentos brasileiros (CPF, CNPJ, PIS/NIS). */
public final class Documentos {

    private Documentos() {
    }

    public static String digitos(String valor) {
        return valor == null ? null : valor.replaceAll("\\D", "");
    }

    public static boolean cpfValido(String valor) {
        String cpf = digitos(valor);
        if (cpf == null || cpf.length() != 11 || cpf.chars().distinct().count() == 1) return false;
        for (int t = 9; t < 11; t++) {
            int soma = 0;
            for (int i = 0; i < t; i++) soma += (cpf.charAt(i) - '0') * ((t + 1) - i);
            int dv = ((10 * soma) % 11) % 10;
            if (cpf.charAt(t) - '0' != dv) return false;
        }
        return true;
    }

    public static boolean cnpjValido(String valor) {
        String cnpj = digitos(valor);
        if (cnpj == null || cnpj.length() != 14 || cnpj.chars().distinct().count() == 1) return false;
        int[] p1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        int[] p2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        return dvCnpj(cnpj, p1) == cnpj.charAt(12) - '0' && dvCnpj(cnpj, p2) == cnpj.charAt(13) - '0';
    }

    private static int dvCnpj(String cnpj, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) soma += (cnpj.charAt(i) - '0') * pesos[i];
        int r = soma % 11;
        return r < 2 ? 0 : 11 - r;
    }

    /** Raiz do CNPJ (8 primeiros dígitos): igual para matriz e filiais. */
    public static String raizCnpj(String cnpj) {
        String d = digitos(cnpj);
        return d == null || d.length() < 8 ? d : d.substring(0, 8);
    }

    public static boolean pisValido(String valor) {
        String pis = digitos(valor);
        if (pis == null || pis.length() != 11 || pis.chars().distinct().count() == 1) return false;
        int[] pesos = {3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        int soma = 0;
        for (int i = 0; i < 10; i++) soma += (pis.charAt(i) - '0') * pesos[i];
        int r = 11 - (soma % 11);
        int dv = r >= 10 ? 0 : r;
        return dv == pis.charAt(10) - '0';
    }
}
