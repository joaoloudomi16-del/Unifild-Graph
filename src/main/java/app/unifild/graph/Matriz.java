package app.unifild.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Matriz de números reais (um vetor é uma matriz com uma só coluna ou linha).
 * <pre>{@code
 * Matriz a = Matriz.de(new double[][]{{1, 2}, {3, 4}});
 * a.determinante();   // -2
 * a.inversa();        // [[-2, 1], [1.5, -0.5]]
 * Matriz.calcular("det(A)*inv(A)", Map.of("A", a));
 * }</pre>
 */
public final class Matriz {
    final double[][] v;
    public final int linhas, colunas;

    public Matriz(int linhas, int colunas) {
        if (linhas < 1 || colunas < 1) throw new IllegalArgumentException("tamanho");
        this.linhas = linhas;
        this.colunas = colunas;
        this.v = new double[linhas][colunas];
    }

    public static Matriz de(double[][] valores) {
        Matriz m = new Matriz(valores.length, valores[0].length);
        for (int i = 0; i < m.linhas; i++) System.arraycopy(valores[i], 0, m.v[i], 0, m.colunas);
        return m;
    }

    public static Matriz identidade(int n) {
        Matriz m = new Matriz(n, n);
        for (int i = 0; i < n; i++) m.v[i][i] = 1;
        return m;
    }

    public static Matriz escalar(double k) { return de(new double[][]{{k}}); }

    public double get(int i, int j) { return v[i][j]; }
    public void set(int i, int j, double x) { v[i][j] = x; }
    public boolean ehEscalar() { return linhas == 1 && colunas == 1; }
    public boolean ehVetor() { return linhas == 1 || colunas == 1; }

    private Matriz copia() { return de(v); }

    private static ArithmeticException erro(String s) { return new ArithmeticException(s); }

    public Matriz mais(Matriz o) {
        if (ehEscalar() && !o.ehEscalar()) return o.mais(this);
        if (o.ehEscalar() && !ehEscalar()) {
            Matriz r = copia();
            for (double[] l : r.v) for (int j = 0; j < colunas; j++) l[j] += o.v[0][0];
            return r;
        }
        if (linhas != o.linhas || colunas != o.colunas) throw erro("tamanhos diferentes");
        Matriz r = new Matriz(linhas, colunas);
        for (int i = 0; i < linhas; i++) for (int j = 0; j < colunas; j++) r.v[i][j] = v[i][j] + o.v[i][j];
        return r;
    }

    public Matriz vezes(double k) {
        Matriz r = copia();
        for (double[] l : r.v) for (int j = 0; j < colunas; j++) l[j] *= k;
        return r;
    }

    public Matriz menos(Matriz o) { return mais(o.vezes(-1)); }

    public Matriz vezes(Matriz o) {
        if (ehEscalar()) return o.vezes(v[0][0]);
        if (o.ehEscalar()) return vezes(o.v[0][0]);
        if (colunas != o.linhas) throw erro("colunas de A ≠ linhas de B");
        Matriz r = new Matriz(linhas, o.colunas);
        for (int i = 0; i < linhas; i++)
            for (int j = 0; j < o.colunas; j++) {
                double s = 0;
                for (int k = 0; k < colunas; k++) s += v[i][k] * o.v[k][j];
                r.v[i][j] = s;
            }
        return r;
    }

    public Matriz transposta() {
        Matriz r = new Matriz(colunas, linhas);
        for (int i = 0; i < linhas; i++) for (int j = 0; j < colunas; j++) r.v[j][i] = v[i][j];
        return r;
    }

    public double traco() {
        if (linhas != colunas) throw erro("a matriz não é quadrada");
        double s = 0;
        for (int i = 0; i < linhas; i++) s += v[i][i];
        return s;
    }

    /** Forma escalonada reduzida (método de Gauss-Jordan com pivô parcial). */
    public Matriz escalonada() {
        Matriz r = copia();
        int lin = 0;
        for (int c = 0; c < colunas && lin < linhas; c++) {
            int p = lin;
            for (int i = lin + 1; i < linhas; i++) if (Math.abs(r.v[i][c]) > Math.abs(r.v[p][c])) p = i;
            if (Math.abs(r.v[p][c]) < 1e-12) continue;
            double[] t = r.v[p]; r.v[p] = r.v[lin]; r.v[lin] = t;
            double piv = r.v[lin][c];
            for (int j = 0; j < colunas; j++) r.v[lin][j] /= piv;
            for (int i = 0; i < linhas; i++) {
                if (i == lin) continue;
                double f = r.v[i][c];
                if (f != 0) for (int j = 0; j < colunas; j++) r.v[i][j] -= f * r.v[lin][j];
            }
            lin++;
        }
        r.limpar();
        return r;
    }

    public int caracteristica() {
        Matriz e = escalonada();
        int n = 0;
        for (double[] l : e.v) {
            for (double x : l) if (Math.abs(x) > 1e-10) { n++; break; }
        }
        return n;
    }

    public double determinante() {
        if (linhas != colunas) throw erro("a matriz não é quadrada");
        Matriz r = copia();
        double det = 1;
        for (int c = 0; c < linhas; c++) {
            int p = c;
            for (int i = c + 1; i < linhas; i++) if (Math.abs(r.v[i][c]) > Math.abs(r.v[p][c])) p = i;
            if (Math.abs(r.v[p][c]) < 1e-14) return 0;
            if (p != c) { double[] t = r.v[p]; r.v[p] = r.v[c]; r.v[c] = t; det = -det; }
            det *= r.v[c][c];
            for (int i = c + 1; i < linhas; i++) {
                double f = r.v[i][c] / r.v[c][c];
                for (int j = c; j < linhas; j++) r.v[i][j] -= f * r.v[c][j];
            }
        }
        return limpar(det);
    }

    public Matriz inversa() {
        if (linhas != colunas) throw erro("a matriz não é quadrada");
        if (Math.abs(determinante()) < 1e-12) throw erro("a matriz não tem inversa (det = 0)");
        int n = linhas;
        Matriz a = new Matriz(n, 2 * n);
        for (int i = 0; i < n; i++) { System.arraycopy(v[i], 0, a.v[i], 0, n); a.v[i][n + i] = 1; }
        Matriz e = a.escalonada();
        Matriz r = new Matriz(n, n);
        for (int i = 0; i < n; i++) System.arraycopy(e.v[i], n, r.v[i], 0, n);
        return r;
    }

    public Matriz potencia(int k) {
        if (linhas != colunas) throw erro("a matriz não é quadrada");
        Matriz b = k < 0 ? inversa() : this, r = identidade(linhas);
        k = Math.abs(k);
        while (k > 0) { if ((k & 1) == 1) r = r.vezes(b); b = b.vezes(b); k >>= 1; }
        return r;
    }

    private double[] comoVetor() {
        if (!ehVetor()) throw erro("não é um vetor");
        double[] r = new double[Math.max(linhas, colunas)];
        for (int k = 0; k < r.length; k++) r[k] = linhas == 1 ? v[0][k] : v[k][0];
        return r;
    }

    public double produtoEscalar(Matriz o) {
        double[] a = comoVetor(), b = o.comoVetor();
        if (a.length != b.length) throw erro("vetores de tamanhos diferentes");
        double s = 0;
        for (int k = 0; k < a.length; k++) s += a[k] * b[k];
        return limpar(s);
    }

    public Matriz produtoVetorial(Matriz o) {
        double[] a = comoVetor(), b = o.comoVetor();
        if (a.length != 3 || b.length != 3) throw erro("o produto vetorial é só para vetores de 3");
        return de(new double[][]{{a[1] * b[2] - a[2] * b[1]}, {a[2] * b[0] - a[0] * b[2]}, {a[0] * b[1] - a[1] * b[0]}});
    }

    /** Norma (euclidiana para vetores, de Frobenius para matrizes). */
    public double norma() {
        double s = 0;
        for (double[] l : v) for (double x : l) s += x * x;
        return Math.sqrt(s);
    }

    private static double limpar(double x) {
        if (Math.abs(x) < 1e-11) return 0;
        double r = Math.rint(x);
        return Math.abs(x - r) < 1e-9 * Math.max(1, Math.abs(x)) ? r : x;
    }

    private void limpar() { for (double[] l : v) for (int j = 0; j < colunas; j++) l[j] = limpar(l[j]); }

    /** [[1, 2], [3, 4]] */
    public String texto() {
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < linhas; i++) {
            if (i > 0) b.append(", ");
            b.append('[');
            for (int j = 0; j < colunas; j++) {
                if (j > 0) b.append(", ");
                b.append(Calculadora.formatar(limpar(v[i][j])));
            }
            b.append(']');
        }
        return b.append(']').toString();
    }

    @Override public String toString() { return texto(); }

    // ===================== CALCULADORA DE MATRIZES =====================

    /**
     * Calcula uma expressão com matrizes guardadas (A, B, C, …): + − ×, ^ inteiro, números,
     * [[1,2],[3,4]] escritas na hora, e as funções det, inv, trans (ou A^T), tr, rref, rank,
     * dot, cross, norm e identity(n).
     */
    public static Matriz calcular(String expressao, Map<String, Matriz> guardadas)
            throws Calculadora.ErroSintaxe, Calculadora.ErroMatematico {
        Leitor l = new Leitor(fichas(expressao), guardadas);
        try {
            Matriz r = l.soma();
            if (l.pos < l.f.size()) throw new Calculadora.ErroSintaxe("sobra " + l.f.get(l.pos));
            return r;
        } catch (ArithmeticException e) {
            throw new Calculadora.ErroMatematico(e.getMessage());
        }
    }

    private static List<String> fichas(String e) throws Calculadora.ErroSintaxe {
        String s = e.replace('−', '-').replace('×', '*').replace("·", "*").replace("ᵀ", "^T").replace(" ", "");
        List<String> r = new ArrayList<>();
        int k = 0;
        while (k < s.length()) {
            char c = s.charAt(k);
            if (Character.isDigit(c) || c == '.') {
                int j = k;
                while (j < s.length() && (Character.isDigit(s.charAt(j)) || s.charAt(j) == '.')) j++;
                r.add(s.substring(k, j));
                k = j;
            } else if (Character.isLetter(c)) {
                int j = k;
                while (j < s.length() && Character.isLetter(s.charAt(j))) j++;
                r.add(s.substring(k, j));
                k = j;
            } else if ("+-*/^(),[]".indexOf(c) >= 0) {
                r.add(String.valueOf(c));
                k++;
            } else throw new Calculadora.ErroSintaxe("símbolo " + c);
        }
        List<String> out = new ArrayList<>();
        for (String x : r) {
            if (!out.isEmpty()) {
                String p = out.get(out.size() - 1);
                boolean fim = p.equals(")") || p.equals("]") || Character.isLetterOrDigit(p.charAt(0));
                boolean ini = x.equals("(") || (Character.isLetterOrDigit(x.charAt(0)) && !"T".equals(x));
                if (fim && ini && !(Character.isLetter(p.charAt(0)) && x.equals("(") && ehFuncao(p))) out.add("*");
            }
            out.add(x);
        }
        return out;
    }

    private static boolean ehFuncao(String n) {
        return switch (n.toLowerCase(Locale.ROOT)) {
            case "det", "inv", "trans", "tr", "rref", "ref", "rank", "dot", "cross", "norm", "identity", "abs" -> true;
            default -> false;
        };
    }

    private static final class Leitor {
        final List<String> f;
        final Map<String, Matriz> mem;
        int pos;

        Leitor(List<String> f, Map<String, Matriz> mem) { this.f = f; this.mem = mem; }

        String ver() { return pos < f.size() ? f.get(pos) : null; }
        boolean aceitar(String s) { if (s.equals(ver())) { pos++; return true; } return false; }

        Matriz soma() throws Calculadora.ErroSintaxe {
            Matriz r = produto();
            while (true) {
                if (aceitar("+")) r = r.mais(produto());
                else if (aceitar("-")) r = r.menos(produto());
                else return r;
            }
        }

        Matriz produto() throws Calculadora.ErroSintaxe {
            Matriz r = unario();
            while (true) {
                if (aceitar("*")) r = r.vezes(unario());
                else if (aceitar("/")) {
                    Matriz d = unario();
                    if (!d.ehEscalar()) throw new Calculadora.ErroSintaxe("só se divide por números");
                    if (d.v[0][0] == 0) throw new ArithmeticException("divisão por zero");
                    r = r.vezes(1 / d.v[0][0]);
                } else return r;
            }
        }

        Matriz unario() throws Calculadora.ErroSintaxe {
            if (aceitar("-")) return unario().vezes(-1);
            if (aceitar("+")) return unario();
            return potencia();
        }

        Matriz potencia() throws Calculadora.ErroSintaxe {
            Matriz b = primario();
            while (aceitar("^")) {
                if (aceitar("T")) { b = b.transposta(); continue; }
                boolean neg = aceitar("-");
                String n = ver();
                if (n == null || !n.matches("\\d+")) throw new Calculadora.ErroSintaxe("expoente inteiro");
                pos++;
                int k = Integer.parseInt(n) * (neg ? -1 : 1);
                b = b.ehEscalar() ? escalar(Math.pow(b.v[0][0], k)) : b.potencia(k);
            }
            return b;
        }

        Matriz primario() throws Calculadora.ErroSintaxe {
            String t = ver();
            if (t == null) throw new Calculadora.ErroSintaxe("falta um valor");
            pos++;
            if (t.equals("(")) {
                Matriz r = soma();
                if (!aceitar(")")) throw new Calculadora.ErroSintaxe("falta )");
                return r;
            }
            if (t.equals("[")) return literal();
            if (Character.isDigit(t.charAt(0)) || t.charAt(0) == '.') {
                try { return escalar(Double.parseDouble(t)); } catch (NumberFormatException e) { throw new Calculadora.ErroSintaxe(t); }
            }
            if (t.equals("pi")) return escalar(Math.PI);
            if (ehFuncao(t)) {
                if (!aceitar("(")) throw new Calculadora.ErroSintaxe("falta ( depois de " + t);
                Matriz a = soma(), b = null;
                if (aceitar(",")) b = soma();
                if (!aceitar(")")) throw new Calculadora.ErroSintaxe("falta )");
                switch (t.toLowerCase(Locale.ROOT)) {
                    case "det": return escalar(a.determinante());
                    case "inv": return a.inversa();
                    case "trans": return a.transposta();
                    case "tr": return escalar(a.traco());
                    case "rref": case "ref": return a.escalonada();
                    case "rank": return escalar(a.caracteristica());
                    case "norm": case "abs": return escalar(a.norma());
                    case "identity": return identidade((int) Math.round(a.v[0][0]));
                    case "dot": if (b == null) throw new Calculadora.ErroSintaxe("dot(u, v)"); return escalar(a.produtoEscalar(b));
                    case "cross": if (b == null) throw new Calculadora.ErroSintaxe("cross(u, v)"); return a.produtoVetorial(b);
                    default:
                }
            }
            Matriz m = mem.get(t.toUpperCase(Locale.ROOT));
            if (m == null) throw new Calculadora.ErroSintaxe("a matriz " + t + " está vazia");
            return m;
        }

        // [[1,2],[3,4]] ou [1,2,3] (vetor coluna)
        Matriz literal() throws Calculadora.ErroSintaxe {
            List<double[]> lin = new ArrayList<>();
            if ("[".equals(ver())) {
                do {
                    if (!aceitar("[")) throw new Calculadora.ErroSintaxe("falta [");
                    lin.add(numeros());
                    if (!aceitar("]")) throw new Calculadora.ErroSintaxe("falta ]");
                } while (aceitar(","));
                if (!aceitar("]")) throw new Calculadora.ErroSintaxe("falta ]");
                int c = lin.get(0).length;
                for (double[] l : lin) if (l.length != c) throw new Calculadora.ErroSintaxe("linhas de tamanhos diferentes");
                return de(lin.toArray(new double[0][]));
            }
            double[] n = numeros();
            if (!aceitar("]")) throw new Calculadora.ErroSintaxe("falta ]");
            Matriz m = new Matriz(n.length, 1);
            for (int i = 0; i < n.length; i++) m.v[i][0] = n[i];
            return m;
        }

        double[] numeros() throws Calculadora.ErroSintaxe {
            List<Double> r = new ArrayList<>();
            do {
                Matriz x = soma();
                if (!x.ehEscalar()) throw new Calculadora.ErroSintaxe("dentro de [ ] só números");
                r.add(x.v[0][0]);
            } while (aceitar(","));
            double[] a = new double[r.size()];
            for (int i = 0; i < a.length; i++) a[i] = r.get(i);
            return a;
        }
    }
}
