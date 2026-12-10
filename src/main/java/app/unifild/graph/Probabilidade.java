package app.unifild.graph;

/**
 * Distribuições de probabilidade (como a aplicação Probabilidades da NumWorks) e funções especiais.
 * <pre>{@code
 * Probabilidade.Distribuicao n = Probabilidade.normal(0, 1);
 * n.cdf(1.96);                  // 0.9750021
 * n.inversa(0.975);             // 1.959964
 * Probabilidade.binomial(10, 0.5).pmf(3);   // 0.1171875
 * }</pre>
 */
public final class Probabilidade {
    private Probabilidade() { }

    /** Uma distribuição: densidade (ou massa), função de distribuição e a sua inversa. */
    public interface Distribuicao {
        /** Densidade (contínuas) ou P(X = x) (discretas). */
        double pmf(double x);

        /** P(X ≤ x). */
        double cdf(double x);

        boolean discreta();

        /** Intervalo onde está quase toda a probabilidade (para o gráfico). */
        double[] intervalo();

        /** Média e desvio-padrão. */
        double media();

        double desvio();

        /** x tal que P(X ≤ x) = p (nas discretas, o menor k com P(X ≤ k) ≥ p). */
        default double inversa(double p) {
            if (p <= 0 || p >= 1) {
                double[] iv = intervalo();
                return p <= 0 ? iv[0] : iv[1];
            }
            double[] iv = intervalo();
            double a = iv[0], b = iv[1];
            while (cdf(a) > p) a -= (b - a);
            while (cdf(b) < p) b += (b - a);
            if (discreta()) {
                for (double k = Math.floor(a); k <= Math.ceil(b) + 1; k++) if (cdf(k) >= p - 1e-12) return k;
                return b;
            }
            for (int i = 0; i < 200; i++) {
                double m = (a + b) / 2;
                if (cdf(m) < p) a = m; else b = m;
            }
            return (a + b) / 2;
        }

        /** P(a ≤ X ≤ b). */
        default double entre(double a, double b) {
            if (b < a) { double t = a; a = b; b = t; }
            return discreta() ? cdf(b) - cdf(Math.ceil(a) - 1) : cdf(b) - cdf(a);
        }

        /** P(X ≥ x). */
        default double acima(double x) {
            return discreta() ? 1 - cdf(Math.ceil(x) - 1) : 1 - cdf(x);
        }
    }

    // ===================== FUNÇÕES ESPECIAIS =====================

    private static final double[] LANCZOS = {0.99999999999980993, 676.5203681218851, -1259.1392167224028,
            771.32342877765313, -176.61502916214059, 12.507343278686905, -0.13857109526572012,
            9.9843695780195716e-6, 1.5056327351493116e-7};

    /** ln Γ(x), para x > 0. */
    public static double lnGama(double x) {
        if (x < 0.5) return Math.log(Math.PI / Math.abs(Math.sin(Math.PI * x))) - lnGama(1 - x);
        x -= 1;
        double a = LANCZOS[0], t = x + 7.5;
        for (int i = 1; i < 9; i++) a += LANCZOS[i] / (x + i);
        return 0.5 * Math.log(2 * Math.PI) + (x + 0.5) * Math.log(t) - t + Math.log(a);
    }

    /** Função erro. */
    public static double erf(double x) {
        double t = 1 / (1 + 0.5 * Math.abs(x));
        double y = 1 - t * Math.exp(-x * x - 1.26551223 + t * (1.00002368 + t * (0.37409196 + t * (0.09678418
                + t * (-0.18628806 + t * (0.27886807 + t * (-1.13520398 + t * (1.48851587
                + t * (-0.82215223 + t * 0.17087277)))))))));
        return x >= 0 ? y : -y;
    }

    /** Γ incompleta regularizada P(a, x). */
    public static double gamaInferior(double a, double x) {
        if (x <= 0) return 0;
        if (x < a + 1) {
            double ap = a, soma = 1 / a, d = soma;
            for (int n = 0; n < 500; n++) {
                ap++;
                d *= x / ap;
                soma += d;
                if (Math.abs(d) < Math.abs(soma) * 1e-15) break;
            }
            return soma * Math.exp(-x + a * Math.log(x) - lnGama(a));
        }
        return 1 - gamaSuperiorFC(a, x);
    }

    private static double gamaSuperiorFC(double a, double x) {
        double b = x + 1 - a, c = 1 / 1e-300, d = 1 / b, h = d;
        for (int i = 1; i < 500; i++) {
            double an = -i * (i - a);
            b += 2;
            d = an * d + b; if (Math.abs(d) < 1e-300) d = 1e-300;
            c = b + an / c; if (Math.abs(c) < 1e-300) c = 1e-300;
            d = 1 / d;
            double del = d * c;
            h *= del;
            if (Math.abs(del - 1) < 1e-15) break;
        }
        return Math.exp(-x + a * Math.log(x) - lnGama(a)) * h;
    }

    /** Beta incompleta regularizada I_x(a, b). */
    public static double betaIncompleta(double a, double b, double x) {
        if (x <= 0) return 0;
        if (x >= 1) return 1;
        double bt = Math.exp(lnGama(a + b) - lnGama(a) - lnGama(b) + a * Math.log(x) + b * Math.log(1 - x));
        if (x < (a + 1) / (a + b + 2)) return bt * betaFC(a, b, x) / a;
        return 1 - bt * betaFC(b, a, 1 - x) / b;
    }

    private static double betaFC(double a, double b, double x) {
        double qab = a + b, qap = a + 1, qam = a - 1, c = 1, d = 1 - qab * x / qap;
        if (Math.abs(d) < 1e-300) d = 1e-300;
        d = 1 / d;
        double h = d;
        for (int m = 1; m <= 500; m++) {
            int m2 = 2 * m;
            double aa = m * (b - m) * x / ((qam + m2) * (a + m2));
            d = 1 + aa * d; if (Math.abs(d) < 1e-300) d = 1e-300;
            c = 1 + aa / c; if (Math.abs(c) < 1e-300) c = 1e-300;
            d = 1 / d;
            h *= d * c;
            aa = -(a + m) * (qab + m) * x / ((a + m2) * (qap + m2));
            d = 1 + aa * d; if (Math.abs(d) < 1e-300) d = 1e-300;
            c = 1 + aa / c; if (Math.abs(c) < 1e-300) c = 1e-300;
            d = 1 / d;
            double del = d * c;
            h *= del;
            if (Math.abs(del - 1) < 1e-15) break;
        }
        return h;
    }

    /** Combinações C(n, k). */
    public static double combinacoes(double n, double k) {
        if (k < 0 || k > n) return 0;
        return Math.rint(Math.exp(lnGama(n + 1) - lnGama(k + 1) - lnGama(n - k + 1)));
    }

    // ===================== DISTRIBUIÇÕES =====================

    public static Distribuicao normal(double mu, double sigma) {
        if (!(sigma > 0)) throw new IllegalArgumentException("σ > 0");
        return new Distribuicao() {
            public double pmf(double x) { double z = (x - mu) / sigma; return Math.exp(-z * z / 2) / (sigma * Math.sqrt(2 * Math.PI)); }
            public double cdf(double x) {
                double z = (x - mu) / (sigma * Math.sqrt(2));
                // cauda com a função gama, mais precisa que o erf aproximado
                double q = 0.5 * (1 - Math.signum(z) * gamaInferior(0.5, z * z));
                return 1 - q;
            }
            public boolean discreta() { return false; }
            public double[] intervalo() { return new double[]{mu - 4 * sigma, mu + 4 * sigma}; }
            public double media() { return mu; }
            public double desvio() { return sigma; }
        };
    }

    public static Distribuicao tStudent(double gl) {
        if (!(gl > 0)) throw new IllegalArgumentException("gl > 0");
        double c = Math.exp(lnGama((gl + 1) / 2) - lnGama(gl / 2)) / Math.sqrt(gl * Math.PI);
        return new Distribuicao() {
            public double pmf(double x) { return c * Math.pow(1 + x * x / gl, -(gl + 1) / 2); }
            public double cdf(double x) {
                double ib = betaIncompleta(gl / 2, 0.5, gl / (gl + x * x));
                return x >= 0 ? 1 - ib / 2 : ib / 2;
            }
            public boolean discreta() { return false; }
            public double[] intervalo() { double w = gl > 2 ? 4 * Math.sqrt(gl / (gl - 2)) : 8; return new double[]{-w, w}; }
            public double media() { return 0; }
            public double desvio() { return gl > 2 ? Math.sqrt(gl / (gl - 2)) : Double.NaN; }
        };
    }

    public static Distribuicao quiQuadrado(double gl) {
        if (!(gl > 0)) throw new IllegalArgumentException("gl > 0");
        return new Distribuicao() {
            public double pmf(double x) {
                if (x < 0) return 0;
                if (x == 0) return gl == 2 ? 0.5 : gl < 2 ? Double.POSITIVE_INFINITY : 0;
                return Math.exp((gl / 2 - 1) * Math.log(x) - x / 2 - gl / 2 * Math.log(2) - lnGama(gl / 2));
            }
            public double cdf(double x) { return x <= 0 ? 0 : gamaInferior(gl / 2, x / 2); }
            public boolean discreta() { return false; }
            public double[] intervalo() { return new double[]{0, gl + 5 * Math.sqrt(2 * gl) + 2}; }
            public double media() { return gl; }
            public double desvio() { return Math.sqrt(2 * gl); }
        };
    }

    /** Distribuição F de Fisher. */
    public static Distribuicao fisher(double d1, double d2) {
        if (!(d1 > 0 && d2 > 0)) throw new IllegalArgumentException("gl > 0");
        double lnB = lnGama(d1 / 2) + lnGama(d2 / 2) - lnGama((d1 + d2) / 2);
        return new Distribuicao() {
            public double pmf(double x) {
                if (x <= 0) return 0;
                return Math.exp(0.5 * (d1 * Math.log(d1 * x) + d2 * Math.log(d2) - (d1 + d2) * Math.log(d1 * x + d2)) - Math.log(x) - lnB);
            }
            public double cdf(double x) { return x <= 0 ? 0 : betaIncompleta(d1 / 2, d2 / 2, d1 * x / (d1 * x + d2)); }
            public boolean discreta() { return false; }
            public double[] intervalo() { return new double[]{0, Math.max(5, d2 > 4 ? 6 * d2 / (d2 - 2) : 10)}; }
            public double media() { return d2 > 2 ? d2 / (d2 - 2) : Double.NaN; }
            public double desvio() {
                return d2 > 4 ? Math.sqrt(2 * d2 * d2 * (d1 + d2 - 2) / (d1 * (d2 - 2) * (d2 - 2) * (d2 - 4))) : Double.NaN;
            }
        };
    }

    public static Distribuicao exponencial(double lambda) {
        if (!(lambda > 0)) throw new IllegalArgumentException("λ > 0");
        return new Distribuicao() {
            public double pmf(double x) { return x < 0 ? 0 : lambda * Math.exp(-lambda * x); }
            public double cdf(double x) { return x < 0 ? 0 : 1 - Math.exp(-lambda * x); }
            public boolean discreta() { return false; }
            public double[] intervalo() { return new double[]{0, 6 / lambda}; }
            public double media() { return 1 / lambda; }
            public double desvio() { return 1 / lambda; }
        };
    }

    public static Distribuicao uniforme(double a, double b) {
        if (!(b > a)) throw new IllegalArgumentException("b > a");
        return new Distribuicao() {
            public double pmf(double x) { return x < a || x > b ? 0 : 1 / (b - a); }
            public double cdf(double x) { return x <= a ? 0 : x >= b ? 1 : (x - a) / (b - a); }
            public boolean discreta() { return false; }
            public double[] intervalo() { double m = (b - a) * 0.2; return new double[]{a - m, b + m}; }
            public double media() { return (a + b) / 2; }
            public double desvio() { return (b - a) / Math.sqrt(12); }
        };
    }

    public static Distribuicao binomial(int n, double p) {
        if (n < 0 || p < 0 || p > 1) throw new IllegalArgumentException("n ≥ 0 e 0 ≤ p ≤ 1");
        return new Distribuicao() {
            public double pmf(double x) {
                if (x != Math.rint(x) || x < 0 || x > n) return 0;
                int k = (int) x;
                if (p == 0) return k == 0 ? 1 : 0;
                if (p == 1) return k == n ? 1 : 0;
                return Math.exp(lnGama(n + 1) - lnGama(k + 1) - lnGama(n - k + 1) + k * Math.log(p) + (n - k) * Math.log(1 - p));
            }
            public double cdf(double x) {
                if (x < 0) return 0;
                if (x >= n) return 1;
                double s = 0;
                for (int k = 0; k <= (int) Math.floor(x); k++) s += pmf(k);
                return Math.min(1, s);
            }
            public boolean discreta() { return true; }
            public double[] intervalo() { return new double[]{0, n}; }
            public double media() { return n * p; }
            public double desvio() { return Math.sqrt(n * p * (1 - p)); }
        };
    }

    public static Distribuicao poisson(double lambda) {
        if (!(lambda > 0)) throw new IllegalArgumentException("λ > 0");
        return new Distribuicao() {
            public double pmf(double x) {
                if (x != Math.rint(x) || x < 0) return 0;
                return Math.exp(x * Math.log(lambda) - lambda - lnGama(x + 1));
            }
            public double cdf(double x) { return x < 0 ? 0 : 1 - gamaInferior(Math.floor(x) + 1, lambda); }
            public boolean discreta() { return true; }
            public double[] intervalo() { return new double[]{0, Math.ceil(lambda + 5 * Math.sqrt(lambda) + 3)}; }
            public double media() { return lambda; }
            public double desvio() { return Math.sqrt(lambda); }
        };
    }

    /** Geométrica: número de tentativas até ao 1.º sucesso (1, 2, 3, …). */
    public static Distribuicao geometrica(double p) {
        if (!(p > 0 && p <= 1)) throw new IllegalArgumentException("0 < p ≤ 1");
        return new Distribuicao() {
            public double pmf(double x) { return x != Math.rint(x) || x < 1 ? 0 : Math.pow(1 - p, x - 1) * p; }
            public double cdf(double x) { return x < 1 ? 0 : 1 - Math.pow(1 - p, Math.floor(x)); }
            public boolean discreta() { return true; }
            public double[] intervalo() { return new double[]{1, Math.max(5, Math.ceil(Math.log(0.001) / Math.log(1 - Math.min(p, 0.999))))}; }
            public double media() { return 1 / p; }
            public double desvio() { return Math.sqrt(1 - p) / p; }
        };
    }
}
