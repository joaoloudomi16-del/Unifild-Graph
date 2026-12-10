package app.unifild.graph;

import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

/** Aplicação Matrizes e vetores: edita A, B, C e D e calcula expressões com elas. */
final class AppMatrizes extends Aplicacao {
    private static final String[] NOMES = {"A", "B", "C", "D"};
    private final double[][][] dados = new double[4][][];
    private Escolha escMatriz;
    private UnifildGraph.Campo campoLinhas, campoColunas, entrada;
    private JTable grelha;
    private Modelo modelo;
    private JPanel listaResultados;
    private JScrollPane scrollResultados;
    private final ArrayList<Object[]> resultados = new ArrayList<>();   // {expressão, Matriz ou String de erro}

    AppMatrizes(UnifildGraph g) { super(g); }

    @Override String id() { return "mat"; }

    @Override
    JComponent conteudo() {
        dados[0] = new double[][]{{1, 2}, {3, 4}};
        dados[1] = new double[][]{{0, 1}, {1, 0}};
        dados[2] = new double[][]{{1}, {2}, {3}};
        dados[3] = new double[][]{{4}, {5}, {6}};
        escMatriz = new Escolha(NOMES, false, i -> carregarTamanho());
        campoLinhas = campo(3, this::mudouTamanho);
        campoColunas = campo(3, this::mudouTamanho);
        modelo = new Modelo();
        grelha = new JTable(modelo);
        grelha.setCellSelectionEnabled(true);
        grelha.setTableHeader(null);
        grelha.setSurrendersFocusOnKeystroke(true);
        grelha.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        JScrollPane sg = new JScrollPane(grelha);
        sg.setPreferredSize(new Dimension(320, 240));

        JPanel esq = cartao(new BorderLayout(0, 10));
        esq.add(coluna(8, linha(8, rotulo("matMatrix"), escMatriz),
                linha(8, rotulo("matSize"), campoLinhas, new JLabel("×"), campoColunas)), BorderLayout.NORTH);
        esq.add(sg, BorderLayout.CENTER);
        esq.add(dica("matEditHint"), BorderLayout.SOUTH);
        esq.setPreferredSize(new Dimension(360, 10));

        listaResultados = new JPanel();
        listaResultados.setLayout(new BoxLayout(listaResultados, BoxLayout.Y_AXIS));
        listaResultados.setOpaque(false);
        JPanel envolve = new JPanel(new BorderLayout());
        envolve.setOpaque(false);
        envolve.add(listaResultados, BorderLayout.NORTH);
        scrollResultados = new JScrollPane(envolve);
        scrollResultados.getVerticalScrollBar().setUnitIncrement(20);
        entrada = campo(30, null);
        entrada.addActionListener(e -> calcular());
        UnifildGraph.Botao limpar = botao(true, "calcClear", e -> { resultados.clear(); desenharResultados(); });
        JPanel baixo = new JPanel(new BorderLayout(8, 0));
        baixo.setOpaque(false);
        baixo.add(entrada, BorderLayout.CENTER);
        baixo.add(limpar, BorderLayout.EAST);
        JPanel dir = new JPanel(new BorderLayout(0, 10));
        dir.setOpaque(false);
        dir.add(scrollResultados, BorderLayout.CENTER);
        dir.add(baixo, BorderLayout.SOUTH);

        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setOpaque(false);
        p.add(esq, BorderLayout.WEST);
        p.add(dir, BorderLayout.CENTER);
        carregarTamanho();
        return p;
    }

    private boolean aCarregar;

    private void carregarTamanho() {
        aCarregar = true;
        double[][] m = dados[escMatriz.indice()];
        campoLinhas.setText(String.valueOf(m.length));
        campoColunas.setText(String.valueOf(m[0].length));
        aCarregar = false;
        modelo.fireTableStructureChanged();
        estiloGrelha();
    }

    private void mudouTamanho() {
        if (aCarregar) return;
        double l = numero(campoLinhas), c = numero(campoColunas);
        boolean ok = l == Math.rint(l) && c == Math.rint(c) && l >= 1 && c >= 1 && l <= 10 && c <= 10;
        marcarErro(campoLinhas, !ok);
        marcarErro(campoColunas, !ok);
        if (!ok) return;
        int k = escMatriz.indice();
        double[][] velho = dados[k], novo = new double[(int) l][(int) c];
        for (int i = 0; i < Math.min(velho.length, novo.length); i++)
            System.arraycopy(velho[i], 0, novo[i], 0, Math.min(velho[0].length, novo[0].length));
        dados[k] = novo;
        modelo.fireTableStructureChanged();
        estiloGrelha();
    }

    private Map<String, Matriz> memoria() {
        Map<String, Matriz> m = new HashMap<>();
        for (int i = 0; i < 4; i++) m.put(NOMES[i], Matriz.de(dados[i]));
        return m;
    }

    private void calcular() {
        if (grelha.isEditing()) grelha.getCellEditor().stopCellEditing();
        String s = entrada.getText().trim();
        if (s.isEmpty()) return;
        Object r;
        try {
            r = Matriz.calcular(s, memoria());
        } catch (Calculadora.ErroSintaxe e) {
            r = tx("calcSyntax") + (e.getMessage() == null || e.getMessage().isEmpty() ? "" : ": " + e.getMessage());
        } catch (Calculadora.ErroMatematico e) {
            r = tx("calcMath") + (e.getMessage() == null ? "" : ": " + e.getMessage());
        }
        resultados.add(new Object[]{s, r});
        entrada.setText("");
        desenharResultados();
    }

    private void desenharResultados() {
        listaResultados.removeAll();
        UnifildGraph.Estilo e = est();
        for (Object[] r : resultados) {
            JPanel c = new JPanel(new BorderLayout(10, 4));
            c.setOpaque(false);
            c.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, e.borda),
                    BorderFactory.createEmptyBorder(8, 12, 8, 12)));
            JLabel exp = new JLabel((String) r[0]);
            exp.setForeground(e.texto);
            exp.setFont(new Font(e.fonte, Font.PLAIN, e.tamanho));
            c.add(exp, BorderLayout.NORTH);
            JComponent res;
            if (r[1] instanceof Matriz m) {
                res = m.ehEscalar() ? texto(fmt(m.get(0, 0)), e.resultado) : new VistaMatriz(m);
            } else res = texto((String) r[1], new Color(239, 68, 68));
            JPanel dir = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            dir.setOpaque(false);
            dir.add(res);
            c.add(dir, BorderLayout.CENTER);
            listaResultados.add(c);
        }
        listaResultados.revalidate();
        listaResultados.repaint();
        SwingUtilities.invokeLater(() -> {
            JScrollBar b = scrollResultados.getVerticalScrollBar();
            b.setValue(b.getMaximum());
        });
    }

    private JLabel texto(String s, Color cor) {
        JLabel l = new JLabel(s);
        l.setForeground(cor);
        l.setFont(new Font(est().fonte, Font.BOLD, est().tamanho + 2));
        return l;
    }

    // matriz desenhada com parênteses retos, como no caderno
    private final class VistaMatriz extends JComponent {
        final Matriz m;
        final String[][] s;
        int[] larg;
        VistaMatriz(Matriz m) {
            this.m = m;
            s = new String[m.linhas][m.colunas];
            for (int i = 0; i < m.linhas; i++) for (int j = 0; j < m.colunas; j++) s[i][j] = fmt(m.get(i, j));
        }
        private Font fonte() { return new Font(est().fonte, Font.BOLD, est().tamanho + 1); }
        @Override public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(fonte());
            larg = new int[m.colunas];
            int w = 0;
            for (int j = 0; j < m.colunas; j++) {
                for (int i = 0; i < m.linhas; i++) larg[j] = Math.max(larg[j], fm.stringWidth(s[i][j]));
                w += larg[j] + 18;
            }
            return new Dimension(w + 16, m.linhas * (fm.getHeight() + 4) + 8);
        }
        @Override protected void paintComponent(Graphics gr) {
            Graphics2D g2 = (Graphics2D) gr.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            getPreferredSize();
            g2.setFont(fonte());
            FontMetrics fm = g2.getFontMetrics();
            int h = getHeight(), w = getWidth(), lh = fm.getHeight() + 4;
            g2.setColor(est().texto);
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawLine(4, 2, 4, h - 3); g2.drawLine(4, 2, 9, 2); g2.drawLine(4, h - 3, 9, h - 3);
            g2.drawLine(w - 5, 2, w - 5, h - 3); g2.drawLine(w - 5, 2, w - 10, 2); g2.drawLine(w - 5, h - 3, w - 10, h - 3);
            g2.setColor(est().resultado);
            int x = 17;
            for (int j = 0; j < m.colunas; j++) {
                for (int i = 0; i < m.linhas; i++) {
                    String v = s[i][j];
                    g2.drawString(v, x + larg[j] - fm.stringWidth(v), 4 + i * lh + fm.getAscent() + 2);
                }
                x += larg[j] + 18;
            }
            g2.dispose();
        }
    }

    private void estiloGrelha() {
        UnifildGraph.Estilo e = est();
        grelha.setBackground(e.campo);
        grelha.setForeground(e.texto);
        grelha.setGridColor(e.borda);
        grelha.setSelectionBackground(e.destaque);
        grelha.setSelectionForeground(e.destaqueTexto);
        grelha.setFont(new Font(e.fonte, Font.PLAIN, e.tamanho));
        grelha.setRowHeight(e.tamanho + 16);
        DefaultTableCellRenderer r = new DefaultTableCellRenderer();
        r.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < grelha.getColumnCount(); i++) grelha.getColumnModel().getColumn(i).setCellRenderer(r);
        JTextField ed = new JTextField();
        ed.setHorizontalAlignment(SwingConstants.CENTER);
        ed.setFont(grelha.getFont());
        ed.setBackground(e.cartao);
        ed.setForeground(e.texto);
        ed.setCaretColor(e.texto);
        grelha.setDefaultEditor(Object.class, new DefaultCellEditor(ed));
    }

    private final class Modelo extends AbstractTableModel {
        double[][] m() { return dados[escMatriz.indice()]; }
        public int getRowCount() { return m().length; }
        public int getColumnCount() { return m()[0].length; }
        public Object getValueAt(int r, int c) { return fmt(m()[r][c]); }
        @Override public boolean isCellEditable(int r, int c) { return true; }
        @Override public void setValueAt(Object v, int r, int c) {
            String s = String.valueOf(v).trim().replace(',', '.').replace('−', '-');
            try {
                m()[r][c] = s.isEmpty() ? 0 : g.getMotor().calcular(s).valor;
            } catch (Exception ignorado) { }
            fireTableCellUpdated(r, c);
        }
    }

    @Override void focar() { entrada.requestFocusInWindow(); }

    @Override void atualizar() {
        if (grelha == null) return;
        estiloGrelha();
        desenharResultados();
    }

    @Override
    void icone(Graphics2D g2, int x, int y, int l, Color a, Color b) {
        g2.setColor(b);
        int t = l / 10;
        g2.drawLine(x + l / 10, y + l / 8, x + l / 10, y + l * 7 / 8);
        g2.drawLine(x + l / 10, y + l / 8, x + l / 10 + t, y + l / 8);
        g2.drawLine(x + l / 10, y + l * 7 / 8, x + l / 10 + t, y + l * 7 / 8);
        g2.drawLine(x + l * 9 / 10, y + l / 8, x + l * 9 / 10, y + l * 7 / 8);
        g2.drawLine(x + l * 9 / 10, y + l / 8, x + l * 9 / 10 - t, y + l / 8);
        g2.drawLine(x + l * 9 / 10, y + l * 7 / 8, x + l * 9 / 10 - t, y + l * 7 / 8);
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            g2.setColor(i == j ? a : UnifildGraph.misturar(b, a, 0.3f));
            int cx = x + l / 4 + j * l / 4, cy = y + l / 4 + i * l / 4;
            g2.fillOval(cx - l / 16, cy - l / 16, l / 8, l / 8);
        }
    }
}
