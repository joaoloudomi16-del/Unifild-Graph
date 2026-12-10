package app.unifild.graph;

/**
 * Cálculos financeiros (como a aplicação Finanças da NumWorks): juros simples e o «solver» TVM
 * (valor temporal do dinheiro), em que se dá quatro dos cinco valores N, I%, PV, PMT e FV e se calcula o quinto.
 * <p>
 * Convenção de sinais como nas calculadoras: dinheiro que sai é negativo, dinheiro que entra é positivo.
 * <pre>{@code
 * // prestação de um empréstimo de 10 000 € a 5 % ao ano, 60 meses
 * double pmt = Financas.tvm(Financas.Incognita.PMT, 60, 5, 10000, 0, 0, 12, 12, false);   // -188.71
 * }</pre>
 */
public final class Financas {
    private Financas() { }

    public enum Incognita { N, I, PV, PMT, FV }

    /** Juros simples: juro ganho com capital c, taxa anual i% e n dias (ano de 365 dias, ou 360 se {@code ano360}). */
    public static double jurosSimples(double c, double taxaAnual, double dias, boolean ano360) {
        return c * taxaAnual / 100 * dias / (ano360 ? 360 : 365);
    }

    /**
     * Resolve a equação TVM para a incógnita pedida (o valor que se passa nela é ignorado).
     *
     * @param pmtNoInicio true se as prestações são no início de cada período (antecipadas)
     * @param py          pagamentos por ano (P/Y)
     * @param cy          capitalizações por ano (C/Y)
     */
    public static double tvm(Incognita x, double n, double taxa, double pv, double pmt, double fv,
                             double py, double cy, boolean pmtNoInicio) {
        if (!(py > 0 && cy > 0)) throw new IllegalArgumentException("P/Y e C/Y > 0");
        switch (x) {
            case FV: return -equacao(n, taxa, pv, pmt, 0, py, cy, pmtNoInicio);
            case PV: {
                double a = equacao(n, taxa, 1, 0, 0, py, cy, pmtNoInicio);
                return -equacao(n, taxa, 0, pmt, fv, py, cy, pmtNoInicio) / a;
            }
            case PMT: {
                double a = equacao(n, taxa, 0, 1, 0, py, cy, pmtNoInicio);
                if (a == 0) throw new ArithmeticException("sem solução");
                return -equacao(n, taxa, pv, 0, fv, py, cy, pmtNoInicio) / a;
            }
            case N: return resolver(v -> equacao(v, taxa, pv, pmt, fv, py, cy, pmtNoInicio), 1e-9, 1e5);
            default: return resolver(v -> equacao(n, v, pv, pmt, fv, py, cy, pmtNoInicio), -99.999, 1e4);
        }
    }

    /** Taxa de cada período de pagamento, a partir da taxa anual nominal. */
    private static double taxaPeriodo(double taxa, double py, double cy) {
        return Math.pow(1 + taxa / 100 / cy, cy / py) - 1;
    }

    // PV·(1+i)^N + PMT·(1 + i·S)·((1+i)^N − 1)/i + FV  (= 0 quando os valores batem certo)
    private static double equacao(double n, double taxa, double pv, double pmt, double fv,
                                  double py, double cy, boolean inicio) {
        double i = taxaPeriodo(taxa, py, cy);
        if (Math.abs(i) < 1e-14) return pv + pmt * n + fv;
        double g = Math.pow(1 + i, n);
        return pv * g + pmt * (1 + i * (inicio ? 1 : 0)) * (g - 1) / i + fv;
    }

    private static double resolver(java.util.function.DoubleUnaryOperator f, double a, double b) {
        // procura uma mudança de sinal e depois bissecção
        int passos = 4000;
        double xa = a, fa = f.applyAsDouble(a);
        for (int k = 1; k <= passos; k++) {
            double xb = a + (b - a) * Math.pow((double) k / passos, 3);
            double fb = f.applyAsDouble(xb);
            if (Double.isFinite(fa) && Double.isFinite(fb) && fa * fb <= 0) {
                for (int it = 0; it < 200; it++) {
                    double m = (xa + xb) / 2, fm = f.applyAsDouble(m);
                    if (fa * fm <= 0) { xb = m; } else { xa = m; fa = fm; }
                }
                return (xa + xb) / 2;
            }
            xa = xb;
            fa = fb;
        }
        throw new ArithmeticException("sem solução");
    }
}
