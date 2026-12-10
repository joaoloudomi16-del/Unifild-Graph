package app.unifild.graph;

import java.util.Locale;

/**
 * Sucessão definida por um termo geral, u(n) = 2n + 1, ou por recorrência, u(n+1) = 2·u(n) com u(0) = 1.
 * <pre>{@code
 * Sucessao a = Sucessao.explicita("u", "2n+1", 0);
 * a.termo(5);            // 11
 * Sucessao b = Sucessao.recorrente("v", "2v(n)", 1, 0);
 * b.soma(0, 9);          // 1023
 * }</pre>
 */
public final class Sucessao {
    private final Calculadora.Expressao f;
    private final boolean recorrente;
    private final double primeiro;
    private final int inicio;
    private double[] cache = new double[0];

    private Sucessao(Calculadora.Expressao f, boolean recorrente, double primeiro, int inicio) {
        this.f = f;
        this.recorrente = recorrente;
        this.primeiro = primeiro;
        this.inicio = inicio;
    }

    /** Termo geral em n, por exemplo "2n+1" ou "1/n^2". */
    public static Sucessao explicita(String nome, String termoGeral, int inicio) throws Calculadora.ErroSintaxe {
        return new Sucessao(compilar(nome, termoGeral), false, 0, inicio);
    }

    /**
     * Recorrência: o termo seguinte a partir de nome(n) e de n, por exemplo "2u(n)+1" ou "u(n)+n".
     *
     * @param primeiro valor do primeiro termo, u(inicio)
     */
    public static Sucessao recorrente(String nome, String seguinte, double primeiro, int inicio) throws Calculadora.ErroSintaxe {
        return new Sucessao(compilar(nome, seguinte), true, primeiro, inicio);
    }

    // u(n) → y e n → x, para usar a calculadora de funções
    private static Calculadora.Expressao compilar(String nome, String texto) throws Calculadora.ErroSintaxe {
        String s = texto.replace(" ", "");
        String n = nome == null || nome.isEmpty() ? "u" : nome.toLowerCase(Locale.ROOT);
        s = s.replace(n + "(n)", "\u0001").replace(n + "ₙ", "\u0001");
        if (s.contains(n + "(")) throw new Calculadora.ErroSintaxe("só se pode usar " + n + "(n)");
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean sozinho = c == 'n' && (i == 0 || !Character.isLetter(s.charAt(i - 1)))
                    && (i + 1 >= s.length() || !Character.isLetter(s.charAt(i + 1)));
            b.append(c == '\u0001' ? "(y)" : sozinho ? "(x)" : String.valueOf(c));
        }
        return new Calculadora().compilar(b.toString());
    }

    public int inicio() { return inicio; }

    /** Termo de ordem n (NaN se não estiver definido). */
    public double termo(int n) {
        if (n < inicio) return Double.NaN;
        if (!recorrente) return f.valor(n, 0, 0);
        int k = n - inicio;
        if (k > 1_000_000) return Double.NaN;
        if (k >= cache.length) {
            double[] c = java.util.Arrays.copyOf(cache, Math.max(k + 1, cache.length * 2));
            for (int i = cache.length; i < c.length; i++) c[i] = i == 0 ? primeiro : f.valor(inicio + i - 1, c[i - 1], 0);
            cache = c;
        }
        return cache[k];
    }

    /** Soma dos termos de a até b. */
    public double soma(int a, int b) {
        double s = 0;
        for (int n = Math.max(a, inicio); n <= b; n++) s += termo(n);
        return s;
    }
}
