package app.unifild.graph;

import java.awt.*;
import javax.swing.*;

/** Aplicação Definições: idioma, tema, tamanho do texto e unidade dos ângulos. */
final class AppDefinicoes extends Aplicacao {
    private static final String[] NOMES_IDIOMAS = {"Português", "English", "Español", "Français", "Deutsch", "Italiano",
            "Polski", "Čeština", "Slovenčina", "Русский", "Latviešu", "Hrvatski", "Bosanski", "Română", "Slovenščina", "Türkçe"};
    private static final String[] TEMAS = {"setThemeDark", "setThemeLight", "Candy", "setThemeGalaxy", "Solarized Dark"};
    private static final String[] TAMANHOS = {"setSizeSmall", "setSizeMedium", "setSizeLarge"};
    private static final int[] PX = {14, 16, 20};
    private Escolha escIdioma, escTema, escTamanho, escAngulo;
    private boolean aMudar;

    AppDefinicoes(UnifildGraph g) { super(g); }

    @Override String id() { return "defs"; }

    @Override
    JComponent conteudo() {
        escIdioma = new Escolha(NOMES_IDIOMAS, false, i -> g.setIdioma(Textos.IDIOMAS[i]));
        escTema = new Escolha(TEMAS, true, i -> aplicarTema());
        escTamanho = new Escolha(TAMANHOS, true, i -> aplicarTema());
        escTamanho.escolher(1);
        escAngulo = new Escolha(new String[]{"setRadians", "setDegrees"}, true, i -> g.getMotor().setGraus(i == 1));
        JPanel grelha = new JPanel(new GridBagLayout());
        grelha.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 0, 8, 18);
        c.anchor = GridBagConstraints.WEST;
        Object[][] linhas = {{"setLanguage", escIdioma}, {"setTheme", escTema}, {"setTextSize", escTamanho}, {"setAngle", escAngulo}};
        for (int i = 0; i < linhas.length; i++) {
            c.gridy = i; c.gridx = 0; grelha.add(rotulo((String) linhas[i][0]), c);
            c.gridx = 1; grelha.add((Component) linhas[i][1], c);
        }
        JPanel cart = cartao(new BorderLayout());
        cart.add(coluna(14, grelha, dica("setHint")), BorderLayout.NORTH);
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(cart, BorderLayout.NORTH);
        return p;
    }

    private void aplicarTema() {
        if (aMudar) return;
        UnifildGraph.Estilo e = switch (escTema.indice()) {
            case 1 -> UnifildGraph.Estilo.claro();
            case 2 -> UnifildGraph.Estilo.candy();
            case 3 -> UnifildGraph.Estilo.galaxia();
            case 4 -> UnifildGraph.Estilo.solarized();
            default -> UnifildGraph.Estilo.escuro();
        };
        e = e.comLetra(est().fonte, PX[escTamanho.indice()]);
        g.aplicarEstilo(e);
        Container janela = SwingUtilities.getWindowAncestor(g);
        if (janela instanceof RootPaneContainer r) r.getContentPane().setBackground(e.fundo);
        g.repaint();
    }

    @Override void focar() { escIdioma.requestFocusInWindow(); }

    @Override
    void atualizar() {
        if (escIdioma == null) return;
        aMudar = true;
        int i = java.util.Arrays.asList(Textos.IDIOMAS).indexOf(idioma);
        if (i >= 0) escIdioma.escolher(i);
        escAngulo.escolher(g.getMotor().isGraus() ? 1 : 0);
        aMudar = false;
    }

    @Override
    void icone(Graphics2D g2, int x, int y, int l, Color a, Color b) {
        // três cursores (como a NumWorks)
        for (int i = 0; i < 3; i++) {
            int yy = y + l / 5 + i * l * 3 / 10;
            g2.setColor(b);
            g2.drawLine(x + l / 10, yy, x + l * 9 / 10, yy);
            int cx = x + l * (new int[]{3, 7, 5}[i]) / 10;
            g2.setColor(a);
            g2.fillOval(cx - l / 12, yy - l / 12, l / 6, l / 6);
        }
    }
}
