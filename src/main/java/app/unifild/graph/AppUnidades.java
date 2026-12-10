package app.unifild.graph;

import java.awt.*;
import java.util.ArrayList;
import java.util.Map;
import javax.swing.*;

/** Aplicação Unidades: converte entre unidades da mesma grandeza e mostra o valor em todas. */
final class AppUnidades extends Aplicacao {
    private static final String[] GRANDEZAS = Unidades.GRANDEZAS.keySet().toArray(new String[0]);
    private Escolha escGrandeza, escDe, escPara;
    private UnifildGraph.Campo campoValor;
    private JLabel lblResultado;
    private JPanel listaTodas;

    AppUnidades(UnifildGraph g) { super(g); }

    @Override String id() { return "uni"; }

    private static String[] chavesGrandezas() {
        String[] r = new String[GRANDEZAS.length];
        for (int i = 0; i < r.length; i++) r[i] = "unit_" + GRANDEZAS[i];
        return r;
    }

    private String[] unidades() {
        return Unidades.GRANDEZAS.get(GRANDEZAS[escGrandeza.indice()]).keySet().toArray(new String[0]);
    }

    @Override
    JComponent conteudo() {
        escGrandeza = new Escolha(chavesGrandezas(), true, i -> mudouGrandeza());
        escGrandeza.escolher(java.util.Arrays.asList(GRANDEZAS).indexOf("energia"));
        escDe = new Escolha(new String[]{"-"}, false, i -> atualizar());
        escPara = new Escolha(new String[]{"-"}, false, i -> atualizar());
        campoValor = campo(12, this::atualizar);
        campoValor.setText("1");
        UnifildGraph.Botao trocar = botao(true, null, e -> {
            int a = escDe.indice();
            escDe.escolher(escPara.indice());
            escPara.escolher(a);
            atualizar();
        });
        trocar.setText("⇄");
        lblResultado = resultado();
        JPanel cart = cartao(new BorderLayout());
        cart.add(coluna(12, linha(10, rotulo("unitQuantity"), escGrandeza),
                linha(10, campoValor, escDe, trocar, escPara), lblResultado), BorderLayout.NORTH);
        listaTodas = new JPanel(new GridLayout(0, 2, 24, 4));
        listaTodas.setOpaque(false);
        JPanel todas = cartao(new BorderLayout(0, 8));
        todas.add(rotulo("unitAll"), BorderLayout.NORTH);
        todas.add(listaTodas, BorderLayout.CENTER);
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        p.add(cart, BorderLayout.NORTH);
        JPanel env = new JPanel(new BorderLayout());
        env.setOpaque(false);
        env.add(todas, BorderLayout.NORTH);
        JScrollPane sc = new JScrollPane(env);
        sc.putClientProperty("semBorda", Boolean.TRUE);
        sc.setOpaque(false);
        sc.getViewport().setOpaque(false);
        sc.setBorder(BorderFactory.createEmptyBorder());
        p.add(sc, BorderLayout.CENTER);
        mudouGrandeza();
        return p;
    }

    private void mudouGrandeza() {
        String[] u = unidades();
        escDe.setOpcoes(u, false);
        escPara.setOpcoes(u, false);
        escDe.escolher(0);
        escPara.escolher(Math.min(1, u.length - 1));
        atualizar();
    }

    @Override void focar() { campoValor.requestFocusInWindow(); }

    @Override
    void atualizar() {
        if (lblResultado == null) return;
        String gr = GRANDEZAS[escGrandeza.indice()];
        String[] u = unidades();
        double v = numero(campoValor);
        marcarErro(campoValor, Double.isNaN(v));
        listaTodas.removeAll();
        if (Double.isNaN(v)) { lblResultado.setText("—"); listaTodas.revalidate(); return; }
        String de = u[escDe.indice()], para = u[escPara.indice()];
        lblResultado.setText(fmt(v) + " " + de + "  =  " + fmt(Unidades.converter(gr, v, de, para)) + " " + para);
        UnifildGraph.Estilo e = est();
        for (String x : u) {
            JLabel nome = new JLabel(x);
            nome.setForeground(UnifildGraph.misturar(e.texto, e.cartao, 0.35f));
            nome.setFont(new Font(e.fonte, Font.PLAIN, e.tamanho));
            JLabel val = new JLabel(fmt(Unidades.converter(gr, v, de, x)), SwingConstants.RIGHT);
            val.setForeground(x.equals(para) ? e.resultado : e.texto);
            val.setFont(new Font(e.fonte, x.equals(para) ? Font.BOLD : Font.PLAIN, e.tamanho));
            JPanel l = new JPanel(new BorderLayout());
            l.setOpaque(false);
            l.add(nome, BorderLayout.WEST);
            l.add(val, BorderLayout.EAST);
            listaTodas.add(l);
        }
        listaTodas.revalidate();
        listaTodas.repaint();
    }

    @Override
    void icone(Graphics2D g2, int x, int y, int l, Color a, Color b) {
        // régua com duas setas opostas
        g2.setColor(b);
        g2.drawRect(x + l / 10, y + l * 6 / 10, l * 8 / 10, l / 5);
        for (int i = 1; i < 8; i++) {
            int xx = x + l / 10 + i * l / 10;
            g2.drawLine(xx, y + l * 6 / 10, xx, y + l * 6 / 10 + (i % 2 == 0 ? l / 9 : l / 16));
        }
        g2.setColor(a);
        int y1 = y + l / 5, y2 = y + l * 2 / 5;
        g2.drawLine(x + l / 5, y1, x + l * 4 / 5, y1);
        g2.drawLine(x + l * 4 / 5, y1, x + l * 7 / 10, y1 - l / 12);
        g2.drawLine(x + l * 4 / 5, y1, x + l * 7 / 10, y1 + l / 12);
        g2.drawLine(x + l / 5, y2, x + l * 4 / 5, y2);
        g2.drawLine(x + l / 5, y2, x + l * 3 / 10, y2 - l / 12);
        g2.drawLine(x + l / 5, y2, x + l * 3 / 10, y2 + l / 12);
    }
}
