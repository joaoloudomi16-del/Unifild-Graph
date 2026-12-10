package app.unifild.graph;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.JTextComponent;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/**
 * Aplicação Java (no lugar do Python da NumWorks): scripts em Java e uma consola, com o JShell.
 * Precisa do JDK; com um Java sem o JShell mostra um aviso e o resto da calculadora funciona na mesma.
 */
final class AppJava extends Aplicacao {
    private static final class Script {
        String nome, texto;
        Script(String nome, String texto) { this.nome = nome; this.texto = texto; }
        @Override public String toString() { return nome; }
    }

    private static final String EXEMPLO_PRIMOS = """
            // Números primos até 50
            for (int n = 2; n <= 50; n++) {
                boolean primo = true;
                for (int d = 2; d * d <= n; d++) if (n % d == 0) primo = false;
                if (primo) System.out.print(n + " ");
            }
            System.out.println();
            """;
    private static final String EXEMPLO_CALC = """
            // A calculadora dentro do Java
            var c = new Calculadora();
            c.calcular("int(x^2,x,0,3)").valor
            Complexo.calcular("(1+i)^2", false)
            Probabilidade.normal(0, 1).cdf(1.96)
            Matriz.calcular("inv([[1,2],[3,4]])", Map.of())
            """;

    private final DefaultListModel<Script> scripts = new DefaultListModel<>();
    private JList<Script> lista;
    private UnifildGraph.Campo campoNome, entradaConsola;
    private JTextArea editor;
    private JTextPane consola;
    private UnifildGraph.Botao btCorrer, btParar;
    private JLabel lblEstado;
    private MotorJava motor;
    private boolean aCorrer, aCarregar;
    private final ExecutorService fila = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "unifild-graph-java");
        t.setDaemon(true);
        return t;
    });
    private Path pasta;

    AppJava(UnifildGraph g) { super(g); }

    /** true se este Java tiver o JShell (JDK). Não toca na classe MotorJava, que precisa dele. */
    static boolean jshellDisponivel() {
        return ModuleLayer.boot().findModule("jdk.jshell").isPresent();
    }

    @Override String id() { return "java"; }

    /** Pasta onde os scripts ficam guardados (null = só em memória). */
    void setPasta(Path p) {
        pasta = p;
        if (p == null || lista == null) return;
        try {
            Files.createDirectories(p);
            ArrayList<Path> fs = new ArrayList<>();
            try (var s = Files.list(p)) { s.filter(f -> f.toString().endsWith(".java")).sorted().forEach(fs::add); }
            if (fs.isEmpty()) { for (int i = 0; i < scripts.size(); i++) gravar(scripts.get(i)); return; }
            scripts.clear();
            for (Path f : fs) scripts.addElement(new Script(f.getFileName().toString(), Files.readString(f, StandardCharsets.UTF_8)));
            lista.setSelectedIndex(0);
        } catch (IOException ignorado) { }
    }

    private void gravar(Script s) {
        if (pasta == null) return;
        try { Files.writeString(pasta.resolve(s.nome), s.texto, StandardCharsets.UTF_8); } catch (IOException ignorado) { }
    }

    private void apagarFicheiro(String nome) {
        if (pasta == null) return;
        try { Files.deleteIfExists(pasta.resolve(nome)); } catch (IOException ignorado) { }
    }

    @Override
    JComponent conteudo() {
        if (!jshellDisponivel()) {
            JPanel c = cartao(new BorderLayout());
            JLabel l = rotulo("javaNoJdk");
            c.add(l, BorderLayout.NORTH);
            JPanel p = new JPanel(new BorderLayout());
            p.setOpaque(false);
            p.add(c, BorderLayout.NORTH);
            aoMudar(() -> l.setText("<html><div style='width:600px'>" + tx("javaNoJdk") + "</div></html>"));
            return p;
        }
        scripts.addElement(new Script("primos.java", EXEMPLO_PRIMOS));
        scripts.addElement(new Script("calculadora.java", EXEMPLO_CALC));
        lista = new JList<>(scripts);
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) carregar(); });
        JScrollPane sl = new JScrollPane(lista);
        UnifildGraph.Botao novo = botao(true, "javaNew", e -> novo());
        UnifildGraph.Botao apagar = botao(true, "histDelete", e -> apagar());
        JPanel esq = new JPanel(new BorderLayout(0, 8));
        esq.setOpaque(false);
        esq.add(rotulo("javaScripts"), BorderLayout.NORTH);
        esq.add(sl, BorderLayout.CENTER);
        esq.add(linha(6, novo, apagar), BorderLayout.SOUTH);
        esq.setPreferredSize(new Dimension(210, 10));

        campoNome = campo(18, this::renomear);
        editor = new JTextArea();
        editor.setTabSize(4);
        editor.setLineWrap(false);
        editor.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { editado(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { editado(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { }
        });
        // Tab escreve 4 espaços; Ctrl+Enter corre
        editor.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0), "espacos");
        editor.getActionMap().put("espacos", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { editor.replaceSelection("    "); }
        });
        editor.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.CTRL_DOWN_MASK), "correr");
        editor.getActionMap().put("correr", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { correr(); }
        });
        JScrollPane se = new JScrollPane(editor);

        btCorrer = botao(false, "javaRun", e -> correr());
        btParar = botao(true, "javaStop", e -> parar());
        btParar.setEnabled(false);
        UnifildGraph.Botao limpar = botao(true, "calcClear", e -> consola.setText(""));
        lblEstado = new JLabel(" ");
        lblEstado.putClientProperty("dica", Boolean.TRUE);
        JPanel cabEditor = new JPanel(new BorderLayout(8, 0));
        cabEditor.setOpaque(false);
        cabEditor.add(campoNome, BorderLayout.WEST);
        cabEditor.add(lblEstado, BorderLayout.CENTER);
        cabEditor.add(linha(6, btCorrer, btParar, limpar), BorderLayout.EAST);

        consola = new JTextPane();
        consola.setEditable(false);
        JScrollPane sc = new JScrollPane(consola);
        entradaConsola = campo(30, null);
        entradaConsola.addActionListener(e -> correrLinha());
        JPanel baixo = new JPanel(new BorderLayout(0, 6));
        baixo.setOpaque(false);
        baixo.add(sc, BorderLayout.CENTER);
        JPanel linhaConsola = new JPanel(new BorderLayout(8, 0));
        linhaConsola.setOpaque(false);
        linhaConsola.add(new JLabel("jshell>"), BorderLayout.WEST);
        linhaConsola.add(entradaConsola, BorderLayout.CENTER);
        baixo.add(linhaConsola, BorderLayout.SOUTH);

        JSplitPane div = new JSplitPane(JSplitPane.VERTICAL_SPLIT, se, baixo);
        // divisória sem o relevo do Swing: só uma pega fina com as cores do tema
        div.setUI(new javax.swing.plaf.basic.BasicSplitPaneUI() {
            @Override public javax.swing.plaf.basic.BasicSplitPaneDivider createDefaultDivider() {
                return new javax.swing.plaf.basic.BasicSplitPaneDivider(this) {
                    @Override public void paint(Graphics gr) {
                        gr.setColor(est().borda);
                        int w = getWidth(), h = getHeight();
                        ((Graphics2D) gr).setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        gr.fillRoundRect(w / 2 - 24, h / 2 - 2, 48, 4, 4, 4);
                    }
                };
            }
        });
        div.setResizeWeight(0.55);
        div.setBorder(null);
        div.setOpaque(false);
        div.setDividerSize(8);
        div.setContinuousLayout(true);

        JPanel dir = new JPanel(new BorderLayout(0, 8));
        dir.setOpaque(false);
        dir.add(cabEditor, BorderLayout.NORTH);
        dir.add(div, BorderLayout.CENTER);

        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setOpaque(false);
        p.add(esq, BorderLayout.WEST);
        p.add(dir, BorderLayout.CENTER);
        lista.setSelectedIndex(0);
        return p;
    }

    private void carregar() {
        Script s = lista.getSelectedValue();
        if (s == null) return;
        aCarregar = true;
        campoNome.setText(s.nome);
        editor.setText(s.texto);
        editor.setCaretPosition(0);
        aCarregar = false;
    }

    private void editado() {
        Script s = lista == null ? null : lista.getSelectedValue();
        if (aCarregar || s == null) return;
        s.texto = editor.getText();
        gravar(s);
    }

    private void renomear() {
        Script s = lista.getSelectedValue();
        if (aCarregar || s == null) return;
        String n = campoNome.getText().trim().replaceAll("[\\\\/:*?\"<>|]", "");
        boolean ok = !n.isEmpty();
        marcarErro(campoNome, !ok);
        if (!ok) return;
        if (!n.endsWith(".java")) n += ".java";
        if (n.equals(s.nome)) return;
        apagarFicheiro(s.nome);
        s.nome = n;
        gravar(s);
        lista.repaint();
    }

    private void novo() {
        int k = 1;
        while (existe("script" + k + ".java")) k++;
        Script s = new Script("script" + k + ".java", "");
        scripts.addElement(s);
        gravar(s);
        lista.setSelectedValue(s, true);
        editor.requestFocusInWindow();
    }

    private boolean existe(String nome) {
        for (int i = 0; i < scripts.size(); i++) if (scripts.get(i).nome.equals(nome)) return true;
        return false;
    }

    private void apagar() {
        int i = lista.getSelectedIndex();
        if (i < 0) return;
        apagarFicheiro(scripts.get(i).nome);
        scripts.remove(i);
        if (scripts.isEmpty()) scripts.addElement(new Script("script1.java", ""));
        lista.setSelectedIndex(Math.min(i, scripts.size() - 1));
    }

    // ===================== CORRER =====================

    private final MotorJava.Saida saida = new MotorJava.Saida() {
        public void texto(String s) { escrever(s, null, false); }
        public void resultado(String s) { escrever(s, est().resultado, true); }
        public void erro(String s) { escrever(s, new Color(239, 68, 68), false); }
    };

    private void escrever(String s, Color cor, boolean negrito) {
        SwingUtilities.invokeLater(() -> {
            StyledDocument d = consola.getStyledDocument();
            SimpleAttributeSet a = new SimpleAttributeSet();
            StyleConstants.setForeground(a, cor == null ? est().texto : cor);
            StyleConstants.setBold(a, negrito);
            try { d.insertString(d.getLength(), s + "\n", a); } catch (BadLocationException ignorado) { }
            consola.setCaretPosition(d.getLength());
        });
    }

    private void estado(boolean correr, String chave) {
        SwingUtilities.invokeLater(() -> {
            aCorrer = correr;
            btCorrer.setEnabled(!correr);
            btParar.setEnabled(correr);
            lblEstado.setText(chave == null ? " " : tx(chave));
            g.aplicarEstiloEm(btCorrer);
            g.aplicarEstiloEm(btParar);
        });
    }

    /** Corre o script todo num JShell novo (as definições ficam para a consola). */
    private void correr() {
        if (aCorrer) return;
        String codigo = editor.getText();
        Script s = lista.getSelectedValue();
        escrever("▶ " + (s == null ? "" : s.nome), UnifildGraph.misturar(est().texto, est().cartao, 0.45f), false);
        estado(true, "javaStarting");
        fila.execute(() -> {
            try {
                if (motor != null) motor.close();
                motor = new MotorJava(saida);
                estado(true, "javaRunning");
                motor.correr(codigo);
            } catch (Throwable t) {
                saida.erro(t.toString());
            } finally {
                estado(false, null);
            }
        });
    }

    /** Corre uma linha na consola, no mesmo JShell do último script. */
    private void correrLinha() {
        String l = entradaConsola.getText();
        if (l.isBlank() || aCorrer) return;
        entradaConsola.setText("");
        escrever("jshell> " + l, UnifildGraph.misturar(est().texto, est().cartao, 0.45f), false);
        estado(true, motor == null ? "javaStarting" : "javaRunning");
        fila.execute(() -> {
            try {
                if (motor == null) motor = new MotorJava(saida);
                estado(true, "javaRunning");
                motor.correr(l);
            } catch (Throwable t) {
                saida.erro(t.toString());
            } finally {
                estado(false, null);
            }
        });
    }

    private void parar() {
        MotorJava m = motor;
        if (m != null) {
            try { m.parar(); } catch (RuntimeException ignorado) { }
        }
    }

    @Override void focar() { if (editor != null) editor.requestFocusInWindow(); }

    @Override
    void atualizar() {
        if (editor == null) return;
        UnifildGraph.Estilo e = est();
        Font mono = new Font(Plataforma.fonte("Consolas"), Font.PLAIN, e.tamanho);
        for (JTextComponent c : new JTextComponent[]{editor, consola}) {
            c.setBackground(e.campo);
            c.setForeground(e.texto);
            c.setCaretColor(e.texto);
            c.setSelectionColor(e.destaque);
            c.setSelectedTextColor(e.destaqueTexto);
            c.setFont(mono);
            c.setMargin(new Insets(8, 10, 8, 10));
        }
        lista.setBackground(e.cartao);
        lista.setForeground(e.texto);
        lista.setSelectionBackground(e.destaque);
        lista.setSelectionForeground(e.destaqueTexto);
        lista.setFont(new Font(e.fonte, Font.PLAIN, e.tamanho));
        lista.setFixedCellHeight(e.tamanho + 14);
        entradaConsola.setFont(mono);
        if (!aCorrer) lblEstado.setText(" ");
    }

    @Override
    void icone(Graphics2D g2, int x, int y, int l, Color a, Color b) {
        // { } com o cursor de consola >_
        g2.setFont(new Font(Font.MONOSPACED, Font.BOLD, l * 2 / 5));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(b);
        g2.drawString("{ }", x + (l - fm.stringWidth("{ }")) / 2, y + l * 2 / 5);
        g2.setColor(a);
        g2.drawString(">_", x + (l - fm.stringWidth(">_")) / 2, y + l * 9 / 10);
    }
}
