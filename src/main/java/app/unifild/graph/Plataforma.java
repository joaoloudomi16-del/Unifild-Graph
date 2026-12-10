package app.unifild.graph;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Sistema operativo e tipos de letra com alternativas (Windows, macOS e Linux). */
final class Plataforma {
    private Plataforma() { }

    static final String OS = System.getProperty("os.name", "").toLowerCase();
    static final boolean MAC = OS.contains("mac");
    static final boolean LINUX = OS.contains("linux") || OS.contains("nix");

    private static final String[] SEM_SERIFA = {"Segoe UI", "SF Pro Text", "Helvetica Neue", "Open Sans", "Noto Sans",
            "Ubuntu", "Cantarell", "DejaVu Sans", "Liberation Sans", "Arial", Font.SANS_SERIF};
    private static final String[] MONO = {"Consolas", "Cascadia Code", "Menlo", "DejaVu Sans Mono", "Liberation Mono", Font.MONOSPACED};
    private static Set<String> instaladas;

    private static boolean existe(String nome) {
        if (instaladas == null) {
            instaladas = new HashSet<>(Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        }
        return instaladas.contains(nome);
    }

    /** Devolve o tipo de letra pedido ou, se não existir neste computador, o parecido mais próximo. */
    static String fonte(String nome) {
        if (nome == null || existe(nome)) return nome;
        String[] alt = switch (nome) {
            case "Consolas", "Cascadia Code", "Menlo" -> MONO;
            default -> SEM_SERIFA;
        };
        for (String a : alt) if (a.equals(Font.SANS_SERIF) || a.equals(Font.MONOSPACED) || existe(a)) return a;
        return Font.SANS_SERIF;
    }
}
