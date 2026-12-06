package br.com.payroll.common;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

public final class Texto {
    private Texto() {
    }

    public static boolean vazio(String s) {
        return s == null || s.isBlank();
    }

    public static String limpo(String s) {
        return vazio(s) ? null : s.trim();
    }

    public static Set<String> lista(String csv) {
        if (vazio(csv)) return new LinkedHashSet<>();
        return Arrays.stream(csv.split(",")).map(String::trim).filter(x -> !x.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
