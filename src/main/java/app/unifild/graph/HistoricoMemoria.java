package app.unifild.graph;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Histórico em memória, com cópia opcional num ficheiro de texto (uma linha por registo). */
final class HistoricoMemoria implements Historico {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final ArrayList<Registo> registos = new ArrayList<>();
    private final Path ficheiro;
    private long proximo = 1;

    HistoricoMemoria(Path ficheiro) {
        this.ficheiro = ficheiro;
        if (ficheiro != null && Files.exists(ficheiro)) {
            try {
                for (String l : Files.readAllLines(ficheiro, StandardCharsets.UTF_8)) {
                    String[] p = l.split("\t", -1);
                    if (p.length < 7) continue;
                    long id = Long.parseLong(p[0]);
                    registos.add(new Registo(id, des(p[1]), des(p[2]), des(p[3]), des(p[4]), des(p[5]), des(p[6])));
                    proximo = Math.max(proximo, id + 1);
                }
            } catch (IOException | RuntimeException ignorado) { }
        }
    }

    private static String esc(String s) {
        if (s == null) return "\u0000";
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n");
    }

    private static String des(String s) {
        if ("\u0000".equals(s)) return null;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                b.append(n == 't' ? '\t' : n == 'n' ? '\n' : n);
            } else b.append(c);
        }
        return b.toString();
    }

    private synchronized void gravar() {
        if (ficheiro == null) return;
        try {
            if (ficheiro.getParent() != null) Files.createDirectories(ficheiro.getParent());
            ArrayList<String> linhas = new ArrayList<>();
            for (Registo r : registos) {
                linhas.add(r.id() + "\t" + esc(r.aplicacao()) + "\t" + esc(r.expressao()) + "\t" + esc(r.exato())
                        + "\t" + esc(r.aproximado()) + "\t" + esc(r.data()) + "\t" + esc(r.dados()));
            }
            Files.write(ficheiro, linhas, StandardCharsets.UTF_8);
        } catch (IOException ignorado) { }
    }

    @Override public synchronized void guardar(String app, String expr, String exato, String aprox, String dados) {
        // um cálculo igual a um já guardado passa para o topo, em vez de ficar repetido
        registos.removeIf(r -> r.aplicacao().equals(app) && java.util.Objects.equals(r.expressao(), expr)
                && java.util.Objects.equals(r.dados(), dados));
        registos.add(new Registo(proximo++, app, expr, exato, aprox, LocalDateTime.now().format(DATA), dados));
        gravar();
    }

    @Override public synchronized String ultimosDados(String app) {
        for (int i = registos.size() - 1; i >= 0; i--) if (registos.get(i).aplicacao().equals(app)) return registos.get(i).dados();
        return null;
    }

    @Override public synchronized List<Registo> listar(String app, String filtro) {
        String f = filtro == null ? "" : filtro.trim().toLowerCase(Locale.ROOT);
        ArrayList<Registo> r = new ArrayList<>();
        for (int i = registos.size() - 1; i >= 0 && r.size() < 500; i--) {
            Registo x = registos.get(i);
            if (!x.aplicacao().equals(app)) continue;
            if (!f.isEmpty() && !(contem(x.expressao(), f) || contem(x.exato(), f) || contem(x.aproximado(), f))) continue;
            r.add(x);
        }
        return r;
    }

    private static boolean contem(String s, String f) { return s != null && s.toLowerCase(Locale.ROOT).contains(f); }

    @Override public synchronized void apagar(long id) { registos.removeIf(r -> r.id() == id); gravar(); }
    @Override public synchronized void limpar(String app) { registos.removeIf(r -> r.aplicacao().equals(app)); gravar(); }
    @Override public synchronized void limparTudo() { registos.clear(); gravar(); }

    @Override public synchronized long[] tamanho(String app) {
        long n = 0, bytes = 0;
        for (Registo r : registos) {
            if (app != null && !r.aplicacao().equals(app)) continue;
            n++;
            for (String s : r.comoLinha()) if (s != null) bytes += s.getBytes(StandardCharsets.UTF_8).length;
        }
        return new long[]{n, bytes};
    }
}
