package br.com.controlecombustivel;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Formatação e leitura de números no padrão brasileiro. */
public final class Fmt {
    private static final Locale BR = new Locale("pt", "BR");

    private Fmt() {}

    public static String data(long millis) {
        return new SimpleDateFormat("dd/MM/yyyy", BR).format(new Date(millis));
    }

    public static String km(long km) {
        return NumberFormat.getIntegerInstance(BR).format(km);
    }

    public static String dec(double v, int casas) {
        NumberFormat nf = NumberFormat.getNumberInstance(BR);
        nf.setMinimumFractionDigits(casas);
        nf.setMaximumFractionDigits(casas);
        return nf.format(v);
    }

    public static String reais(double v) {
        return NumberFormat.getCurrencyInstance(BR).format(v);
    }

    /** Aceita "40,5", "40.5" e "1.234,56". Retorna NaN se inválido/vazio. */
    public static double lerDecimal(String s) {
        if (s == null) return Double.NaN;
        s = s.trim().replace(" ", "");
        if (s.isEmpty()) return Double.NaN;
        if (s.contains(",")) s = s.replace(".", "").replace(",", ".");
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    /** Lê um km inteiro (ignora pontos de milhar). Retorna -1 se inválido/vazio. */
    public static long lerKm(String s) {
        if (s == null) return -1;
        s = s.trim().replace(".", "").replace(" ", "");
        if (s.isEmpty()) return -1;
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** Remove traço/espaços e põe em maiúsculas: "abc-1d23" -> "ABC1D23". */
    public static String normalizarPlaca(String s) {
        return s == null ? "" : s.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
    }

    /** Placa antiga (ABC1234) ou Mercosul (ABC1D23). */
    public static boolean placaValida(String placaNormalizada) {
        return placaNormalizada.matches("^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$");
    }
}
