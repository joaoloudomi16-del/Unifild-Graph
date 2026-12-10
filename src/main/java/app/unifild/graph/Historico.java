package app.unifild.graph;

import java.util.List;

/**
 * Onde a calculadora guarda o histórico de cada aplicação ("calc", "func", "eq", ...).
 * <p>
 * A biblioteca traz duas implementações: {@link #emMemoria()} (perde-se ao fechar o programa, é a
 * usada por omissão) e {@link #emFicheiro(java.nio.file.Path)}. Para guardar numa base de dados
 * própria, basta implementar esta interface e passá-la a {@link UnifildGraph#setHistorico(Historico)}.
 */
public interface Historico {

    /** Um cálculo guardado. {@code dados} é o estado da página, para o botão «Usar» o repor. */
    record Registo(long id, String aplicacao, String expressao, String exato, String aproximado,
                   String data, String dados) {
        String[] comoLinha() {
            return new String[]{String.valueOf(id), expressao, exato, aproximado, data, dados};
        }
    }

    void guardar(String aplicacao, String expressao, String exato, String aproximado, String dados);

    /** Os dados do último registo dessa aplicação (para não guardar duas vezes seguidas o mesmo). */
    String ultimosDados(String aplicacao);

    /** Registos de uma aplicação, do mais recente para o mais antigo, filtrados pelo texto (pode ser vazio). */
    List<Registo> listar(String aplicacao, String filtro);

    void apagar(long id);

    void limpar(String aplicacao);

    void limparTudo();

    /** Número de registos e bytes ocupados por uma aplicação (ou por todas, se {@code aplicacao} for null). */
    long[] tamanho(String aplicacao);

    static Historico emMemoria() { return new HistoricoMemoria(null); }

    /** Guarda num ficheiro de texto (é criado se não existir). */
    static Historico emFicheiro(java.nio.file.Path ficheiro) { return new HistoricoMemoria(ficheiro); }

    /** Não guarda nada (o botão «Histórico» desaparece). */
    Historico NENHUM = new Historico() {
        public void guardar(String a, String e, String x, String y, String d) { }
        public String ultimosDados(String a) { return null; }
        public List<Registo> listar(String a, String f) { return List.of(); }
        public void apagar(long id) { }
        public void limpar(String a) { }
        public void limparTudo() { }
        public long[] tamanho(String a) { return new long[]{0, 0}; }
    };
}
