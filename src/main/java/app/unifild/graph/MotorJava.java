package app.unifild.graph;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;
import jdk.jshell.Diag;
import jdk.jshell.EvalException;
import jdk.jshell.JShell;
import jdk.jshell.Snippet;
import jdk.jshell.SnippetEvent;
import jdk.jshell.SourceCodeAnalysis;

/**
 * Corre código Java com o JShell (só existe no JDK). Esta classe só é carregada se o módulo
 * jdk.jshell existir, por isso a calculadora continua a funcionar sem ele.
 */
final class MotorJava implements AutoCloseable {

    /** Linhas que o motor escreve: texto normal, resultado ou erro. */
    interface Saida {
        void texto(String s);
        void resultado(String s);
        void erro(String s);
    }

    private final JShell shell;
    private final Saida saida;
    private final PrintStream out, err;
    private final Runnable fimOut, fimErr;

    MotorJava(Saida saida) {
        this.saida = saida;
        Linhas lo = new Linhas(saida::texto), le = new Linhas(saida::erro);
        fimOut = lo::terminar;
        fimErr = le::terminar;
        out = new PrintStream(lo, true, StandardCharsets.UTF_8);
        err = new PrintStream(le, true, StandardCharsets.UTF_8);
        JShell s;
        try {
            // noutra JVM: um ciclo infinito pode ser parado sem fechar a calculadora
            s = JShell.builder().out(out).err(err).build();
        } catch (RuntimeException e) {
            s = JShell.builder().out(out).err(err).executionEngine("local").build();
        }
        shell = s;
        // a própria calculadora fica disponível nos scripts (Calculadora, Matriz, Probabilidade…)
        try {
            java.net.URL u = MotorJava.class.getProtectionDomain().getCodeSource().getLocation();
            shell.addToClasspath(java.nio.file.Path.of(u.toURI()).toString());
            shell.eval("import app.unifild.graph.*;");
        } catch (Exception ignorado) { }
        shell.eval("import java.util.*;");
        shell.eval("import static java.lang.Math.*;");
    }

    /**
     * Corre um script: junta as linhas até formarem instruções completas (como se fossem escritas
     * na consola, uma a uma) e para no primeiro erro, como o Python da NumWorks.
     */
    void correr(String codigo) {
        SourceCodeAnalysis a = shell.sourceCodeAnalysis();
        StringBuilder buf = new StringBuilder();
        try {
            for (String linha : codigo.split("\n", -1)) {
                buf.append(linha).append('\n');
                SourceCodeAnalysis.Completeness c = a.analyzeCompletion(buf.toString()).completeness();
                if (c == SourceCodeAnalysis.Completeness.DEFINITELY_INCOMPLETE
                        || c == SourceCodeAnalysis.Completeness.CONSIDERED_INCOMPLETE) continue;
                String bloco = buf.toString();
                buf.setLength(0);
                if (c == SourceCodeAnalysis.Completeness.EMPTY) continue;
                if (!correrBloco(a, bloco)) return;
            }
            if (!buf.toString().isBlank()) correrBloco(a, buf.toString());
        } finally {
            out.flush();
            err.flush();
            for (PrintStream p : new PrintStream[]{out, err}) p.flush();
            fimOut.run();
            fimErr.run();
        }
    }

    // um bloco pode ter várias instruções na mesma linha: "int k = 7; k * 6"
    private boolean correrBloco(SourceCodeAnalysis a, String bloco) {
        String resto = bloco;
        while (!resto.isBlank()) {
            SourceCodeAnalysis.CompletionInfo info = a.analyzeCompletion(resto);
            if (info.completeness() == SourceCodeAnalysis.Completeness.EMPTY) break;
            String pedaco = info.source();
            if (pedaco == null || info.completeness() == SourceCodeAnalysis.Completeness.DEFINITELY_INCOMPLETE
                    || info.completeness() == SourceCodeAnalysis.Completeness.CONSIDERED_INCOMPLETE) {
                pedaco = resto;
                resto = "";
            } else resto = info.remaining();
            if (!avaliar(pedaco)) return false;
        }
        return true;
    }

    private boolean avaliar(String pedaco) {
        List<SnippetEvent> evs = shell.eval(pedaco);
        for (SnippetEvent ev : evs) {
            if (ev.causeSnippet() != null) continue;
            Snippet sn = ev.snippet();
            if (ev.status() == Snippet.Status.REJECTED) {
                StringBuilder b = new StringBuilder();
                shell.diagnostics(sn).forEach((Diag d) -> {
                    if (b.length() > 0) b.append('\n');
                    b.append(d.getMessage(java.util.Locale.getDefault()));
                });
                saida.erro(b.length() > 0 ? b.toString() : "?");
                return false;
            }
            if (ev.exception() != null) {
                Exception e = ev.exception();
                String nome = e instanceof EvalException ee ? ee.getExceptionClassName() : e.getClass().getSimpleName();
                saida.erro(nome.replaceAll(".*\\.", "") + (e.getMessage() != null ? ": " + e.getMessage() : ""));
                return false;
            }
            String v = ev.value();
            if (v != null && v.matches("[\\w.$]+@[0-9a-f]+")) v = null;      // objeto sem toString: não interessa
            if (v != null && (sn.kind() == Snippet.Kind.EXPRESSION
                    || (sn.kind() == Snippet.Kind.VAR && sn.subKind() != Snippet.SubKind.VAR_DECLARATION_SUBKIND))) {
                String nome = sn instanceof jdk.jshell.VarSnippet vs ? vs.name() : null;
                saida.resultado((nome != null && !nome.startsWith("$") ? nome + " = " : "") + v);
            }
        }
        return true;
    }

    /** Para o código que está a correr (ex.: um ciclo infinito). */
    void parar() { shell.stop(); }

    @Override public void close() { shell.close(); }

    // junta os bytes em linhas de texto
    private static final class Linhas extends OutputStream {
        private final ByteArrayOutputStream b = new ByteArrayOutputStream();
        private final Consumer<String> destino;
        Linhas(Consumer<String> destino) { this.destino = destino; }
        @Override public synchronized void write(int c) {
            if (c == '\n') terminar(); else b.write(c);
        }
        /** Escreve o que ficou sem quebra de linha (ex.: print sem println no fim do script). */
        synchronized void terminar() {
            if (b.size() == 0) return;
            destino.accept(b.toString(StandardCharsets.UTF_8).replace("\r", ""));
            b.reset();
        }
    }
}
