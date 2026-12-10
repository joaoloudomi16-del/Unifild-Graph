package app.unifild.graph;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CalculadoraTest {
    private final Calculadora c = new Calculadora();

    private double v(String e) throws Exception { return c.calcular(e).valor; }

    @Test void contas() throws Exception {
        assertEquals(14, v("2+3*4"), 1e-12);
        assertEquals(Math.sqrt(50), v("sqrt(50)"), 1e-12);
        assertEquals(8, v("2^3"), 1e-12);
    }

    @Test void integralESomatorio() throws Exception {
        assertEquals(9, v("int(x^2,x,0,3)"), 1e-9);
        assertEquals(55, v("sum(k,k,1,10)"), 1e-12);
    }

    @Test void derivadaNumPonto() throws Exception {
        assertEquals(12, v("d/dx(x^3)|x=2"), 1e-6);
    }

    @Test void erroDeSintaxe() {
        assertThrows(Calculadora.ErroSintaxe.class, () -> c.calcular("2+*3"));
    }
}
