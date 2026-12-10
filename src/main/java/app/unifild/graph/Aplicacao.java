package app.unifild.graph;

import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Base das aplicações novas (Probabilidades, Inferência, Sucessões, Matrizes, Finanças, Unidades e Definições).
 * Cada uma constrói o seu conteúdo uma vez e recebe os textos e o estilo da calculadora.
 */
abstract class Aplicacao {
    protected final UnifildGraph g;
    protected Map<String, String> t = Map.of();
    protected String idioma = "EN";
    private final List<Runnable> aoMudarTextos = new ArrayList<>();

    Aplicacao(UnifildGraph g) { this.g = g; }

    abstract String id();

    /** Conteúdo da página (sem o cabeçalho, que é da calculadora). */
    abstract JComponent conteudo();

    /** Ícone no ecrã das aplicações (x, y = canto; l = lado; a = cor de destaque; b = cor do texto). */
    abstract void icone(Graphics2D g2, int x, int y, int l, Color a, Color b);

    /** Onde fica o foco ao abrir. */
    abstract void focar();

    /** Volta a calcular e a desenhar (depois de mudar os textos ou o estilo). */
    void atualizar() { }

    final void setTextos(Map<String, String> t, String idioma) {
        this.t = t;
        this.idioma = idioma;
        for (Runnable r : aoMudarTextos) r.run();
        atualizar();
    }

    final void estiloMudou() { atualizar(); }

    UnifildGraph.Estilo est() { return g.est; }

    String tx(String chave) { return t.getOrDefault(chave, chave); }

    /** Regista um texto que muda com o idioma. */
    void aoMudar(Runnable r) { aoMudarTextos.add(r); }

    // ===================== COMPONENTES =====================

    UnifildGraph.Campo campo(int colunas, Runnable aoEscrever) {
        UnifildGraph.Campo c = new UnifildGraph.Campo();
        c.setColumns(colunas);
        if (aoEscrever != null) {
            c.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { aoEscrever.run(); }
                public void removeUpdate(DocumentEvent e) { aoEscrever.run(); }
                public void changedUpdate(DocumentEvent e) { }
            });
        }
        return c;
    }

    UnifildGraph.Botao botao(boolean secundario, String chave, ActionListener a) {
        UnifildGraph.Botao b = new UnifildGraph.Botao(secundario);
        if (chave != null) aoMudar(() -> b.setText(tx(chave)));
        if (a != null) b.addActionListener(a);
        b.setFocusable(false);
        return b;
    }

    JLabel rotulo(String chave) {
        JLabel l = new JLabel();
        if (chave != null) aoMudar(() -> l.setText(tx(chave)));
        return l;
    }

    /** Valor de resultado (cor dos resultados, a negrito). */
    JLabel resultado() {
        JLabel l = new JLabel(" ");
        l.putClientProperty("resultado", Boolean.TRUE);
        return l;
    }

    JLabel dica(String chave) {
        JLabel l = rotulo(chave);
        l.putClientProperty("dica", Boolean.TRUE);
        return l;
    }

    static JPanel linha(int folga, Component... cs) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, folga, 0));
        p.setOpaque(false);
        for (Component c : cs) p.add(c);
        return p;
    }

    static JPanel coluna(int folga, Component... cs) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        for (int i = 0; i < cs.length; i++) {
            if (i > 0) p.add(Box.createVerticalStrut(folga));
            if (cs[i] instanceof Box.Filler) { p.add(cs[i]); continue; }
            // cada linha encostada à esquerda (sem isto, as grelhas ficavam ao centro)
            JPanel l = new JPanel(new BorderLayout()) {
                @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
            };
            l.setOpaque(false);
            l.add(cs[i], BorderLayout.WEST);
            l.setAlignmentX(0);
            p.add(l);
        }
        return p;
    }

    /** Cartão de cantos redondos com as cores do tema. */
    JPanel cartao(LayoutManager layout) {
        JPanel p = new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics gr) {
                Graphics2D g2 = (Graphics2D) gr.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(est().cartao);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 16, 16));
                g2.setColor(est().borda);
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 2, getHeight() - 2, 16, 16));
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        return p;
    }

    /** Botão que abre uma lista de opções (como os menus da NumWorks). */
    final class Escolha extends UnifildGraph.Botao {
        private String[] chaves;
        private boolean traduzir;
        private int escolhida;
        private final IntConsumer aoEscolher;

        Escolha(String[] opcoes, boolean traduzir, IntConsumer aoEscolher) {
            super(true);
            this.chaves = opcoes;
            this.traduzir = traduzir;
            this.aoEscolher = aoEscolher;
            setFocusable(true);
            aoMudar(this::mostrarTexto);
            addActionListener(e -> abrir());
            addKeyListener(new KeyAdapter() {
                @Override public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) abrir();
                }
            });
        }

        int indice() { return escolhida; }

        String chave() { return chaves[escolhida]; }

        void setOpcoes(String[] opcoes, boolean traduzir) {
            this.chaves = opcoes;
            this.traduzir = traduzir;
            escolhida = Math.min(escolhida, opcoes.length - 1);
            mostrarTexto();
        }

        void escolher(int i) {
            escolhida = i;
            mostrarTexto();
        }

        private String nome(int i) { return traduzir ? tx(chaves[i]) : chaves[i]; }

        private void mostrarTexto() { setText(nome(escolhida) + "  ▾"); }

        private void abrir() {
            JPopupMenu m = g.novoMenu();
            Font f = new Font(est().fonte, Font.PLAIN, est().tamanho);
            for (int i = 0; i < chaves.length; i++) {
                final int k = i;
                JMenuItem it = g.itemTema(new JMenuItem(nome(i)));
                it.setFont(i == escolhida ? f.deriveFont(Font.BOLD) : f);
                if (i == escolhida) it.setForeground(est().destaque);
                it.addActionListener(e -> {
                    escolhida = k;
                    mostrarTexto();
                    aoEscolher.accept(k);
                });
                m.add(it);
            }
            m.show(this, 0, getHeight() + 2);
        }
    }

    // ===================== NÚMEROS =====================

    /** Lê o número de um campo (aceita contas: 1/3, 2^10, pi…). NaN se estiver vazio ou errado. */
    double numero(JTextField c) {
        String s = c.getText().trim().replace(',', '.');
        if (s.isEmpty()) return Double.NaN;
        try { return g.getMotor().calcular(s).valor; } catch (Exception e) { return Double.NaN; }
    }

    static String fmt(double v) {
        if (Double.isNaN(v)) return "—";
        if (Double.isInfinite(v)) return v > 0 ? "∞" : "−∞";
        return Calculadora.formatar(v).replace('-', '−');
    }

    /** Pinta a moldura do campo a vermelho quando o valor está errado. */
    void marcarErro(UnifildGraph.Campo c, boolean erro) {
        c.borda = erro ? new Color(220, 38, 38) : est().campoBorda;
        c.repaint();
    }
}
