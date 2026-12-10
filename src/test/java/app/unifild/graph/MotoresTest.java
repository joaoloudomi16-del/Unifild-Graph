package app.unifild.graph;

import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MotoresTest {
    @Test void complexos() throws Exception {
        assertEquals("5+i", Complexo.calcular("(2+3i)*(1-i)", false).texto());
        assertEquals("2i", Complexo.calcular("sqrt(-4)", false).texto());
        assertEquals(-1, Complexo.calcular("e^(i*pi)", false).re, 1e-12);
        assertTrue(Complexo.temI("3+2i"));
        assertFalse(Complexo.temI("sin(x)+int(x,x,0,1)"));
    }

    @Test void raizes() {
        Complexo[] r = Complexo.raizes(1, -6, 11, -6);
        assertEquals(1, r[0].re, 1e-9);
        assertEquals(3, r[2].re, 1e-9);
    }

    @Test void matrizes() throws Exception {
        Map<String, Matriz> m = Map.of("A", Matriz.de(new double[][]{{1, 2}, {3, 4}}));
        assertEquals(-2, Matriz.calcular("det(A)", m).get(0, 0), 1e-12);
        assertEquals("[[1, 0], [0, 1]]", Matriz.calcular("A*inv(A)", m).texto());
        assertEquals(32, Matriz.calcular("dot([1,2,3],[4,5,6])", m).get(0, 0), 1e-12);
    }

    @Test void probabilidades() {
        assertEquals(0.975, Probabilidade.normal(0, 1).cdf(1.959964), 1e-6);
        assertEquals(0.1171875, Probabilidade.binomial(10, 0.5).pmf(3), 1e-12);
        assertEquals(2.228139, Probabilidade.tStudent(10).inversa(0.975), 1e-5);
    }

    @Test void inferencia() {
        Inferencia.Resultado r = Inferencia.testeProporcao(60, 100, 0.5, Inferencia.Hipotese.MAIOR);
        assertEquals(2, r.estatistica(), 1e-9);
        assertEquals(0.02275, r.p(), 1e-5);
    }

    @Test void financas() {
        assertEquals(-188.7123, Financas.tvm(Financas.Incognita.PMT, 60, 5, 10000, 0, 0, 12, 12, false), 1e-3);
    }

    @Test void unidadesESucessoes() throws Exception {
        assertEquals(3.6, Unidades.converter("energia", 1, "kWh", "MJ"), 1e-12);
        assertEquals(212, Unidades.converter("temperatura", 100, "°C", "°F"), 1e-9);
        assertEquals(1023, Sucessao.recorrente("u", "2u(n)", 1, 0).soma(0, 9), 1e-9);
    }

    @Test void textosEm16Idiomas() {
        Map<String, String> en = Textos.de("EN");
        for (String i : Textos.IDIOMAS) {
            Map<String, String> t = Textos.de(i);
            assertEquals(en.keySet(), t.keySet(), i);
        }
    }
}
