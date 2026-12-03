package com.fundaciontextil.usuarios.service;

import java.util.Locale;
import java.util.regex.Pattern;

public final class Rut {

    private static final Pattern FORMATO = Pattern.compile("^\\d{7,8}[0-9K]$");

    private Rut() {
    }

    public static String normalizar(String rut) {
        StringBuilder limpio = new StringBuilder();
        rut.codePoints().filter(Character::isLetterOrDigit).forEach(limpio::appendCodePoint);
        return limpio.toString().toUpperCase(Locale.ROOT);
    }

    public static boolean esValido(String rut) {
        String limpio = normalizar(rut);
        if (!FORMATO.matcher(limpio).matches()) {
            return false;
        }
        String cuerpo = limpio.substring(0, limpio.length() - 1);
        return digitoVerificador(cuerpo) == limpio.charAt(limpio.length() - 1);
    }

    static char digitoVerificador(String cuerpo) {
        int suma = 0;
        int factor = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        int resto = 11 - suma % 11;
        if (resto == 11) {
            return '0';
        }
        if (resto == 10) {
            return 'K';
        }
        return (char) ('0' + resto);
    }
}
