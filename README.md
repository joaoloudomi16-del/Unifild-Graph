# Unifild Graph

Here I give to all who want it a calculator with graphical properties like **Unifild**, but more focused on calculation.

**Unifild Graph** is a complete graphing calculator for **Java Swing**, in a single `JPanel` you can put in any window. It started as the calculator inside [Unifild](https://unifild.web.app), and works like a NumWorks / TI-84: an apps screen, everything usable from the keyboard, 16 languages and 5 themes. It has **no dependencies and no database**.

## Apps

| App | What it does |
|---|---|
| **Calculation** | Exact and decimal results, fractions, roots, `d/dx`, integrals, sums, products, factorisation, **complex numbers** (`(2+3i)*(1-i)`, `sqrt(-4)`, `e^(i pi)`) |
| **Functions** | Many functions at once, graph, value table, zeros, minimum, maximum, intersection, integral (shaded area) and tangent line |
| **Equations** | Equations and linear systems up to 3 unknowns; **all roots of polynomials up to degree 4, real and complex** |
| **Statistics** | Lists L1–L6, one-variable statistics, histogram, box plot, frequencies |
| **Regression** | 11 models (linear, quadratic, cubic, quartic, exponential, logarithmic, power, sinusoidal, logistic…) with r² |
| **Probability** | Normal, binomial, Poisson, geometric, Student's t, χ², Fisher's F, exponential, uniform; P(X ≤ x), P(a ≤ X ≤ b), inverse, with the area shaded |
| **Inference** | Hypothesis tests and confidence intervals: mean (t and z), proportion, two means (Welch), two proportions |
| **Sequences** | Up to 3 sequences, explicit or recursive, with table, graph and sums |
| **Java** | Instead of Python: write Java scripts and run them, plus a `jshell>` console, with the calculator classes ready to use (needs a JDK) |
| **Matrices** | Matrices and vectors A–D: `det`, `inv`, `A^T`, `rref`, `rank`, `tr`, `dot`, `cross`, `norm`, powers |
| **Finance** | Compound interest (TVM solver: N, I%, PV, PMT, FV) and simple interest |
| **Units** | 14 quantities (length, energy, power, pressure, temperature, radiation dose…) |
| **Periodic table** | The 118 elements with mass, group, period and electron configuration |
| **Settings** | Language, theme, text size and angle unit |

Languages: Português, English, Español, Français, Deutsch, Italiano, Polski, Čeština, Slovenčina, Русский, Latviešu, Hrvatski, Bosanski, Română, Slovenščina, Türkçe.

## Installing

### Gradle / Maven (JitPack)

```groovy
repositories { maven { url 'https://jitpack.io' } }
dependencies { implementation 'com.github.joaoloudomi16-del:Unifild-Graph:v1.0.0' }
```

```xml
<repositories>
    <repository><id>jitpack.io</id><url>https://jitpack.io</url></repository>
</repositories>
<dependency>
    <groupId>com.github.joaoloudomi16-del</groupId>
    <artifactId>Unifild-Graph</artifactId>
    <version>v1.0.0</version>
</dependency>
```

### Just the .jar

Download `Unifild-Graph.jar` from [Releases](https://github.com/joaoloudomi16-del/Unifild-Graph/releases) and put it on your classpath (for example in the `lib` folder). Java 17 or newer.

To try it right away: `java -jar Unifild-Graph.jar` (or `java -jar Unifild-Graph.jar EN` for a language).

## Using it

```java
import app.unifild.graph.Historico;
import app.unifild.graph.UnifildGraph;
import javax.swing.*;
import java.nio.file.Path;

UnifildGraph calc = new UnifildGraph();
calc.setIdioma("EN");                                   // PT, EN, ES, FR, DE, IT, PL, CS, SK, RU, LV, HR, BS, RO, SL, TR
calc.aplicarEstilo(UnifildGraph.Estilo.escuro());       // escuro, claro, candy, galaxia, solarized
calc.setHistorico(Historico.emFicheiro(Path.of("history.txt")));   // optional: by default it is kept in memory
calc.setPastaScripts(Path.of("scripts"));               // optional: where the Java app keeps its scripts

JFrame window = new JFrame("Calculator");
window.add(calc);
window.setSize(1100, 720);
window.setVisible(true);
```

### Your own colours

```java
UnifildGraph.Estilo e = UnifildGraph.Estilo.claro().comLetra("Segoe UI", 18);
e.destaque = new java.awt.Color(220, 38, 38);           // accent colour
calc.aplicarEstilo(e);
```

### Your own history storage

Implement `app.unifild.graph.Historico` (save, list, delete…) to keep the history in your own database, and pass it to `setHistorico`. `Historico.NENHUM` turns the history off.

### Without a window

The engines can be used on their own:

```java
new Calculadora().calcular("int(x^2,x,0,3)").valor;           // 9
Complexo.calcular("(1+i)^2", false).texto();                  // "2i"
Matriz.calcular("det(A)", Map.of("A", Matriz.de(new double[][]{{1, 2}, {3, 4}})));   // -2
Probabilidade.normal(0, 1).inversa(0.975);                    // 1.959964
Inferencia.testeMedia(5.2, 1.1, 30, 5, Inferencia.Hipotese.DIFERENTE).p();
Financas.tvm(Financas.Incognita.PMT, 60, 5, 10000, 0, 0, 12, 12, false);   // -188.71
Unidades.converter("energia", 1, "kWh", "MJ");                // 3.6
Sucessao.recorrente("u", "2u(n)", 1, 0).termo(10);            // 1024
```

### The Java app

The Java app uses **JShell**, which only comes with the **JDK**. On a plain Java runtime the app shows a short notice and every other app keeps working. Scripts run in a separate JVM, so **Stop** can end an infinite loop without closing the calculator. Inside a script you can use `Calculadora`, `Complexo`, `Matriz`, `Probabilidade` and the rest of the library:

```java
var c = new Calculadora();
c.calcular("int(x^2,x,0,3)").valor        // 9.0
Probabilidade.normal(0, 1).cdf(1.96)      // 0.9750021048517796
```

## Keyboard

- **Esc** goes back to the apps screen, **arrows + Enter** open an app.
- In Calculation, **↑ ↓** bring back earlier calculations.
- In the Java app, **Ctrl+Enter** runs the script.
- The **menu key** (next to the right Ctrl) opens the toolbox with ∫, Σ, d/dx and the other functions.

## Building

```
mvn package
```

The jar ends up in `target/`. Every push is built by GitHub Actions, and pushing a tag `v*` publishes the jar in Releases.

## License

[MIT](LICENSE) © 2026 João Luís Lourenço Domingos

---

## Português

O **Unifild Graph** é a calculadora gráfica do [Unifild](https://unifild.web.app) numa biblioteca Java para quem a quiser usar nos seus programas: cálculo (também com números complexos), funções, equações, estatística, regressão, probabilidades, inferência, sucessões, Java (no lugar do Python), matrizes, finanças, unidades e tabela periódica, em 16 idiomas e sem base de dados. Para usar, basta `new UnifildGraph()` e pô-la numa janela, como no exemplo acima.
