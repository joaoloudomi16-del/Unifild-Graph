package app.unifild.graph;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.nio.file.Path;

/** Abre a calculadora numa janela: {@code java -jar Unifild-Graph.jar [idioma]}. */
public final class Demo {
    private Demo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UnifildGraph calc = new UnifildGraph();
            if (args.length > 0) calc.setIdioma(args[0]);
            UnifildGraph.Estilo estilo = UnifildGraph.Estilo.escuro();
            calc.aplicarEstilo(estilo);
            Path pasta = Path.of(System.getProperty("user.home"), ".unifild-graph");
            calc.setHistorico(Historico.emFicheiro(pasta.resolve("historico.txt")));
            calc.setPastaScripts(pasta.resolve("scripts"));
            JFrame janela = new JFrame("Unifild Graph");
            janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            janela.setIconImages(UnifildGraph.icones());
            janela.getContentPane().setBackground(estilo.fundo);
            janela.add(calc);
            janela.setSize(1100, 720);
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);
        });
    }
}
