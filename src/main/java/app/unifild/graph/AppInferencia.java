package app.unifild.graph;

import java.awt.*;
import java.awt.geom.Path2D;
import javax.swing.*;

/** Aplicação Inferência: testes de hipóteses e intervalos de confiança. */
final class AppInferencia extends Aplicacao {
    private static final String[] MODOS = {"infTest", "infInterval"};
    private static final String[] TIPOS = {"infMeanT", "infMeanZ", "infProp", "infTwoMeans", "infTwoProps"};
    private static final String[][] CAMPOS = {
            {"x̄", "s", "n"}, {"x̄", "σ", "n"}, {"x", "n"}, {"x̄₁", "s₁", "n₁", "x̄₂", "s₂", "n₂"}, {"x₁", "n₁", "x₂", "n₂"}};
    private static final String[][] PADRAO = {
            {"5.2", "1.1", "30"}, {"5.2", "1", "30"}, {"60", "100"}, {"5.2", "1.1", "30", "4.8", "1.3", "35"}, {"60", "100", "45", "100"}};
    private static final String[] H0 = {"μ₀", "μ₀", "p₀", null, null};
    private static final String[] H0_PADRAO = {"5", "5", "0.5", null, null};

    private Escolha escModo, escTipo, escHa;
    private final JLabel[] lbl = new JLabel[6];
    private final UnifildGraph.Campo[] campos = new UnifildGraph.Campo[6];
    private JLabel lblH0, lblNivel;
    private UnifildGraph.Campo campoH0, campoNivel;
    private JPanel linhaH0, linhaHa;
    private final JLabel[] saida = new JLabel[4];
    private Grafico grafico;
    private Inferencia.Resultado ultimo;
    private Inferencia.Intervalo ultimoIv;

    AppInferencia(UnifildGraph g) { super(g); }

    @Override String id() { return "inf"; }

    @Override
    JComponent conteudo() {
        escModo = new Escolha(MODOS, true, i -> mudou());
        escTipo = new Escolha(TIPOS, true, i -> mudouTipo());
        escHa = new Escolha(new String[]{"≠", "<", ">"}, false, i -> atualizar());
        JPanel grelha = new JPanel(new GridBagLayout());
        grelha.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 0, 4, 10);
        c.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < 6; i++) {
            lbl[i] = new JLabel();
            campos[i] = campo(6, this::atualizar);
            c.gridy = i % 3; c.gridx = (i / 3) * 2; grelha.add(lbl[i], c);
            c.gridx++; grelha.add(campos[i], c);
        }
        lblH0 = new JLabel();
        campoH0 = campo(6, this::atualizar);
        lblNivel = new JLabel();
        campoNivel = campo(6, this::atualizar);
        linhaH0 = linha(10, lblH0, campoH0);
        JLabel ha = new JLabel("Hₐ");
        linhaHa = linha(10, ha, escHa);
        for (int i = 0; i < saida.length; i++) {
            saida[i] = i <= 1 ? resultado() : new JLabel(" ");
        }
        JPanel esq = cartao(new BorderLayout());
        esq.add(coluna(10, escModo, escTipo, grelha, linhaH0, linhaHa, linha(10, lblNivel, campoNivel),
                Box.createVerticalStrut(6), saida[0], saida[1], saida[2], saida[3]), BorderLayout.NORTH);
        esq.setPreferredSize(new Dimension(380, 10));
        grafico = new Grafico();
        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setOpaque(false);
        p.add(esq, BorderLayout.WEST);
        p.add(grafico, BorderLayout.CENTER);
        mudouTipo();
        return p;
    }

    private void mudouTipo() {
        int t = escTipo.indice();
        for (int i = 0; i < 6; i++) {
            boolean ha = i < CAMPOS[t].length;
            lbl[i].setVisible(ha);
            campos[i].setVisible(ha);
            if (ha) { lbl[i].setText(CAMPOS[t][i]); campos[i].setText(PADRAO[t][i]); }
        }
        if (H0[t] != null) campoH0.setText(H0_PADRAO[t]);
        mudou();
    }

    private void mudou() {
        boolean teste = escModo.indice() == 0;
        int t = escTipo.indice();
        linhaH0.setVisible(teste && H0[t] != null);
        linhaHa.setVisible(teste);
        lblH0.setText("H₀: " + (H0[t] == null ? "" : H0[t]));
        lblNivel.setText(teste ? "α" : tx("infConfidence"));
        campoNivel.setText(teste ? "0.05" : "0.95");
        atualizar();
    }

    @Override void focar() { campos[0].requestFocusInWindow(); }

    @Override
    void atualizar() {
        if (grafico == null) return;
        boolean teste = escModo.indice() == 0;
        int t = escTipo.indice();
        double[] v = new double[CAMPOS[t].length];
        boolean ok = true;
        for (int i = 0; i < v.length; i++) {
            v[i] = numero(campos[i]);
            boolean mal = Double.isNaN(v[i]);
            marcarErro(campos[i], mal);
            ok &= !mal;
        }
        double h0 = numero(campoH0), nivel = numero(campoNivel);
        marcarErro(campoNivel, !(nivel > 0 && nivel < 1));
        ok &= nivel > 0 && nivel < 1;
        if (teste && H0[t] != null) { marcarErro(campoH0, Double.isNaN(h0)); ok &= !Double.isNaN(h0); }
        ultimo = null;
        ultimoIv = null;
        for (JLabel l : saida) l.setText(" ");
        if (!ok) { saida[0].setText("—"); grafico.repaint(); return; }
        Inferencia.Hipotese ha = Inferencia.Hipotese.values()[escHa.indice()];
        try {
            if (teste) {
                ultimo = switch (t) {
                    case 0 -> Inferencia.testeMedia(v[0], v[1], inteiro(v[2]), h0, ha);
                    case 1 -> Inferencia.testeMediaZ(v[0], v[1], inteiro(v[2]), h0, ha);
                    case 2 -> Inferencia.testeProporcao(inteiro(v[0]), inteiro(v[1]), h0, ha);
                    case 3 -> Inferencia.testeDuasMedias(v[0], v[1], inteiro(v[2]), v[3], v[4], inteiro(v[5]), ha);
                    default -> Inferencia.testeDuasProporcoes(inteiro(v[0]), inteiro(v[1]), inteiro(v[2]), inteiro(v[3]), ha);
                };
                saida[0].setText(ultimo.nome() + " = " + fmt(ultimo.estatistica()));
                saida[1].setText("p = " + fmt(ultimo.p()));
                if (!Double.isNaN(ultimo.gl())) saida[2].setText(tx("infDf") + ": " + fmt(Math.round(ultimo.gl() * 1000) / 1000.0));
                saida[3].setText(ultimo.rejeita(nivel) ? tx("infReject") : tx("infNoReject"));
            } else {
                ultimoIv = switch (t) {
                    case 0 -> Inferencia.intervaloMedia(v[0], v[1], inteiro(v[2]), nivel);
                    case 1 -> Inferencia.intervaloMediaZ(v[0], v[1], inteiro(v[2]), nivel);
                    case 2 -> Inferencia.intervaloProporcao(inteiro(v[0]), inteiro(v[1]), nivel);
                    case 3 -> Inferencia.intervaloDuasMedias(v[0], v[1], inteiro(v[2]), v[3], v[4], inteiro(v[5]), nivel);
                    default -> Inferencia.intervaloDuasProporcoes(inteiro(v[0]), inteiro(v[1]), inteiro(v[2]), inteiro(v[3]), nivel);
                };
                saida[0].setText("[" + fmt(ultimoIv.inferior()) + " ; " + fmt(ultimoIv.superior()) + "]");
                saida[1].setText(" ");
                saida[2].setText(tx("infEstimate") + ": " + fmt(ultimoIv.estimativa()) + "   ·   " + tx("infMargin") + ": " + fmt(ultimoIv.margem()));
                saida[3].setText(tx("infCritical") + ": " + fmt(ultimoIv.critico())
                        + (Double.isNaN(ultimoIv.gl()) ? "" : "   ·   " + tx("infDf") + ": " + fmt(Math.round(ultimoIv.gl() * 1000) / 1000.0)));
            }
        } catch (IllegalArgumentException | ArithmeticException e) {
            saida[0].setText("—");
            saida[1].setText(e.getMessage() == null ? " " : e.getMessage());
        }
        grafico.repaint();
    }

    private static int inteiro(double v) {
        if (v != Math.rint(v) || Math.abs(v) > 1e9) throw new IllegalArgumentException("n");
        return (int) v;
    }

    // distribuição da estatística (z ou t) com o valor-p (ou o nível de confiança) pintado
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
            Probabilidade.Distribuicao d;
            double a, b;           // zona pintada
            String marca = null;
            double xm = Double.NaN;
            if (ultimo != null) {
                d = Double.isNaN(ultimo.gl()) ? Probabilidade.normal(0, 1) : Probabilidade.tStudent(ultimo.gl());
                double s = ultimo.estatistica();
                Inferencia.Hipotese ha = Inferencia.Hipotese.values()[escHa.indice()];
                xm = s;
                marca = ultimo.nome() + " = " + fmt(s);
                if (ha == Inferencia.Hipotese.MENOR) { a = Double.NEGATIVE_INFINITY; b = s; }
                else if (ha == Inferencia.Hipotese.MAIOR) { a = s; b = Double.POSITIVE_INFINITY; }
                else { a = -Math.abs(s); b = Math.abs(s); }
            } else if (ultimoIv != null) {
                d = Double.isNaN(ultimoIv.gl()) ? Probabilidade.normal(0, 1) : Probabilidade.tStudent(ultimoIv.gl());
                a = -ultimoIv.critico();
                b = ultimoIv.critico();
            } else { g2.dispose(); return; }
            boolean caudas = ultimo != null && Inferencia.Hipotese.values()[escHa.indice()] == Inferencia.Hipotese.DIFERENTE;
            double x0 = -4.5, x1 = 4.5;
            if (Double.isFinite(xm)) { x0 = Math.min(x0, xm - 0.5); x1 = Math.max(x1, xm + 0.5); }
            int ml = 30, mr = 30, mt = 30, mb = 40;
            double ymax = d.pmf(0) * 1.15;
            final double fx0 = x0, fx1 = x1;
            java.util.function.DoubleUnaryOperator px = x -> ml + (x - fx0) / (fx1 - fx0) * (w - ml - mr);
            java.util.function.DoubleUnaryOperator py = y -> h - mb - y / ymax * (h - mt - mb);
            Color pinta = new Color(e.destaque.getRed(), e.destaque.getGreen(), e.destaque.getBlue(), 120);
            g2.setColor(pinta);
            if (caudas) {
                pintar(g2, d, px, py, x0, a, h - mb);
                pintar(g2, d, px, py, b, x1, h - mb);
            } else pintar(g2, d, px, py, Math.max(x0, a), Math.min(x1, b), h - mb);
            Path2D c = new Path2D.Double();
            for (int i = 0; i <= 500; i++) {
                double x = x0 + (x1 - x0) * i / 500;
                if (i == 0) c.moveTo(px.applyAsDouble(x), py.applyAsDouble(d.pmf(x)));
                else c.lineTo(px.applyAsDouble(x), py.applyAsDouble(d.pmf(x)));
            }
            g2.setColor(e.destaque);
            g2.setStroke(new BasicStroke(2.5f));
            g2.draw(c);
            g2.setColor(UnifildGraph.misturar(e.texto, e.cartao, 0.5f));
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(ml, h - mb, w - mr, h - mb);
            g2.setFont(new Font(e.fonte, Font.PLAIN, Math.max(11, e.tamanho - 4)));
            FontMetrics fm = g2.getFontMetrics();
            for (int k = (int) Math.ceil(x0); k <= x1; k++) {
                int x = (int) px.applyAsDouble(k);
                g2.drawLine(x, h - mb, x, h - mb + 4);
                String s = String.valueOf(k).replace('-', '−');
                g2.drawString(s, x - fm.stringWidth(s) / 2, h - mb + 6 + fm.getAscent());
            }
            if (marca != null) {
                int x = (int) px.applyAsDouble(xm);
                g2.setColor(e.texto);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{6, 4}, 0));
                g2.drawLine(x, mt, x, h - mb);
                g2.setFont(new Font(e.fonte, Font.BOLD, Math.max(12, e.tamanho - 2)));
                g2.drawString(marca, Math.min(w - mr - g2.getFontMetrics().stringWidth(marca), x + 6), mt + 14);
            }
            g2.dispose();
        }

        private void pintar(Graphics2D g2, Probabilidade.Distribuicao d, java.util.function.DoubleUnaryOperator px,
                            java.util.function.DoubleUnaryOperator py, double a, double b, int base) {
            if (!(b > a)) return;
            Path2D z = new Path2D.Double();
            z.moveTo(px.applyAsDouble(a), base);
            for (int i = 0; i <= 200; i++) {
                double x = a + (b - a) * i / 200;
                z.lineTo(px.applyAsDouble(x), py.applyAsDouble(d.pmf(x)));
            }
            z.lineTo(px.applyAsDouble(b), base);
            z.closePath();
            g2.fill(z);
        }
    }

    @Override
    void icone(Graphics2D g2, int x, int y, int l, Color a, Color b) {
        // duas curvas e o intervalo por baixo
        double base = y + l * 0.72;
        for (int k = 0; k < 2; k++) {
            Path2D c = new Path2D.Double();
            double desl = k == 0 ? -0.12 : 0.12;
            for (int i = 0; i <= 50; i++) {
                double u = -3 + 6.0 * i / 50, X = x + l * (0.08 + desl + 0.84 * i / 50), Y = base - l * 0.6 * Math.exp(-u * u / 2);
                if (i == 0) c.moveTo(X, Y); else c.lineTo(X, Y);
            }
            g2.setColor(k == 0 ? b : a);
            g2.draw(c);
        }
        g2.setColor(a);
        int yy = (int) (y + l * 0.9);
        g2.drawLine(x + l / 4, yy, x + l * 3 / 4, yy);
        g2.drawLine(x + l / 4, yy - l / 14, x + l / 4, yy + l / 14);
        g2.drawLine(x + l * 3 / 4, yy - l / 14, x + l * 3 / 4, yy + l / 14);
    }
}
