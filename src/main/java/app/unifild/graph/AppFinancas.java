package app.unifild.graph;

import java.awt.*;
import javax.swing.*;

/** Aplicação Finanças: juros simples e juros compostos (solver TVM: N, I%, PV, PMT, FV). */
final class AppFinancas extends Aplicacao {
    private static final String[] MODOS = {"finCompound", "finSimple"};
    private static final String[] TVM = {"N", "I%", "PV", "PMT", "FV", "P/Y", "C/Y"};
    private static final String[] TVM_PADRAO = {"60", "5", "10000", "", "0", "12", "12"};
    private static final String[] SIMPLES = {"finCapital", "finRate", "finDays"};

    private Escolha escModo, escIncognita, escPagamento, escBase;
    private final JLabel[] lblTvm = new JLabel[7];
    private final UnifildGraph.Campo[] campoTvm = new UnifildGraph.Campo[7];
    private final UnifildGraph.Campo[] campoSimples = new UnifildGraph.Campo[3];
    private JPanel painelTvm, painelSimples;
    private JLabel lblResultado, lblExtra;

    AppFinancas(UnifildGraph g) { super(g); }

    @Override String id() { return "fin"; }

    @Override
    JComponent conteudo() {
        escModo = new Escolha(MODOS, true, i -> mudouModo());
        escIncognita = new Escolha(new String[]{"N", "I%", "PV", "PMT", "FV"}, false, i -> mudouIncognita());
        escIncognita.escolher(3);
        escPagamento = new Escolha(new String[]{"finEnd", "finBegin"}, true, i -> atualizar());
        escBase = new Escolha(new String[]{"365", "360"}, false, i -> atualizar());

        painelTvm = new JPanel(new GridBagLayout());
        painelTvm.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 0, 4, 10);
        c.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < 7; i++) {
            lblTvm[i] = new JLabel(TVM[i]);
            campoTvm[i] = campo(10, this::atualizar);
            campoTvm[i].setText(TVM_PADRAO[i]);
            c.gridy = i; c.gridx = 0; painelTvm.add(lblTvm[i], c);
            c.gridx = 1; painelTvm.add(campoTvm[i], c);
        }
        c.gridy = 0; c.gridx = 2; painelTvm.add(rotulo("finSolveFor"), c);
        c.gridx = 3; painelTvm.add(escIncognita, c);
        c.gridy = 1; c.gridx = 2; painelTvm.add(rotulo("finPayment"), c);
        c.gridx = 3; painelTvm.add(escPagamento, c);

        painelSimples = new JPanel(new GridBagLayout());
        painelSimples.setOpaque(false);
        for (int i = 0; i < 3; i++) {
            campoSimples[i] = campo(10, this::atualizar);
            c.gridy = i; c.gridx = 0; painelSimples.add(rotulo(SIMPLES[i]), c);
            c.gridx = 1; painelSimples.add(campoSimples[i], c);
        }
        campoSimples[0].setText("1000");
        campoSimples[1].setText("3");
        campoSimples[2].setText("90");
        c.gridy = 3; c.gridx = 0; painelSimples.add(rotulo("finYearDays"), c);
        c.gridx = 1; painelSimples.add(escBase, c);

        lblResultado = resultado();
        lblExtra = new JLabel(" ");
        lblExtra.putClientProperty("dica", Boolean.TRUE);
        JPanel cart = cartao(new BorderLayout());
        cart.add(coluna(12, escModo, painelTvm, painelSimples, Box.createVerticalStrut(6), lblResultado, lblExtra,
                dica("finSignHint")), BorderLayout.NORTH);
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(cart, BorderLayout.CENTER);
        mudouModo();
        return p;
    }

    private void mudouModo() {
        boolean tvm = escModo.indice() == 0;
        painelTvm.setVisible(tvm);
        painelSimples.setVisible(!tvm);
        mudouIncognita();
    }

    private void mudouIncognita() {
        int x = escIncognita.indice();
        for (int i = 0; i < 5; i++) {
            campoTvm[i].setEnabled(i != x);
            if (i == x) campoTvm[i].setText("");
        }
        atualizar();
    }

    @Override void focar() { (escModo.indice() == 0 ? campoTvm[0] : campoSimples[0]).requestFocusInWindow(); }

    @Override
    void atualizar() {
        if (lblResultado == null) return;
        lblExtra.setText(" ");
        if (escModo.indice() == 1) {
            double cap = numero(campoSimples[0]), taxa = numero(campoSimples[1]), dias = numero(campoSimples[2]);
            for (int i = 0; i < 3; i++) marcarErro(campoSimples[i], Double.isNaN(numero(campoSimples[i])));
            if (Double.isNaN(cap) || Double.isNaN(taxa) || Double.isNaN(dias)) { lblResultado.setText("—"); return; }
            double j = Financas.jurosSimples(cap, taxa, dias, escBase.indice() == 1);
            lblResultado.setText(tx("finInterest") + " = " + fmt(arred(j)));
            lblExtra.setText(tx("finTotal") + " = " + fmt(arred(cap + j)));
            return;
        }
        int x = escIncognita.indice();
        double[] v = new double[7];
        boolean ok = true;
        for (int i = 0; i < 7; i++) {
            if (i == x) continue;
            v[i] = numero(campoTvm[i]);
            boolean mal = Double.isNaN(v[i]) || (i >= 5 && v[i] <= 0);
            marcarErro(campoTvm[i], mal);
            ok &= !mal;
        }
        marcarErro(campoTvm[x], false);
        if (!ok) { lblResultado.setText("—"); return; }
        try {
            double r = Financas.tvm(Financas.Incognita.values()[x], v[0], v[1], v[2], v[3], v[4], v[5], v[6],
                    escPagamento.indice() == 1);
            lblResultado.setText(TVM[x] + " = " + fmt(x == 1 || x == 0 ? Math.round(r * 1e6) / 1e6 : arred(r)));
            if (x == 3) lblExtra.setText(tx("finTotalPaid") + " = " + fmt(arred(-r * v[0])));
        } catch (ArithmeticException | IllegalArgumentException e) {
            lblResultado.setText(tx("funcNone"));
        }
    }

    private static double arred(double v) { return Math.round(v * 100) / 100.0; }

    @Override
    void icone(Graphics2D g2, int x, int y, int l, Color a, Color b) {
        // pilhas de moedas a crescer
        for (int k = 0; k < 3; k++) {
            int n = 2 + k * 2;
            for (int i = 0; i < n; i++) {
                int cx = x + l / 8 + k * l * 5 / 16, cy = (int) (y + l * 0.82 - i * l * 0.1);
                g2.setColor(k == 2 ? a : UnifildGraph.misturar(a, b, 0.5f));
                g2.fillOval(cx, cy, l / 4, l / 9);
                g2.setColor(b);
                g2.drawOval(cx, cy, l / 4, l / 9);
            }
        }
    }
}
