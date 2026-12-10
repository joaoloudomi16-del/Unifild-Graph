package app.unifild.graph;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/** Textos da interface nos 16 idiomas (ficheiros textos/XX.properties dentro do jar). */
public final class Textos {
    private Textos() { }

    /** Códigos dos idiomas disponíveis. */
    public static final String[] IDIOMAS = {"PT", "EN", "ES", "FR", "DE", "IT", "PL", "CS", "SK", "RU",
            "LV", "HR", "BS", "RO", "SL", "TR"};

    /** Idioma do sistema, se for um dos 16; senão, inglês. */
    public static String idiomaDoSistema() {
        String l = Locale.getDefault().getLanguage().toUpperCase(Locale.ROOT);
        for (String i : IDIOMAS) if (i.equals(l)) return i;
        return "EN";
    }

    /** Textos de um idioma; o que faltar vem do inglês. */
    public static Map<String, String> de(String codigo) {
        Map<String, String> m = new HashMap<>(ler("EN"));
        if (codigo != null && !"EN".equalsIgnoreCase(codigo)) m.putAll(ler(codigo.toUpperCase(Locale.ROOT)));
        return m;
    }

    private static Map<String, String> ler(String codigo) {
        Map<String, String> m = new HashMap<>();
        try (InputStream in = Textos.class.getResourceAsStream("textos/" + codigo + ".properties")) {
            if (in == null) return m;
            Properties p = new Properties();
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String k : p.stringPropertyNames()) m.put(k, p.getProperty(k));
        } catch (IOException ignorado) { }
        return m;
    }
}
