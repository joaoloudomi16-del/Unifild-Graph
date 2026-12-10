package app.unifild.graph;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import javax.swing.*;

/** Aplicação Probabilidades: escolhe-se a distribuição, os parâmetros e a probabilidade a calcular. */
final class AppProbabilidades extends Aplicacao {
    private static final String[] DIST = {"distNormal", "distBinomial", "distPoisson", "distGeometric", "distStudent",
            "distChi2", "distFisher", "distExponential", "distUniform"};
    // nomes dos parâmetros de cada distribuição
    private static final String[][] PARAM = {{"μ", "σ"}, {"n", "p"}, {"λ"}, {"p"}, {"gl"}, {"gl"}, {"gl₁", "gl₂"}, {"λ"}, {"a", "b"}};
    private static final String[][] PADRAO = {{"0", "1"}, {"10", "0.5"}, {"3"}, {"0.25"}, {"10"}, {"4"}, {"5", "10"}, {"1"}, {"0", "1"}};
    private static final String[] TIPOS = {"P(X ≤ x)", "P(X ≥ x)", "P(a ≤ X ≤ b)", "P(X = x)", "probInverse"};

    private Escolha escDist, escTipo;
    private final JLabel[] lblParam = new JLabel[2];
    private final UnifildGraph.Campo[] campoParam = new UnifildGraph.Campo[2];
    private final JLabel lblA = new JLabel("x"), lblB = new JLabel("b");
    private UnifildGraph.Campo campoA, campoB;
    private JLabel lblResultado, lblResumo;
    private JPanel linhaB;
    private Grafico grafico;
    private Probabilidade.Distribuicao dist;
    private double regA = Double.NaN, regB = Double.NaN;   // zona pintada no gráfico

    AppProbabilidades(UnifildGraph g) { super(g); }

    @Override String id() { return "prob"; }

    @Override
    JComponent conteudo() {
        escDist = new Escolha(DIST, true, i -> mudouDistribuicao());
        escTipo = new Escolha(TIPOS, true, i -> mudouTipo());
        for (int i = 0; i < 2; i++) {
            lblParam[i] = new JLabel();
            campoParam[i] = campo(6, this::atualizar);
        }
        campoA = campo(8, this::atualizar);
        campoB = campo(8, this::atualizar);
        campoA.setText("1");
        campoB.setText("2");
        lblResultado = resultado();
        lblResumo = new JLabel(" ");
        lblResumo.putClientProperty("dica", Boolean.TRUE);

        JPanel params = new JPanel(new GridBagLayout());
        params.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 0, 4, 10);
        c.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < 2; i++) {
            c.gridy = i; c.gridx = 0; params.add(lblParam[i], c);
            c.gridx = 1; params.add(campoParam[i], c);
        }
        linhaB = linha(10, lblB, campoB);
        JPanel esq = cartao(new BorderLayout());
        esq.add(coluna(10,
                rotulo("probDist"), escDist, params,
                rotulo("probCalc"), escTipo,
                linha(10, lblA, campoA), linhaB,
                Box.createVerticalStrut(6), lblResultado, lblResumo), BorderLayout.NORTH);
        esq.setPreferredSize(new Dimension(340, 10));

        grafico = new Grafico();
        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setOpaque(false);
        p.add(esq, BorderLayout.WEST);
        p.add(grafico, BorderLayout.CENTER);
        mudouDistribuicao();
        return p;
    }

    private void mudouDistribuicao() {
        int d = escDist.indice();
        for (int i = 0; i < 2; i++) {
            boolean ha = i < PARAM[d].length;
            lblParam[i].setVisible(ha);
            campoParam[i].setVisible(ha);
            if (ha) {
                lblParam[i].setText(PARAM[d][i]);
                campoParam[i].setText(PADRAO[d][i]);
            }
        }
        atualizar();
    }

    private void mudouTipo() { atualizar(); }

    @Override
    void focar() { campoParam[0].requestFocusInWindow(); }

    private Probabilidade.Distribuicao criar() {
        int d = escDist.indice();
        double p0 = numero(campoParam[0]), p1 = PARAM[d].length > 1 ? numero(campoParam[1]) : 0;
        if (Double.isNaN(p0) || Double.isNaN(p1)) return null;
        try {
            return switch (d) {
                case 0 -> Probabilidade.normal(p0, p1);
                case 1 -> {
                    if (p0 != Math.rint(p0) || p0 > 100000) throw new IllegalArgumentException();
                    yield Probabilidade.binomial((int) p0, p1);
                }
                case 2 -> Probabilidade.poisson(p0);
                case 3 -> Probabilidade.geometrica(p0);
                case 4 -> Probabilidade.tStudent(p0);
                case 5 -> Probabilidade.quiQuadrado(p0);
                case 6 -> Probabilidade.fisher(p0, p1);
                case 7 -> Probabilidade.exponencial(p0);
                default -> Probabilidade.uniforme(p0, p1);
            };
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    void atualizar() {
        if (grafico == null) return;
        int tipo = escTipo.indice();
        dist = criar();
        int d = escDist.indice();
        for (int i = 0; i < PARAM[d].length; i++) marcarErro(campoParam[i], dist == null);
        boolean entre = tipo == 2, inversa = tipo == 4;
        lblA.setText(entre ? "a" : inversa ? "p" : "x");
        linhaB.setVisible(entre);
        regA = regB = Double.NaN;
        if (dist == null) {
            lblResultado.setText("—");
            lblResumo.setText(" ");
            grafico.repaint();
            return;
        }
        lblResumo.setText(tx("probMean") + " " + fmt(dist.media()) + "   ·   " + tx("probSd") + " " + fmt(dist.desvio()));
        double a = numero(campoA), b = numero(campoB);
        marcarErro(campoA, Double.isNaN(a) || (inversa && (a <= 0 || a >= 1)));
        marcarErro(campoB, entre && Double.isNaN(b));
        String r = "—";
        double inf = Double.NEGATIVE_INFINITY, sup = Double.POSITIVE_INFINITY;
        if (!Double.isNaN(a)) {
            switch (tipo) {
                case 0 -> { r = "P(X ≤ " + fmt(a) + ") = " + fmt(dist.cdf(a)); regA = inf; regB = a; }
                case 1 -> { r = "P(X ≥ " + fmt(a) + ") = " + fmt(dist.acima(a)); regA = a; regB = sup; }
                case 2 -> {
                    if (!Double.isNaN(b)) {
                        double lo = Math.min(a, b), hi = Math.max(a, b);
                        r = "P(" + fmt(lo) + " ≤ X ≤ " + fmt(hi) + ") = " + fmt(dist.entre(lo, hi));
                        regA = lo; regB = hi;
                    }
                }
                case 3 -> {
                    r = dist.discreta() ? "P(X = " + fmt(a) + ") = " + fmt(dist.pmf(a)) : "P(X = " + fmt(a) + ") = 0";
                    if (dist.discreta()) { regA = a; regB = a; }
                }
                default -> {
                    if (a > 0 && a < 1) {
                        double x = dist.inversa(a);
                        r = "x = " + fmt(x) + "   (P(X ≤ x) = " + fmt(a) + ")";
                        regA = inf; regB = x;
                    }
                }
            }
        }
        lblResultado.setText(r);
        grafico.repaint();
    }

    // gráfico da densidade (ou das barras) com a zona da probabilidade pintada
    private final class Grafico extends JComponent {
        @Override
        protected void paintComponent(Graphics gr) {
            Graphics2D g2 = (Graphics2D) gr.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            UnifildGraph.Estilo e = est();
            int w = getWidth(), h = getHeight();
            g2.setColor(e.cartao);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
            g2.setColor(e.borda);
            g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);
            if (dist == null) { g2.dispose(); return; }
            double[] iv = dist.intervalo();
            double x0 = iv[0], x1 = iv[1];
            int ml = 50, mr = 20, mt = 20, mb = 40;
            double ymax = 0;
            if (dist.discreta()) {
                for (double k = Math.ceil(x0); k <= x1; k++) ymax = Math.max(ymax, dist.pmf(k));
                x0 -= 0.6; x1 += 0.6;
            } else {
                for (int i = 0; i <= 400; i++) {
                    double y = dist.pmf(x0 + (x1 - x0) * i / 400);
                    if (Double.isFinite(y)) ymax = Math.max(ymax, y);
                }
            }
            if (ymax <= 0) ymax = 1;
            ymax *= 1.12;
            final double fx0 = x0, fx1 = x1, fy = ymax;
            java.util.function.DoubleUnaryOperator px = x -> ml + (x - fx0) / (fx1 - fx0) * (w - ml - mr);
            java.util.function.DoubleUnaryOperator py = y -> h - mb - y / fy * (h - mt - mb);
            Font pequena = new Font(e.fonte, Font.PLAIN, Math.max(11, e.tamanho - 4));
            g2.setFont(pequena);
            Color eixo = UnifildGraph.misturar(e.texto, e.cartao, 0.5f);
            g2.setColor(eixo);
            g2.drawLine(ml, h - mb, w - mr, h - mb);
            // marcas do eixo dos x
            FontMetrics fm = g2.getFontMetrics();
            double passo = passoBonito((x1 - x0) / 8);
            for (double v = Math.ceil(x0 / passo) * passo; v <= x1; v += passo) {
                int x = (int) px.applyAsDouble(v);
                g2.drawLine(x, h - mb, x, h - mb + 4);
                String s = fmt(Math.abs(v) < passo / 1e6 ? 0 : v);
                g2.drawString(s, x - fm.stringWidth(s) / 2, h - mb + 6 + fm.getAscent());
            }
            Color pinta = new Color(e.destaque.getRed(), e.destaque.getGreen(), e.destaque.getBlue(), 120);
            if (dist.discreta()) {
                double lado = Math.max(2, (w - ml - mr) / (x1 - x0) * 0.7);
                for (double k = Math.ceil(iv[0]); k <= iv[1]; k++) {
                    double y = dist.pmf(k);
                    double xc = px.applyAsDouble(k), yc = py.applyAsDouble(y);
                    boolean dentro = !Double.isNaN(regA) && k >= regA - 1e-9 && k <= regB + 1e-9;
                    g2.setColor(dentro ? e.destaque : UnifildGraph.misturar(e.texto, e.cartao, 0.6f));
                    g2.fill(new Rectangle2D.Double(xc - lado / 2, yc, lado, h - mb - yc));
                }
            } else {
                // zona pintada
                if (!Double.isNaN(regA)) {
                    double a = Math.max(x0, regA), b = Math.min(x1, regB);
                    if (b > a) {
                        Path2D z = new Path2D.Double();
                        z.moveTo(px.applyAsDouble(a), h - mb);
                        for (int i = 0; i <= 300; i++) {
                            double x = a + (b - a) * i / 300, y = Math.min(fy, dist.pmf(x));
                            z.lineTo(px.applyAsDouble(x), py.applyAsDouble(Double.isFinite(y) ? y : fy));
                        }
                        z.lineTo(px.applyAsDouble(b), h - mb);
                        z.closePath();
                        g2.setColor(pinta);
                        g2.fill(z);
                    }
                }
                Path2D c = new Path2D.Double();
                boolean primeiro = true;
                for (int i = 0; i <= 600; i++) {
                    double x = x0 + (x1 - x0) * i / 600, y = dist.pmf(x);
                    if (!Double.isFinite(y)) { primeiro = true; continue; }
                    double X = px.applyAsDouble(x), Y = py.applyAsDouble(Math.min(y, fy));
                    if (primeiro) c.moveTo(X, Y); else c.lineTo(X, Y);
                    primeiro = false;
                }
                g2.setColor(e.destaque);
                g2.setStroke(new BasicStroke(2.5f));
                g2.draw(c);
            }
            g2.dispose();
        }
    }

    static double passoBonito(double bruto) {
        if (!(bruto > 0)) return 1;
        double p = Math.pow(10, Math.floor(Math.log10(bruto))), r = bruto / p;
        return (r < 1.5 ? 1 : r < 3 ? 2 : r < 7 ? 5 : 10) * p;
    }

    @Override
    void icone(Graphics2D g2, int x, int y, int l, Color a, Color b) {
        // curva normal com a cauda pintada
        Path2D c = new Path2D.Double(), z = new Path2D.Double();
        double base = y + l * 0.88;
        z.moveTo(x + l * 0.62, base);
        for (int i = 0; i <= 60; i++) {
            double u = -3 + 6.0 * i / 60, X = x + l * (0.05 + 0.9 * i / 60), Y = base - l * 0.72 * Math.exp(-u * u / 2);
            if (i == 0) c.moveTo(X, Y); else c.lineTo(X, Y);
            if (X >= x + l * 0.62) z.lineTo(X, Y);
        }
        z.lineTo(x + l * 0.95, base);
        z.closePath();
        g2.setColor(new Color(a.getRed(), a.getGreen(), a.getBlue(), 150));
        g2.fill(z);
        g2.setColor(a);
        g2.draw(c);
        g2.setColor(b);
        g2.drawLine(x + l / 20, (int) base, x + l * 19 / 20, (int) base);
    }
}
