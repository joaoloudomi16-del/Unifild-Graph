package app.unifild.graph;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Conversor de unidades. Cada grandeza tem uma unidade base; as outras são um fator dela
 * (a temperatura tem fórmulas próprias).
 * <pre>{@code
 * Unidades.converter("energia", 1, "kWh", "MJ");   // 3.6
 * Unidades.converter("temperatura", 100, "°C", "°F");   // 212
 * }</pre>
 */
public final class Unidades {
    private Unidades() { }

    /** Grandezas e as suas unidades (símbolo → quantas unidades base vale uma). */
    public static final Map<String, Map<String, Double>> GRANDEZAS = new LinkedHashMap<>();

    private static void g(String nome, Object... pares) {
        Map<String, Double> m = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) m.put((String) pares[i], ((Number) pares[i + 1]).doubleValue());
        GRANDEZAS.put(nome, m);
    }

    static {
        g("comprimento", "m", 1, "km", 1e3, "cm", 1e-2, "mm", 1e-3, "µm", 1e-6, "nm", 1e-9, "in", 0.0254, "ft", 0.3048,
                "yd", 0.9144, "mi", 1609.344, "NM", 1852, "Å", 1e-10, "UA", 1.495978707e11, "ano-luz", 9.4607304725808e15);
        g("area", "m²", 1, "km²", 1e6, "cm²", 1e-4, "mm²", 1e-6, "ha", 1e4, "a", 100, "ft²", 0.09290304, "in²", 6.4516e-4,
                "acre", 4046.8564224, "mi²", 2589988.110336);
        g("volume", "m³", 1, "L", 1e-3, "mL", 1e-6, "dm³", 1e-3, "cm³", 1e-6, "gal (US)", 3.785411784e-3,
                "gal (UK)", 4.54609e-3, "ft³", 0.028316846592, "in³", 1.6387064e-5, "bbl", 0.158987294928);
        g("massa", "kg", 1, "g", 1e-3, "mg", 1e-6, "µg", 1e-9, "t", 1e3, "lb", 0.45359237, "oz", 0.028349523125,
                "st", 6.35029318, "u", 1.66053906660e-27);
        g("tempo", "s", 1, "ms", 1e-3, "µs", 1e-6, "min", 60, "h", 3600, "dia", 86400, "semana", 604800, "ano", 31557600);
        g("velocidade", "m/s", 1, "km/h", 1 / 3.6, "mph", 0.44704, "kn", 1852 / 3600.0, "ft/s", 0.3048, "c", 299792458);
        g("temperatura", "°C", 1, "K", 1, "°F", 1);
        g("energia", "J", 1, "kJ", 1e3, "MJ", 1e6, "GJ", 1e9, "cal", 4.184, "kcal", 4184, "Wh", 3600, "kWh", 3.6e6,
                "MWh", 3.6e9, "eV", 1.602176634e-19, "BTU", 1055.05585262, "tep", 4.1868e10);
        g("potencia", "W", 1, "kW", 1e3, "MW", 1e6, "GW", 1e9, "cv", 735.49875, "hp", 745.69987158227, "BTU/h", 0.29307107);
        g("pressao", "Pa", 1, "kPa", 1e3, "MPa", 1e6, "bar", 1e5, "mbar", 100, "atm", 101325, "mmHg", 133.322387415,
                "psi", 6894.757293168, "kgf/cm²", 98066.5);
        g("forca", "N", 1, "kN", 1e3, "dyn", 1e-5, "kgf", 9.80665, "lbf", 4.4482216152605);
        g("angulo", "rad", 1, "°", Math.PI / 180, "grad", Math.PI / 200, "'", Math.PI / 10800, "\"", Math.PI / 648000,
                "volta", 2 * Math.PI);
        g("dados", "B", 1, "bit", 0.125, "kB", 1e3, "MB", 1e6, "GB", 1e9, "TB", 1e12, "KiB", 1024, "MiB", 1048576,
                "GiB", 1073741824.0, "TiB", 1099511627776.0);
        g("radiacao", "Sv", 1, "mSv", 1e-3, "µSv", 1e-6, "rem", 1e-2, "mrem", 1e-5);
    }

    public static double converter(String grandeza, double valor, String de, String para) {
        if ("temperatura".equals(grandeza)) {
            double k = switch (de) {
                case "°C" -> valor + 273.15;
                case "°F" -> (valor - 32) * 5 / 9 + 273.15;
                default -> valor;
            };
            return switch (para) {
                case "°C" -> k - 273.15;
                case "°F" -> (k - 273.15) * 9 / 5 + 32;
                default -> k;
            };
        }
        Map<String, Double> m = GRANDEZAS.get(grandeza);
        if (m == null || !m.containsKey(de) || !m.containsKey(para)) throw new IllegalArgumentException("unidade");
        return valor * m.get(de) / m.get(para);
    }
}
