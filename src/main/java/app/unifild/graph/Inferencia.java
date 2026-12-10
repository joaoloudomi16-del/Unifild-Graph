package app.unifild.graph;

/**
 * Testes de hipóteses e intervalos de confiança (como a aplicação Inferência da NumWorks).
 * <pre>{@code
 * Inferencia.Resultado t = Inferencia.testeMedia(5.2, 1.1, 30, 5, Inferencia.Hipotese.DIFERENTE);
 * t.estatistica();   // t = 0.9958
 * t.p();             // valor-p
 * Inferencia.intervaloMedia(5.2, 1.1, 30, 0.95);   // [4.789, 5.611]
 * }</pre>
 */
public final class Inferencia {
    private Inferencia() { }

    /** Hipótese alternativa Hₐ. */
    public enum Hipotese {
        DIFERENTE("≠"), MENOR("<"), MAIOR(">");
        public final String simbolo;
        Hipotese(String s) { simbolo = s; }
    }

    /**
     * Resultado de um teste: o nome da estatística ("z", "t" ou "χ²"), o seu valor, os graus de
     * liberdade (NaN se não houver) e o valor-p.
     */
    public record Resultado(String nome, double estatistica, double gl, double p) {
        public boolean rejeita(double alfa) { return p < alfa; }
    }

    /** Intervalo de confiança: estimativa ± margem. */
    public record Intervalo(double estimativa, double margem, double critico, double gl) {
        public double inferior() { return estimativa - margem; }
        public double superior() { return estimativa + margem; }
    }

    private static double valorP(Probabilidade.Distribuicao d, double x, Hipotese h) {
        return switch (h) {
            case MENOR -> d.cdf(x);
            case MAIOR -> 1 - d.cdf(x);
            default -> 2 * Math.min(d.cdf(x), 1 - d.cdf(x));
        };
    }

    private static void positivo(double v, String n) {
        if (!(v > 0)) throw new IllegalArgumentException(n + " > 0");
    }

    // ===================== UMA AMOSTRA =====================

    /** Teste t para a média: média da amostra, desvio-padrão s, tamanho n e média μ₀ de H₀. */
    public static Resultado testeMedia(double media, double s, int n, double mu0, Hipotese h) {
        positivo(s, "s");
        if (n < 2) throw new IllegalArgumentException("n ≥ 2");
        double t = (media - mu0) / (s / Math.sqrt(n));
        return new Resultado("t", t, n - 1, valorP(Probabilidade.tStudent(n - 1), t, h));
    }

    /** Teste z para a média, com σ conhecido. */
    public static Resultado testeMediaZ(double media, double sigma, int n, double mu0, Hipotese h) {
        positivo(sigma, "σ");
        if (n < 1) throw new IllegalArgumentException("n ≥ 1");
        double z = (media - mu0) / (sigma / Math.sqrt(n));
        return new Resultado("z", z, Double.NaN, valorP(Probabilidade.normal(0, 1), z, h));
    }

    /** Teste z para uma proporção: x sucessos em n, proporção p₀ de H₀. */
    public static Resultado testeProporcao(int x, int n, double p0, Hipotese h) {
        if (n < 1 || x < 0 || x > n) throw new IllegalArgumentException("0 ≤ x ≤ n");
        if (!(p0 > 0 && p0 < 1)) throw new IllegalArgumentException("0 < p₀ < 1");
        double z = ((double) x / n - p0) / Math.sqrt(p0 * (1 - p0) / n);
        return new Resultado("z", z, Double.NaN, valorP(Probabilidade.normal(0, 1), z, h));
    }

    public static Intervalo intervaloMedia(double media, double s, int n, double confianca) {
        positivo(s, "s");
        if (n < 2) throw new IllegalArgumentException("n ≥ 2");
        double t = Probabilidade.tStudent(n - 1).inversa(1 - (1 - confianca) / 2);
        return new Intervalo(media, t * s / Math.sqrt(n), t, n - 1);
    }

    public static Intervalo intervaloMediaZ(double media, double sigma, int n, double confianca) {
        positivo(sigma, "σ");
        double z = Probabilidade.normal(0, 1).inversa(1 - (1 - confianca) / 2);
        return new Intervalo(media, z * sigma / Math.sqrt(n), z, Double.NaN);
    }

    public static Intervalo intervaloProporcao(int x, int n, double confianca) {
        if (n < 1 || x < 0 || x > n) throw new IllegalArgumentException("0 ≤ x ≤ n");
        double p = (double) x / n, z = Probabilidade.normal(0, 1).inversa(1 - (1 - confianca) / 2);
        return new Intervalo(p, z * Math.sqrt(p * (1 - p) / n), z, Double.NaN);
    }

    // ===================== DUAS AMOSTRAS =====================

    /** Teste t para a diferença de médias (Welch, sem supor variâncias iguais). Hₐ compara μ₁ com μ₂. */
    public static Resultado testeDuasMedias(double m1, double s1, int n1, double m2, double s2, int n2, Hipotese h) {
        positivo(s1, "s₁");
        positivo(s2, "s₂");
        if (n1 < 2 || n2 < 2) throw new IllegalArgumentException("n ≥ 2");
        double v1 = s1 * s1 / n1, v2 = s2 * s2 / n2;
        double t = (m1 - m2) / Math.sqrt(v1 + v2);
        double gl = (v1 + v2) * (v1 + v2) / (v1 * v1 / (n1 - 1) + v2 * v2 / (n2 - 1));
        return new Resultado("t", t, gl, valorP(Probabilidade.tStudent(gl), t, h));
    }

    public static Intervalo intervaloDuasMedias(double m1, double s1, int n1, double m2, double s2, int n2, double confianca) {
        double v1 = s1 * s1 / n1, v2 = s2 * s2 / n2;
        double gl = (v1 + v2) * (v1 + v2) / (v1 * v1 / (n1 - 1) + v2 * v2 / (n2 - 1));
        double t = Probabilidade.tStudent(gl).inversa(1 - (1 - confianca) / 2);
        return new Intervalo(m1 - m2, t * Math.sqrt(v1 + v2), t, gl);
    }

    /** Teste z para a diferença de proporções (proporção combinada). */
    public static Resultado testeDuasProporcoes(int x1, int n1, int x2, int n2, Hipotese h) {
        if (n1 < 1 || n2 < 1 || x1 < 0 || x2 < 0 || x1 > n1 || x2 > n2) throw new IllegalArgumentException("0 ≤ x ≤ n");
        double p1 = (double) x1 / n1, p2 = (double) x2 / n2, p = (double) (x1 + x2) / (n1 + n2);
        double se = Math.sqrt(p * (1 - p) * (1.0 / n1 + 1.0 / n2));
        if (se == 0) throw new IllegalArgumentException("proporção combinada 0 ou 1");
        double z = (p1 - p2) / se;
        return new Resultado("z", z, Double.NaN, valorP(Probabilidade.normal(0, 1), z, h));
    }

    public static Intervalo intervaloDuasProporcoes(int x1, int n1, int x2, int n2, double confianca) {
        double p1 = (double) x1 / n1, p2 = (double) x2 / n2;
        double z = Probabilidade.normal(0, 1).inversa(1 - (1 - confianca) / 2);
        return new Intervalo(p1 - p2, z * Math.sqrt(p1 * (1 - p1) / n1 + p2 * (1 - p2) / n2), z, Double.NaN);
    }

    // ===================== QUI-QUADRADO =====================

    /** Teste de ajustamento: valores observados e esperados. */
    public static Resultado testeAjustamento(double[] observados, double[] esperados) {
        if (observados.length != esperados.length || observados.length < 2)
            throw new IllegalArgumentException("as listas têm de ter o mesmo tamanho (≥ 2)");
        double x2 = 0;
        for (int i = 0; i < observados.length; i++) {
            positivo(esperados[i], "esperado");
            double d = observados[i] - esperados[i];
            x2 += d * d / esperados[i];
        }
        int gl = observados.length - 1;
        return new Resultado("χ²", x2, gl, 1 - Probabilidade.quiQuadrado(gl).cdf(x2));
    }

    /** Teste de independência numa tabela de contingência (linhas × colunas). */
    public static Resultado testeIndependencia(double[][] observados) {
        int r = observados.length, c = observados[0].length;
        if (r < 2 || c < 2) throw new IllegalArgumentException("tabela de 2×2 ou maior");
        double[] somaL = new double[r], somaC = new double[c];
        double total = 0;
        for (int i = 0; i < r; i++) for (int j = 0; j < c; j++) {
            somaL[i] += observados[i][j];
            somaC[j] += observados[i][j];
            total += observados[i][j];
        }
        double x2 = 0;
        for (int i = 0; i < r; i++) for (int j = 0; j < c; j++) {
            double e = somaL[i] * somaC[j] / total;
            positivo(e, "esperado");
            double d = observados[i][j] - e;
            x2 += d * d / e;
        }
        int gl = (r - 1) * (c - 1);
        return new Resultado("χ²", x2, gl, 1 - Probabilidade.quiQuadrado(gl).cdf(x2));
    }
}
