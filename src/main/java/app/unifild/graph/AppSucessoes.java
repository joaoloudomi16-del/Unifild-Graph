package app.unifild.graph;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

/** Aplicação Sucessões: até três sucessões (u, v, w), por termo geral ou por recorrência, com tabela e gráfico. */
final class AppSucessoes extends Aplicacao {
    private static final String[] NOMES = {"u", "v", "w"};
    private static final String[] TIPOS = {"seqExplicit", "seqRecursive"};
    private static final String[] PADRAO = {"2n+1", "", ""};

    private final Escolha[] escTipo = new Escolha[3];
    private final UnifildGraph.Campo[] campoExp = new UnifildGraph.Campo[3], campoU0 = new UnifildGraph.Campo[3];
    private final JLabel[] lblExp = new JLabel[3], lblU0 = new JLabel[3], lblSoma = new JLabel[3];
    private UnifildGraph.Campo campoDe, campoAte, campoN0;
    private final Sucessao[] suc = new Sucessao[3];
    private int de = 0, ate = 20;
    private Modelo modelo;
    private JTable tabela;
    private Grafico grafico;
    private final CardLayout cartoes = new CardLayout();
    private JPanel vistas;
    private UnifildGraph.Botao btTabela, btGrafico;
    private boolean vendoGrafico;

    AppSucessoes(UnifildGraph g) { super(g); }

    @Override String id() { return "seq"; }

    @Override
    JComponent conteudo() {
        JPanel defs = new JPanel(new GridBagLayout());
        defs.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 0, 5, 8);
        c.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < 3; i++) {
            final int k = i;
            escTipo[i] = new Escolha(TIPOS, true, x -> mudouTipo(k));
            lblExp[i] = new JLabel();
            lblExp[i].putClientProperty("corFuncao", Boolean.TRUE);
            lblExp[i].setForeground(UnifildGraph.corFuncao(i));
            campoExp[i] = campo(16, this::atualizar);
            campoExp[i].setText(PADRAO[i]);
            lblU0[i] = new JLabel();
            campoU0[i] = campo(5, this::atualizar);
            campoU0[i].setText("1");
            lblSoma[i] = new JLabel(" ");
            lblSoma[i].putClientProperty("dica", Boolean.TRUE);
            c.gridy = i * 2; c.gridx = 0; defs.add(escTipo[i], c);
            c.gridx = 1; defs.add(lblExp[i], c);
            c.gridx = 2; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; defs.add(campoExp[i], c);
            c.fill = GridBagConstraints.NONE; c.weightx = 0;
            c.gridx = 3; defs.add(lblU0[i], c);
            c.gridx = 4; defs.add(campoU0[i], c);
            c.gridy = i * 2 + 1; c.gridx = 1; c.gridwidth = 4; c.insets = new Insets(0, 0, 6, 8);
            defs.add(lblSoma[i], c);
            c.gridwidth = 1; c.insets = new Insets(5, 0, 5, 8);
        }
        campoN0 = campo(4, this::atualizar);
        campoN0.setText("0");
        campoDe = campo(4, this::atualizar);
        campoDe.setText("0");
        campoAte = campo(4, this::atualizar);
        campoAte.setText("20");
        btTabela = botao(true, "funcTable", e -> verGrafico(false));
        btGrafico = botao(true, "funcGraph", e -> verGrafico(true));
        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        barra.add(linha(8, rotulo("seqStart"), campoN0, Box.createHorizontalStrut(14), new JLabel("n:"), campoDe,
                new JLabel("→"), campoAte), BorderLayout.WEST);
        barra.add(linha(8, btTabela, btGrafico), BorderLayout.EAST);

        modelo = new Modelo();
        tabela = new JTable(modelo);
        tabela.setFillsViewportHeight(true);
        tabela.setRowHeight(28);
        tabela.getTableHeader().setReorderingAllowed(false);
        JScrollPane sc = new JScrollPane(tabela);
        grafico = new Grafico();
        vistas = new JPanel(cartoes);
        vistas.setOpaque(false);
        vistas.add(sc, "t");
        vistas.add(grafico, "g");

        JPanel cima = cartao(new BorderLayout(0, 10));
        cima.add(defs, BorderLayout.CENTER);
        cima.add(barra, BorderLayout.SOUTH);
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        p.add(cima, BorderLayout.NORTH);
        p.add(vistas, BorderLayout.CENTER);
        for (int i = 0; i < 3; i++) mudouTipo(i);
        return p;
    }

    private void mudouTipo(int i) {
        boolean rec = escTipo[i].indice() == 1;
        lblU0[i].setVisible(rec);
        campoU0[i].setVisible(rec);
        atualizar();
    }

    private void verGrafico(boolean g) {
        vendoGrafico = g;
        cartoes.show(vistas, g ? "g" : "t");
        estiloBotoes();
    }

    private void estiloBotoes() {
        UnifildGraph.Estilo e = est();
        btTabela.setBackground(vendoGrafico ? e.campo : e.destaque);
        btTabela.setForeground(vendoGrafico ? e.texto : e.destaqueTexto);
        btGrafico.setBackground(vendoGrafico ? e.destaque : e.campo);
        btGrafico.setForeground(vendoGrafico ? e.destaqueTexto : e.texto);
    }

    @Override void focar() { campoExp[0].requestFocusInWindow(); }

    @Override
    void atualizar() {
        if (modelo == null) return;
        double n0 = numero(campoN0), a = numero(campoDe), b = numero(campoAte);
        int n0i = Double.isNaN(n0) ? 0 : (int) Math.round(n0);
        boolean intervaloOk = !Double.isNaN(a) && !Double.isNaN(b) && b >= a && b - a <= 5000;
        marcarErro(campoDe, !intervaloOk);
        marcarErro(campoAte, !intervaloOk);
        if (intervaloOk) { de = (int) Math.round(a); ate = (int) Math.round(b); }
        for (int i = 0; i < 3; i++) {
            boolean rec = escTipo[i].indice() == 1;
            lblExp[i].setText(rec ? NOMES[i] + "(n+1) =" : NOMES[i] + "(n) =");
            lblU0[i].setText(NOMES[i] + "(" + n0i + ") =");
            String s = campoExp[i].getText().trim();
            suc[i] = null;
            lblSoma[i].setText(" ");
            if (s.isEmpty()) { marcarErro(campoExp[i], false); continue; }
            try {
                if (rec) {
                    double u0 = numero(campoU0[i]);
                    marcarErro(campoU0[i], Double.isNaN(u0));
                    if (Double.isNaN(u0)) continue;
                    suc[i] = Sucessao.recorrente(NOMES[i], s, u0, n0i);
                } else suc[i] = Sucessao.explicita(NOMES[i], s, n0i);
                marcarErro(campoExp[i], false);
                lblSoma[i].setText("Σ " + NOMES[i] + "(n), n = " + Math.max(de, n0i) + "…" + ate + "  =  " + fmt(suc[i].soma(de, ate)));
            } catch (Calculadora.ErroSintaxe e) {
                marcarErro(campoExp[i], true);
            }
        }
        modelo.fireTableStructureChanged();
        estiloTabela();
        estiloBotoes();
        grafico.repaint();
    }

    private void estiloTabela() {
        UnifildGraph.Estilo e = est();
        tabela.setBackground(e.cartao);
        tabela.setForeground(e.texto);
        tabela.setGridColor(e.borda);
        tabela.setSelectionBackground(e.destaque);
        tabela.setSelectionForeground(e.destaqueTexto);
        tabela.setFont(new Font(e.fonte, Font.PLAIN, e.tamanho));
        tabela.setRowHeight(e.tamanho + 14);
        tabela.getTableHeader().setBackground(e.campo);
        tabela.getTableHeader().setForeground(e.texto);
        tabela.getTableHeader().setFont(new Font(e.fonte, Font.BOLD, e.tamanho));
        DefaultTableCellRenderer r = new DefaultTableCellRenderer();
        r.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < tabela.getColumnCount(); i++) tabela.getColumnModel().getColumn(i).setCellRenderer(r);
    }

    private final class Modelo extends AbstractTableModel {
        int[] colunas() {
            int n = 0;
            for (Sucessao s : suc) if (s != null) n++;
            int[] r = new int[n];
            n = 0;
            for (int i = 0; i < 3; i++) if (suc[i] != null) r[n++] = i;
            return r;
        }
        public int getRowCount() { return ate - de + 1; }
        public int getColumnCount() { return colunas().length + 1; }
        @Override public String getColumnName(int c) { return c == 0 ? "n" : NOMES[colunas()[c - 1]] + "(n)"; }
        public Object getValueAt(int r, int c) {
            int n = de + r;
            if (c == 0) return n;
            Sucessao s = suc[colunas()[c - 1]];
            return n < s.inicio() ? "" : fmt(s.termo(n));
        }
    }

    // pontos (n, u(n)) de cada sucessão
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
            double ymin = Double.POSITIVE_INFINITY, ymax = Double.NEGATIVE_INFINITY;
            for (Sucessao s : suc) {
                if (s == null) continue;
                for (int n = Math.max(de, s.inicio()); n <= ate; n++) {
                    double y = s.termo(n);
                    if (Double.isFinite(y)) { ymin = Math.min(ymin, y); ymax = Math.max(ymax, y); }
                }
            }
            if (!Double.isFinite(ymin)) { g2.dispose(); return; }
            if (ymin > 0) ymin = 0;
            if (ymax < 0) ymax = 0;
            if (ymax - ymin < 1e-12) { ymax += 1; ymin -= 1; }
            double folga = (ymax - ymin) * 0.08;
            ymin -= folga; ymax += folga;
            int ml = 60, mr = 20, mt = 16, mb = 34;
            double x0 = de - 0.5, x1 = ate + 0.5;
            final double fy0 = ymin, fy1 = ymax;
            java.util.function.DoubleUnaryOperator px = x -> ml + (x - x0) / (x1 - x0) * (w - ml - mr);
            java.util.function.DoubleUnaryOperator py = y -> mt + (fy1 - y) / (fy1 - fy0) * (h - mt - mb);
            Color eixo = UnifildGraph.misturar(e.texto, e.cartao, 0.5f), grelha = UnifildGraph.misturar(e.cartao, e.texto, 0.1f);
            g2.setFont(new Font(e.fonte, Font.PLAIN, Math.max(11, e.tamanho - 4)));
            FontMetrics fm = g2.getFontMetrics();
            double py0 = AppProbabilidades.passoBonito((ymax - ymin) / 6);
            for (double v = Math.ceil(ymin / py0) * py0; v <= ymax; v += py0) {
                int y = (int) py.applyAsDouble(v);
                g2.setColor(grelha);
                g2.drawLine(ml, y, w - mr, y);
                g2.setColor(eixo);
                String s = fmt(Math.abs(v) < py0 / 1e6 ? 0 : v);
                g2.drawString(s, ml - 6 - fm.stringWidth(s), y + fm.getAscent() / 2 - 2);
            }
            double px0 = Math.max(1, AppProbabilidades.passoBonito((ate - de) / 10.0));
            for (double v = Math.ceil(de / px0) * px0; v <= ate; v += px0) {
                int x = (int) px.applyAsDouble(v);
                g2.setColor(eixo);
                g2.drawLine(x, h - mb, x, h - mb + 4);
                String s = fmt(v);
                g2.drawString(s, x - fm.stringWidth(s) / 2, h - mb + 6 + fm.getAscent());
            }
            g2.setColor(eixo);
            int y0 = (int) py.applyAsDouble(0);
            g2.drawLine(ml, y0, w - mr, y0);
            double r = Math.max(3, Math.min(6, (w - ml - mr) / (x1 - x0) / 4));
            for (int i = 0; i < 3; i++) {
                Sucessao s = suc[i];
                if (s == null) continue;
                g2.setColor(UnifildGraph.corFuncao(i));
                for (int n = Math.max(de, s.inicio()); n <= ate; n++) {
                    double y = s.termo(n);
                    if (!Double.isFinite(y)) continue;
                    g2.fill(new Ellipse2D.Double(px.applyAsDouble(n) - r, py.applyAsDouble(y) - r, 2 * r, 2 * r));
                }
            }
            g2.dispose();
        }
    }

    @Override
    void icone(Graphics2D g2, int x, int y, int l, Color a, Color b) {
        // escada de barras a crescer (u(n))
        for (int i = 0; i < 5; i++) {
            float hb = l * (0.2f + 0.16f * i);
            g2.setColor(i == 4 ? a : UnifildGraph.misturar(a, b, 0.55f));
            g2.fill(new java.awt.geom.RoundRectangle2D.Float(x + l * 0.08f + i * l * 0.17f, y + l * 0.9f - hb, l * 0.13f, hb, 3, 3));
        }
        g2.setColor(b);
        g2.drawLine(x + l / 20, (int) (y + l * 0.92), x + l * 19 / 20, (int) (y + l * 0.92));
    }
}
