package app.unifild.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Número complexo a + bi, com uma pequena calculadora própria ({@link #calcular(String, boolean)}).
 * <pre>{@code
 * Complexo z = Complexo.calcular("(2+3i)*(1-i)", false);   // 5+i
 * z.texto();        // "5+i"
 * z.textoPolar();   // "5.0990195136∠0.1973955598"
 * }</pre>
 */
public final class Complexo {
    public final double re, im;

    public static final Complexo I = new Complexo(0, 1);

    public Complexo(double re, double im) {
        // + 0.0 tira o "−0": sem isto, √(−4) dava −2i (o argumento de −4 − 0i é −π)
        this.re = re + 0.0;
        this.im = im + 0.0;
    }

    public static Complexo real(double v) { return new Complexo(v, 0); }

    public static Complexo polar(double r, double theta) { return new Complexo(r * Math.cos(theta), r * Math.sin(theta)); }

    public Complexo mais(Complexo o) { return new Complexo(re + o.re, im + o.im); }
    public Complexo menos(Complexo o) { return new Complexo(re - o.re, im - o.im); }
    public Complexo vezes(Complexo o) { return new Complexo(re * o.re - im * o.im, re * o.im + im * o.re); }
    public Complexo vezes(double k) { return new Complexo(re * k, im * k); }

    public Complexo dividir(Complexo o) {
        double d = o.re * o.re + o.im * o.im;
        if (d == 0) throw new ArithmeticException("divisão por zero");
        return new Complexo((re * o.re + im * o.im) / d, (im * o.re - re * o.im) / d);
    }

    public Complexo negativo() { return new Complexo(-re, -im); }
    public Complexo conjugado() { return new Complexo(re, -im); }
    public double modulo() { return Math.hypot(re, im); }
    public double argumento() { return Math.atan2(im, re); }

    public Complexo exp() { return polar(Math.exp(re), im); }

    public Complexo ln() {
        if (re == 0 && im == 0) throw new ArithmeticException("ln(0)");
        return new Complexo(Math.log(modulo()), argumento());
    }

    public Complexo potencia(Complexo w) {
        if (re == 0 && im == 0) {
            if (w.re > 0) return real(0);
            throw new ArithmeticException("0^w");
        }
        // expoente inteiro: multiplicações exatas (evita 1.0000000000000002 em (1+i)^2)
        if (w.im == 0 && w.re == Math.rint(w.re) && Math.abs(w.re) <= 64) {
            int n = (int) Math.abs(w.re);
            Complexo r = real(1), b = this;
            while (n > 0) { if ((n & 1) == 1) r = r.vezes(b); b = b.vezes(b); n >>= 1; }
            return w.re < 0 ? real(1).dividir(r) : r;
        }
        return w.vezes(ln()).exp();
    }

    public Complexo raiz() { return potencia(real(0.5)); }

    public Complexo sin() { return new Complexo(Math.sin(re) * Math.cosh(im), Math.cos(re) * Math.sinh(im)); }
    public Complexo cos() { return new Complexo(Math.cos(re) * Math.cosh(im), -Math.sin(re) * Math.sinh(im)); }
    public Complexo tan() { return sin().dividir(cos()); }

    public boolean ehReal() { return Math.abs(im) < 1e-12 * Math.max(1, Math.abs(re)); }

    private static double limpar(double v) {
        if (Math.abs(v) < 1e-12) return 0;
        double r = Math.rint(v);
        return Math.abs(v - r) < 1e-10 * Math.max(1, Math.abs(v)) ? r : v;
    }

    /** a+bi, com 10 algarismos significativos. */
    public String texto() {
        double a = limpar(re), b = limpar(im);
        if (Math.abs(b) < 1e-12 * Math.max(1, Math.abs(a))) b = 0;
        if (Math.abs(a) < 1e-12 * Math.max(1, Math.abs(b))) a = 0;
        if (b == 0) return Calculadora.formatar(a);
        String bi = Math.abs(b) == 1 ? "i" : Calculadora.formatar(Math.abs(b)) + "i";
        if (a == 0) return (b < 0 ? "−" : "") + bi;
        return Calculadora.formatar(a) + (b < 0 ? "−" : "+") + bi;
    }

    /** r∠θ (θ em radianos, ou em graus se {@code graus}). */
    public String textoPolar(boolean graus) {
        double t = argumento();
        return Calculadora.formatar(limpar(modulo())) + "∠" + Calculadora.formatar(limpar(graus ? Math.toDegrees(t) : t)) + (graus ? "°" : "");
    }

    @Override public String toString() { return texto(); }

    // ===================== CALCULADORA DE COMPLEXOS =====================

    /** true se a conta tem a unidade imaginária i (sozinha, não dentro de um nome como "int" ou "sin"). */
    public static boolean temI(String expressao) {
        String s = expressao.toLowerCase(Locale.ROOT);
        for (int k = 0; k < s.length(); k++) {
            if (s.charAt(k) != 'i') continue;
            boolean antes = k > 0 && Character.isLetter(s.charAt(k - 1));
            boolean depois = k + 1 < s.length() && Character.isLetter(s.charAt(k + 1));
            if (!antes && !depois) return true;
        }
        return false;
    }

    /**
     * Calcula uma conta com números complexos: + − × ÷ ^, parênteses, i, π, e, e as funções
     * sqrt (√), exp, ln, log, sin, cos, tan, abs, arg, conj, re, im e polar(r, θ).
     */
    public static Complexo calcular(String expressao, boolean graus) throws Calculadora.ErroSintaxe, Calculadora.ErroMatematico {
        Leitor l = new Leitor(fichas(expressao), graus);
        try {
            Complexo r = l.soma();
            if (l.pos < l.f.size()) throw new Calculadora.ErroSintaxe("sobra " + l.f.get(l.pos));
            if (Double.isNaN(r.re) || Double.isNaN(r.im) || Double.isInfinite(r.re) || Double.isInfinite(r.im))
                throw new Calculadora.ErroMatematico("indefinido");
            return r;
        } catch (ArithmeticException e) {
            throw new Calculadora.ErroMatematico(e.getMessage());
        }
    }

    private static List<String> fichas(String e) throws Calculadora.ErroSintaxe {
        String s = e.replace('−', '-').replace('×', '*').replace('÷', '/').replace("·", "*")
                .replace("π", "pi").replace("√", "sqrt").replace("∠", ",").replace(" ", "");
        List<String> r = new ArrayList<>();
        int k = 0;
        while (k < s.length()) {
            char c = s.charAt(k);
            if (Character.isDigit(c) || c == '.') {
                int j = k;
                while (j < s.length() && (Character.isDigit(s.charAt(j)) || s.charAt(j) == '.')) j++;
                if (j < s.length() && (s.charAt(j) == 'E') && j + 1 < s.length()
                        && (Character.isDigit(s.charAt(j + 1)) || s.charAt(j + 1) == '-')) {
                    j += 2;
                    while (j < s.length() && Character.isDigit(s.charAt(j))) j++;
                }
                r.add(s.substring(k, j));
                k = j;
            } else if (Character.isLetter(c)) {
                int j = k;
                while (j < s.length() && Character.isLetter(s.charAt(j))) j++;
                String nome = s.substring(k, j).toLowerCase(Locale.ROOT);
                // "2pi i", "ie" ...: separa as constantes coladas
                while (!nome.isEmpty()) {
                    String achado = null;
                    for (String f : new String[]{"sqrt", "exp", "ln", "log", "sin", "cos", "tan", "abs", "arg",
                            "conj", "re", "im", "polar", "pi", "e", "i"}) {
                        if (nome.startsWith(f)) { achado = f; break; }
                    }
                    if (achado == null) throw new Calculadora.ErroSintaxe("nome desconhecido: " + nome);
                    // "im"/"re" só são funções se vierem antes de "("
                    if ((achado.equals("im") || achado.equals("re")) && nome.length() == achado.length()
                            && !(j < s.length() && s.charAt(j) == '(')) {
                        achado = achado.substring(0, 1);
                        if (!achado.equals("i") && !achado.equals("e")) throw new Calculadora.ErroSintaxe(nome);
                    }
                    r.add(achado);
                    nome = nome.substring(achado.length());
                }
                k = j;
            } else if ("+-*/^(),".indexOf(c) >= 0) {
                r.add(String.valueOf(c));
                k++;
            } else if (c == '²') { r.add("^"); r.add("2"); k++; }
            else if (c == '³') { r.add("^"); r.add("3"); k++; }
            else throw new Calculadora.ErroSintaxe("símbolo " + c);
        }
        // multiplicação implícita: 2i, 3(…), )(, i pi, )2
        List<String> out = new ArrayList<>();
        for (int a = 0; a < r.size(); a++) {
            String x = r.get(a);
            if (!out.isEmpty()) {
                String p = out.get(out.size() - 1);
                boolean fimValor = p.equals(")") || p.equals("i") || p.equals("pi") || p.equals("e") || Character.isDigit(p.charAt(0)) || p.charAt(0) == '.';
                boolean inicioValor = x.equals("(") || Character.isLetter(x.charAt(0)) || Character.isDigit(x.charAt(0)) || x.charAt(0) == '.';
                if (fimValor && inicioValor) out.add("*");
            }
            out.add(x);
        }
        return out;
    }

    private static final class Leitor {
        final List<String> f;
        final boolean graus;
        int pos;

        Leitor(List<String> f, boolean graus) { this.f = f; this.graus = graus; }

        String ver() { return pos < f.size() ? f.get(pos) : null; }
        boolean aceitar(String s) { if (s.equals(ver())) { pos++; return true; } return false; }

        Complexo soma() throws Calculadora.ErroSintaxe {
            Complexo r = produto();
            while (true) {
                if (aceitar("+")) r = r.mais(produto());
                else if (aceitar("-")) r = r.menos(produto());
                else return r;
            }
        }

        Complexo produto() throws Calculadora.ErroSintaxe {
            Complexo r = unario();
            while (true) {
                if (aceitar("*")) r = r.vezes(unario());
                else if (aceitar("/")) r = r.dividir(unario());
                else return r;
            }
        }

        Complexo unario() throws Calculadora.ErroSintaxe {
            if (aceitar("-")) return unario().negativo();
            if (aceitar("+")) return unario();
            return potencia();
        }

        Complexo potencia() throws Calculadora.ErroSintaxe {
            Complexo b = primario();
            if (aceitar("^")) return b.potencia(unario());
            return b;
        }

        Complexo primario() throws Calculadora.ErroSintaxe {
            String t = ver();
            if (t == null) throw new Calculadora.ErroSintaxe("falta um valor");
            pos++;
            if (t.equals("(")) {
                Complexo r = soma();
                if (!aceitar(")")) throw new Calculadora.ErroSintaxe("falta )");
                return r;
            }
            if (Character.isDigit(t.charAt(0)) || t.charAt(0) == '.') {
                try { return real(Double.parseDouble(t)); } catch (NumberFormatException e) { throw new Calculadora.ErroSintaxe(t); }
            }
            switch (t) {
                case "i": return I;
                case "pi": return real(Math.PI);
                case "e": return real(Math.E);
                default:
            }
            // funções
            if (!aceitar("(")) throw new Calculadora.ErroSintaxe("falta ( depois de " + t);
            Complexo a = soma(), b = null;
            if (aceitar(",")) b = soma();
            if (!aceitar(")")) throw new Calculadora.ErroSintaxe("falta )");
            double k = graus ? Math.PI / 180 : 1;
            switch (t) {
                case "sqrt": return a.raiz();
                case "exp": return a.exp();
                case "ln": return a.ln();
                case "log": return b == null ? a.ln().vezes(1 / Math.log(10)) : b.ln().dividir(a.ln());
                case "sin": return a.vezes(k).sin();
                case "cos": return a.vezes(k).cos();
                case "tan": return a.vezes(k).tan();
                case "abs": return real(a.modulo());
                case "arg": return real(a.argumento() / k);
                case "conj": return a.conjugado();
                case "re": return real(a.re);
                case "im": return real(a.im);
                case "polar":
                    if (b == null) throw new Calculadora.ErroSintaxe("polar(r, θ)");
                    return polar(a.re, b.re * k);
                default: throw new Calculadora.ErroSintaxe(t);
            }
        }
    }

    // ===================== RAÍZES DE POLINÓMIOS =====================

    /**
     * Todas as raízes (reais e complexas) de um polinómio, pelo método de Durand–Kerner.
     * {@code coef[0]} é o coeficiente do termo de maior grau.
     */
    public static Complexo[] raizes(double... coef) {
        int i0 = 0;
        while (i0 < coef.length && coef[i0] == 0) i0++;
        int n = coef.length - i0 - 1;
        if (n < 1) return new Complexo[0];
        double lider = coef[i0];
        double[] a = new double[n + 1];
        for (int k = 0; k <= n; k++) a[k] = coef[i0 + k] / lider;
        Complexo[] z = new Complexo[n];
        Complexo semente = new Complexo(0.4, 0.9);
        for (int k = 0; k < n; k++) z[k] = semente.potencia(real(k));
        for (int it = 0; it < 2000; it++) {
            double maior = 0;
            for (int k = 0; k < n; k++) {
                Complexo num = real(1);                           // p(z) por Horner
                num = real(a[0]);
                for (int m = 1; m <= n; m++) num = num.vezes(z[k]).mais(real(a[m]));
                Complexo den = real(1);
                for (int m = 0; m < n; m++) if (m != k) den = den.vezes(z[k].menos(z[m]));
                Complexo d = den.modulo() == 0 ? real(1e-9) : num.dividir(den);
                z[k] = z[k].menos(d);
                maior = Math.max(maior, d.modulo());
            }
            if (maior < 1e-14) break;
        }
        // arredonda o ruído
        for (int k = 0; k < n; k++) {
            double re = Math.abs(z[k].re) < 1e-10 ? 0 : z[k].re, im = Math.abs(z[k].im) < 1e-9 ? 0 : z[k].im;
            z[k] = new Complexo(re, im);
        }
        java.util.Arrays.sort(z, (p, q) -> p.re != q.re ? Double.compare(p.re, q.re) : Double.compare(q.im, p.im));
        return z;
    }
}
