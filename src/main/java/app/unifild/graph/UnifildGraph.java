package app.unifild.graph;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.Map;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Unifild Graph: calculadora gráfica completa num {@link JPanel}, pronta a pôr em qualquer janela Swing.
 * <p>
 * Tem um ecrã de aplicações (Cálculo, Funções com listas e estatística, Equações, Tabela periódica, ...),
 * pensado para se usar só com o teclado, como numa calculadora gráfica.
 * <pre>{@code
 * JFrame janela = new JFrame("Calculadora");
 * UnifildGraph calc = new UnifildGraph();
 * calc.setIdioma("PT");                         // 16 idiomas
 * calc.aplicarEstilo(UnifildGraph.Estilo.escuro());
 * janela.add(calc);
 * }</pre>
 */
public class UnifildGraph extends JPanel {

    // ===================== ESTILO (vem do tema da app) =====================
    /**
     * Cores e tipo de letra da calculadora. Use um dos temas prontos ({@link #escuro()}, {@link #claro()},
     * {@link #candy()}, {@link #galaxia()}, {@link #solarized()}) ou preencha os campos à mão e passe-o a
     * {@link UnifildGraph#aplicarEstilo(Estilo)}.
     */
    /**
     * O ícone do Unifild Graph em vários tamanhos (16 a 256 px), para usar em
     * {@code janela.setIconImages(UnifildGraph.icones())}.
     */
    public static java.util.List<java.awt.Image> icones() {
        java.util.List<java.awt.Image> lista = new java.util.ArrayList<>();
        for (int n : new int[] {16, 24, 32, 48, 64, 128, 256}) {
            java.net.URL url = UnifildGraph.class.getResource("/icone/icone-" + n + ".png");
            if (url != null) lista.add(new javax.swing.ImageIcon(url).getImage());
        }
        return lista;
    }

    public static final class Estilo {
        public Color fundo, cartao, borda, campo, campoBorda, texto, destaque, destaqueTexto, resultado;
        public String fonte = Plataforma.fonte("Segoe UI");
        public int tamanho = 16;

        private static Estilo de(Color fundo, Color cartao, Color borda, Color campo, Color campoBorda, Color texto,
                                 Color destaque, Color destaqueTexto, Color resultado) {
            Estilo e = new Estilo();
            e.fundo = fundo; e.cartao = cartao; e.borda = borda; e.campo = campo; e.campoBorda = campoBorda;
            e.texto = texto; e.destaque = destaque; e.destaqueTexto = destaqueTexto; e.resultado = resultado;
            return e;
        }

        public static Estilo escuro() {
            return de(new Color(30, 30, 30), new Color(38, 38, 38), new Color(70, 70, 70), new Color(45, 45, 45),
                    new Color(80, 80, 80), Color.WHITE, new Color(0, 120, 255), Color.WHITE, new Color(0, 255, 140));
        }

        public static Estilo claro() {
            return de(new Color(243, 244, 246), Color.WHITE, new Color(205, 210, 218), Color.WHITE,
                    new Color(170, 176, 186), new Color(31, 35, 40), new Color(0, 103, 214), Color.WHITE, new Color(10, 143, 78));
        }

        public static Estilo candy() {
            return de(new Color(255, 236, 245), new Color(255, 250, 253), new Color(246, 182, 212), Color.WHITE,
                    new Color(238, 160, 198), new Color(92, 34, 74), new Color(236, 72, 153), Color.WHITE, new Color(147, 51, 234));
        }

        public static Estilo galaxia() {
            return de(new Color(13, 10, 33), new Color(27, 21, 60), new Color(98, 76, 190), new Color(26, 20, 58),
                    new Color(106, 86, 200), new Color(236, 232, 255), new Color(139, 92, 246), Color.WHITE, new Color(45, 226, 190));
        }

        public static Estilo solarized() {
            return de(new Color(0, 43, 54), new Color(7, 54, 66), new Color(25, 85, 95), new Color(0, 56, 71),
                    new Color(42, 161, 152), new Color(147, 161, 161), new Color(26, 113, 112), new Color(253, 246, 227), new Color(133, 153, 0));
        }

        /** Cópia, para mudar só o tipo de letra ou o tamanho. */
        public Estilo comLetra(String fonte, int tamanho) {
            Estilo e = de(fundo, cartao, borda, campo, campoBorda, texto, destaque, destaqueTexto, resultado);
            e.fonte = Plataforma.fonte(fonte);
            e.tamanho = tamanho;
            return e;
        }
    }

    Estilo est = Estilo.escuro();
    private Historico historico = Historico.emMemoria();
    private Map<String, String> t;                 // textos no idioma escolhido

    private final Calculadora motor = new Calculadora();
    private final CardLayout cartoes = new CardLayout();
    private final JPanel paginas = new JPanel(cartoes);
    private String paginaAtual = "apps";

    // ---------- ecrã das aplicações ----------
    // ordem do ecrã das aplicações (como a NumWorks); "stat" e "reg" abrem as Listas das Funções
    static final String[] IDS_APPS = {"calc", "func", "eq", "stat", "reg", "prob", "inf", "seq", "java", "mat", "fin", "uni", "tab", "defs"};
    private static final String[] CHAVES_APPS = {"appCalc", "appFunc", "appEq", "appStat", "appReg", "appProb", "appInf",
            "appSeq", "appJava", "appMat", "appFin", "appUnits", "appTab", "appSettings"};
    private final java.util.LinkedHashMap<String, Aplicacao> extras = new java.util.LinkedHashMap<>();
    private final java.util.HashMap<String, JLabel> tituloPorPagina = new java.util.HashMap<>();
    private final java.util.HashMap<String, JLabel> dicaPorPagina = new java.util.HashMap<>();
    private String paginaEmConstrucao;
    private final AppIcone[] icones = new AppIcone[IDS_APPS.length];
    private int iconeSelecionado = 0;
    private JLabel lblTituloApps;

    // ---------- cabeçalhos das aplicações ----------
    private final ArrayList<JButton> botoesVoltar = new ArrayList<>();
    private final ArrayList<JLabel> titulosApps = new ArrayList<>();
    private final ArrayList<JLabel> dicas = new ArrayList<>();

    // ---------- cálculo ----------
    private JPanel listaContas;
    private JScrollPane scrollContas;
    private JTextField entradaCalculo;
    private Formula2D previsao;
    private JButton btnAngulo, btnLimparContas, btnHistCalculos;
    private final ArrayList<JButton> botoesHistorico = new ArrayList<>();   // "Histórico" no cabeçalho das Funções, Equações e Xénon
    private final ArrayList<String[]> contas = new ArrayList<>();   // {expressão, exato ou null, aproximado, erro? "1":"0"}
    private int posHistorico = -1;                                  // para as setas ↑↓

    // ---------- funções ----------
    // quantas funções forem precisas: f, g, h, p, q, r, ... (o botão "+" junta mais uma)
    private final ArrayList<JTextField> camposFuncao = new ArrayList<>();
    private JPopupMenu menuFerramentas;           // menu de ferramentas aberto (para a tecla de menu o fechar)
    private boolean teclaMenuEmBaixo;
    private final ArrayList<JLabel> nomesFuncao = new ArrayList<>();
    private final ArrayList<JLabel> derivadasFuncao = new ArrayList<>();     // f′(x) = ... por baixo de cada função
    private final ArrayList<JPanel> linhasFuncao = new ArrayList<>();
    private final JTextField[] ultimoCampoFuncao = new JTextField[1];        // onde escreve o teclado no ecrã
    private JPanel listaFuncoes;
    private JScrollPane scrollFuncoes;
    private Botao btnAdicionarFuncao;
    private Grafico grafico;
    private JTextField campoIrX;
    private JLabel lblValorY;                                       // = ... ao lado da caixa "x ="
    private Botao btnFuncaoY;
    private Botao btnIntegral, btnTangente;                         // ∫ (área) e reta tangente no gráfico                                       // escolhe a função para calcular o y
    private int funcaoY = -1;                                       // -1 = a do cursor (ou a primeira)
    private int ultimaCurvaCursor = -1;                             // para o "f(x) =" seguir a curva do cursor (↑ ↓ ou clique)
    private final JButton[] botoesCalculo = new JButton[4];      // zero, mínimo, máximo, interseção
    private static final Color[] CORES_FUNCOES = {
        new Color(232, 93, 4), new Color(37, 99, 235), new Color(22, 163, 74), new Color(147, 51, 234),
        new Color(219, 39, 119), new Color(13, 148, 136), new Color(202, 138, 4), new Color(220, 38, 38)};
    private static final String LETRAS_FUNCOES = "fghpqrsuvw";

    static Color corFuncao(int i) { return CORES_FUNCOES[i % CORES_FUNCOES.length]; }

    // f, g, h, p, q, r, s, u, v, w e depois f₁, g₁, ...
    static String nomeFuncao(int i) {
        String base = String.valueOf(LETRAS_FUNCOES.charAt(i % LETRAS_FUNCOES.length()));
        int volta = i / LETRAS_FUNCOES.length();
        if (volta == 0) return base;
        StringBuilder b = new StringBuilder(base);
        for (char c : String.valueOf(volta).toCharArray()) b.append((char) ('₀' + (c - '0')));
        return b.toString();
    }

    // ---------- equações ----------
    private final JTextField[] camposEquacao = new JTextField[3];
    private JButton btnResolver;
    private JPanel painelSolucoes;

    // ---------- tabela de valores (nas funções) ----------
    private final CardLayout cartoesFuncoes = new CardLayout();
    private JPanel vistasFuncoes;
    private Botao btnVerExpressoes, btnVerGrafico, btnVerTabela;
    private int vistaFuncoes = 0;                                   // 0 = expressões, 1 = gráfico, 2 = tabela
    private boolean vendoTabela = false;
    private JTable tabelaValores;
    private JScrollPane scrollValores;
    private ModeloValores modeloValores;
    private final ArrayList<Double> xsTabela = new ArrayList<>();
    private int funcaoTabela = 0;                                   // função mostrada na tabela (0 = f, 1 = g, ...)
    private final ArrayList<Botao> botoesFuncaoTabela = new ArrayList<>();
    private JPanel escolhaFuncaoTabela;

    // ---------- listas e gráficos de dados (como a TI-84: L1…L6 e Plot1…Plot3) ----------
    static final int N_LISTAS = 6, N_PLOTS = 3;
    private final ArrayList<ArrayList<Double>> listas = new ArrayList<>();
    private JTable tabelaListas;
    private int alvoPreencher = -1;                 // linha até onde se está a arrastar o quadradinho
    private JScrollPane scrollListas;
    private ModeloListas modeloListas;
    private Botao btnVerListas;
    private String idiomaCalc = "EN";
    // cada gráfico de dados: ligado, lista do x, lista do y, ligado por linhas
    private final boolean[] plotLigado = {true, false, false};
    private final int[] plotX = {0, 0, 2};
    private final int[] plotY = {1, 2, 3};
    // tipo de cada plot: 0 pontos, 1 linha, 2 histograma, 3 diagrama de extremos e quartis (caixa)
    private final int[] plotTipo = {0, 0, 0};
    private final int[] plotFreq = {-1, -1, -1};    // lista das frequências do histograma/caixa (-1 = todas 1)
    private final Botao[][] botoesPlot = new Botao[N_PLOTS][5];     // Plot n, X, Y, tipo, regressão
    // regressão de cada plot: 0 = nenhuma, 1 = linear, 2 = quadrática, 3 = cúbica, 4 = exponencial, 5 = logarítmica, 6 = potência
    private final int[] plotReg = {0, 0, 0};
    private final double[][] coefReg = new double[N_PLOTS][];
    // plot ligado a uma função (veio da Tabela): ao mudar os pontos, a função é reescrita com a regressão
    private final int[] plotFuncao = {-1, -1, -1};
    private final double[][] coefLigado = new double[N_PLOTS][];
    private boolean aEscreverFuncao;
    private Botao btnParaListas;        // coeficientes (null se não deu para calcular)
    private final double[] r2Reg = new double[N_PLOTS];
    private final double[] rReg = new double[N_PLOTS];               // coeficiente de correlação (só na linear)
    private final JLabel[] lblReg = new JLabel[N_PLOTS];
    private JLabel lblEstatLista;
    private JPanel linhaEquacoes;
    static final String[] MODELOS_REG = {"Reg", "y = ax + b", "y = ax² + bx + c", "y = ax³ + bx² + cx + d",
            "y = a·eᵇˣ", "y = a + b·ln x", "y = a·xᵇ", "y = ax",
            "y = ax⁴ + bx³ + cx² + dx + e", "y = a·bˣ", "y = a·sin(bx + c) + d", "y = c / (1 + a·e⁻ᵇˣ)"};
    // ordem no menu: nenhuma, linear, afim, quadrática, cúbica, quártica, exponenciais, logarítmica, potência,
    // sinusoidal, logística (como a NumWorks / TI-84)
    static final int[] ORDEM_REG = {0, 7, 1, 2, 3, 8, 4, 9, 5, 6, 10, 11};

    // nome de cada modelo (índices de MODELOS_REG; o 0 não tem nome)
    private String nomeModelo(int m) {
        String[] n = switch (idiomaCalc) {
            case "EN" -> new String[]{"Linear", "Quadratic", "Cubic", "Exponential", "Logarithmic", "Power", "Proportional", "Quartic", "Exponential", "Sinusoidal", "Logistic"};
            case "ES" -> new String[]{"Afín", "Cuadrática", "Cúbica", "Exponencial", "Logarítmica", "Potencial", "Lineal", "Cuártica", "Exponencial", "Sinusoidal", "Logística"};
            case "FR" -> new String[]{"Affine", "Quadratique", "Cubique", "Exponentielle", "Logarithmique", "Puissance", "Linéaire", "Quartique", "Exponentielle", "Sinusoïdale", "Logistique"};
            case "DE" -> new String[]{"Linear", "Quadratisch", "Kubisch", "Exponentiell", "Logarithmisch", "Potenz", "Proportional", "Quartisch", "Exponentiell", "Sinusförmig", "Logistisch"};
            case "IT" -> new String[]{"Affine", "Quadratica", "Cubica", "Esponenziale", "Logaritmica", "Potenza", "Lineare", "Quartica", "Esponenziale", "Sinusoidale", "Logistica"};
            case "PL" -> new String[]{"Liniowa", "Kwadratowa", "Sześcienna", "Wykładnicza", "Logarytmiczna", "Potęgowa", "Proporcjonalna", "Czwartego stopnia", "Wykładnicza", "Sinusoidalna", "Logistyczna"};
            case "RU" -> new String[]{"Линейная", "Квадратичная", "Кубическая", "Экспоненциальная", "Логарифмическая", "Степенная", "Пропорциональная", "Четвёртой степени", "Экспоненциальная", "Синусоидальная", "Логистическая"};
            case "CS" -> new String[]{"Lineární", "Kvadratická", "Kubická", "Exponenciální", "Logaritmická", "Mocninná", "Přímá úměrnost", "Kvartická", "Exponenciální", "Sinusová", "Logistická"};
            case "SK" -> new String[]{"Lineárna", "Kvadratická", "Kubická", "Exponenciálna", "Logaritmická", "Mocninová", "Priama úmernosť", "Kvartická", "Exponenciálna", "Sínusová", "Logistická"};
            case "TR" -> new String[]{"Doğrusal", "İkinci derece", "Üçüncü derece", "Üstel", "Logaritmik", "Kuvvet", "Orantılı", "Dördüncü derece", "Üstel", "Sinüzoidal", "Lojistik"};
            case "RO" -> new String[]{"Afină", "Pătratică", "Cubică", "Exponențială", "Logaritmică", "Putere", "Liniară", "Cuartică", "Exponențială", "Sinusoidală", "Logistică"};
            case "HR", "BS" -> new String[]{"Linearna", "Kvadratna", "Kubna", "Eksponencijalna", "Logaritamska", "Potencija", "Proporcionalna", "Kvartna", "Eksponencijalna", "Sinusoidna", "Logistička"};
            case "SL" -> new String[]{"Linearna", "Kvadratna", "Kubična", "Eksponentna", "Logaritemska", "Potenčna", "Premo sorazmerna", "Kvartična", "Eksponentna", "Sinusna", "Logistična"};
            case "LV" -> new String[]{"Lineāra", "Kvadrātiska", "Kubiska", "Eksponenciāla", "Logaritmiska", "Pakāpes", "Proporcionāla", "Ceturtās pakāpes", "Eksponenciāla", "Sinusoidāla", "Loģistiskā"};
            default -> new String[]{"Afim", "Quadrática", "Cúbica", "Exponencial", "Logarítmica", "Potência", "Linear", "Quártica", "Exponencial", "Sinusoidal", "Logística"};
        };
        return m >= 1 && m <= n.length ? n[m - 1] : "";
    }

    static Color corPlot(int i) { return CORES_FUNCOES[(i + 5) % CORES_FUNCOES.length]; }
    static String nomeLista(int i) { return "L" + (i + 1); }

    // ---------- teclado no ecrã ----------
    private final ArrayList<JPanel> teclados = new ArrayList<>();
    private final ArrayList<JButton> botoesTeclado = new ArrayList<>();
    private boolean tecladoVisivel = false;

    // ---------- tabela periódica ----------
    private TabelaPeriodica tabela;

    public UnifildGraph() {
        setOpaque(false);
        setLayout(new BorderLayout());
        paginas.setOpaque(false);
        paginas.add(construirApps(), "apps");
        paginaEmConstrucao = "calc";
        paginas.add(construirCalculo(), "calc");
        paginaEmConstrucao = "func";
        paginas.add(comHistorico(construirFuncoes(), "func"), "func");
        paginaEmConstrucao = "eq";
        paginas.add(comHistorico(construirEquacoes(), "eq"), "eq");
        paginaEmConstrucao = "tab";
        paginas.add(construirTabela(), "tab");
        for (Aplicacao a : new Aplicacao[]{new AppProbabilidades(this), new AppInferencia(this),
                new AppSucessoes(this), new AppJava(this), new AppMatrizes(this), new AppFinancas(this), new AppUnidades(this), new AppDefinicoes(this)}) {
            extras.put(a.id(), a);
            paginaEmConstrucao = a.id();
            JLabel d = new JLabel();
            d.putClientProperty("dica", Boolean.TRUE);
            dicaPorPagina.put(a.id(), d);
            paginas.add(pagina(a.conteudo(), d), a.id());
        }
        add(paginas, BorderLayout.CENTER);
        setIdioma(Textos.idiomaDoSistema());
        aplicarEstilo(est);
        grafico.atualizar();

        // tecla de menu do teclado (ao lado do Alt Gr): abre a caixa de ferramentas (∫ Σ Π d/dx…),
        // como a tecla de ferramentas da NumWorks — no Cálculo, nas Funções e nas Equações
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
            if (e.getKeyCode() != KeyEvent.VK_CONTEXT_MENU) return false;
            if (e.getID() == KeyEvent.KEY_RELEASED) { teclaMenuEmBaixo = false; return false; }
            if (e.getID() != KeyEvent.KEY_PRESSED) return false;
            // tecla presa: o Windows repete o "carregar" — só conta a primeira vez
            if (teclaMenuEmBaixo) return menuFerramentas != null;
            // com o menu aberto, a mesma tecla fecha-o (nunca abre um por cima do outro)
            if (menuFerramentas != null && menuFerramentas.isVisible()) {
                teclaMenuEmBaixo = true;
                menuFerramentas.setVisible(false);
                menuFerramentas = null;
                return true;
            }
            Component f = e.getComponent();
            if (!(f instanceof JTextField) || !isShowing()) return false;
            JTextField c = (JTextField) f;
            boolean daCalculadora = c == entradaCalculo || camposFuncao.contains(c)
                    || java.util.Arrays.asList(camposEquacao).contains(c);
            if (!daCalculadora) return false;
            teclaMenuEmBaixo = true;
            mostrarFerramentas(c, c);
            return true;
        });
    }

    // ===================== CHAMADO PELA JANELA PRINCIPAL =====================
    /** Código do idioma da app (PT, EN, ...): os textos novos das listas ainda não estão na base de dados. */
    /** Muda o idioma da calculadora: PT, EN, ES, FR, DE, IT, PL, CS, SK, RU, LV, HR, BS, RO, SL ou TR. */
    public void setIdioma(String codigo) {
        idiomaCalc = codigo == null ? "EN" : codigo.toUpperCase();
        setTextos(Textos.de(idiomaCalc), "PT".equals(idiomaCalc));
    }

    /** Código do idioma atual. */
    public String getIdioma() { return idiomaCalc; }

    /** Onde guardar o histórico (por omissão fica só em memória). */
    public void setHistorico(Historico h) {
        historico = h == null ? Historico.NENHUM : h;
        boolean ver = historico != Historico.NENHUM;
        for (JButton b : botoesHistorico) b.setVisible(ver);
        if (btnHistCalculos != null) btnHistCalculos.setVisible(ver);
    }

    /**
     * Pasta onde a aplicação Java guarda os scripts (.java). Sem isto, os scripts ficam só em memória.
     * A aplicação Java precisa do JDK (tem o JShell); sem ele mostra um aviso.
     */
    public void setPastaScripts(java.nio.file.Path pasta) {
        Aplicacao a = extras.get("java");
        if (a instanceof AppJava j) j.setPasta(pasta);
    }

    /** A calculadora de contas, para usar sem janela (por exemplo {@code getMotor().calcular("2+2")}). */
    public Calculadora getMotor() { return motor; }

    // 0 = nome do separador, 1 = dica
    // textos das funcionalidades novas (tangente, integral, histograma, caixa), em cada idioma
    private String textoExtra(int i) {
        String[] t = switch (idiomaCalc) {
            case "EN" -> new String[]{"Tangent", "Integral (area under the curve)", "Scatter", "Line", "Histogram", "Box plot", "Frequencies", "class width", "Integration limits"};
            case "ES" -> new String[]{"Tangente", "Integral (área bajo la curva)", "Puntos", "Línea", "Histograma", "Diagrama de caja", "Frecuencias", "amplitud de clase", "Límites de integración"};
            case "FR" -> new String[]{"Tangente", "Intégrale (aire sous la courbe)", "Nuage de points", "Ligne", "Histogramme", "Boîte à moustaches", "Effectifs", "largeur des classes", "Bornes d'intégration"};
            case "DE" -> new String[]{"Tangente", "Integral (Fläche unter der Kurve)", "Punkte", "Linie", "Histogramm", "Boxplot", "Häufigkeiten", "Klassenbreite", "Integrationsgrenzen"};
            case "IT" -> new String[]{"Tangente", "Integrale (area sotto la curva)", "Punti", "Linea", "Istogramma", "Box plot", "Frequenze", "ampiezza delle classi", "Estremi di integrazione"};
            case "PL" -> new String[]{"Styczna", "Całka (pole pod wykresem)", "Punkty", "Linia", "Histogram", "Wykres pudełkowy", "Częstości", "szerokość klasy", "Granice całkowania"};
            case "RU" -> new String[]{"Касательная", "Интеграл (площадь под кривой)", "Точки", "Линия", "Гистограмма", "Ящик с усами", "Частоты", "ширина интервала", "Пределы интегрирования"};
            case "CS" -> new String[]{"Tečna", "Integrál (plocha pod křivkou)", "Body", "Čára", "Histogram", "Krabicový graf", "Četnosti", "šířka třídy", "Meze integrace"};
            case "SK" -> new String[]{"Dotyčnica", "Integrál (plocha pod krivkou)", "Body", "Čiara", "Histogram", "Krabicový graf", "Početnosti", "šírka triedy", "Hranice integrácie"};
            case "TR" -> new String[]{"Teğet", "İntegral (eğri altındaki alan)", "Noktalar", "Çizgi", "Histogram", "Kutu grafiği", "Frekanslar", "sınıf genişliği", "İntegral sınırları"};
            case "RO" -> new String[]{"Tangentă", "Integrală (aria de sub curbă)", "Puncte", "Linie", "Histogramă", "Diagramă cutie", "Frecvențe", "lățimea clasei", "Limitele de integrare"};
            case "HR", "BS" -> new String[]{"Tangenta", "Integral (površina ispod krivulje)", "Točke", "Linija", "Histogram", "Kutijasti dijagram", "Frekvencije", "širina razreda", "Granice integracije"};
            case "SL" -> new String[]{"Tangenta", "Integral (ploščina pod krivuljo)", "Točke", "Črta", "Histogram", "Okvir z ročaji", "Frekvence", "širina razreda", "Meje integracije"};
            case "LV" -> new String[]{"Pieskare", "Integrālis (laukums zem līknes)", "Punkti", "Līnija", "Histogramma", "Kastes diagramma", "Biežumi", "klases platums", "Integrēšanas robežas"};
            default -> new String[]{"Tangente", "Integral (área sob a curva)", "Pontos", "Linha", "Histograma", "Diagrama de extremos e quartis", "Frequências", "amplitude das classes", "Limites de integração"};
        };
        return t[i];
    }

    private String textoListas(int i) {
        String[] t = switch (idiomaCalc) {
            case "EN" -> new String[]{"Lists", "Type a value and press Enter · drag the small square to continue the values · Delete erases", "Search…", "No results", "Send x and f(x) to the lists; add points there and the function adjusts itself", "Which lists? (their values are replaced)"};
            case "ES" -> new String[]{"Listas", "Escribe un valor y pulsa Enter · arrastra el cuadradito para continuar los valores · Supr borra", "Buscar…", "Sin resultados", "Pasa x y f(x) a las listas; al añadir puntos allí, la función se ajusta sola", "¿Qué listas usar? (se sustituyen sus valores)"};
            case "FR" -> new String[]{"Listes", "Tapez une valeur puis Entrée · glissez le petit carré pour continuer les valeurs · Suppr efface", "Rechercher…", "Aucun résultat", "Envoie x et f(x) vers les listes ; en y ajoutant des points, la fonction s'ajuste toute seule", "Quelles listes ? (leurs valeurs sont remplacées)"};
            case "DE" -> new String[]{"Listen", "Wert eingeben und Enter drücken · kleines Quadrat ziehen setzt die Werte fort · Entf löscht", "Suchen…", "Keine Treffer", "Überträgt x und f(x) in die Listen; neue Punkte dort passen die Funktion automatisch an", "Welche Listen? (ihre Werte werden ersetzt)"};
            case "IT" -> new String[]{"Liste", "Scrivi un valore e premi Invio · trascina il quadratino per continuare i valori · Canc cancella", "Cerca…", "Nessun risultato", "Passa x e f(x) alle liste; aggiungendo punti lì, la funzione si adatta da sola", "Quali liste? (i valori vengono sostituiti)"};
            case "PL" -> new String[]{"Listy", "Wpisz wartość i naciśnij Enter · przeciągnij kwadracik, aby kontynuować wartości · Delete usuwa", "Szukaj…", "Brak wyników", "Przenosi x i f(x) do list; po dodaniu tam punktów funkcja sama się dopasuje", "Które listy? (ich wartości zostaną zastąpione)"};
            case "RU" -> new String[]{"Списки", "Введите значение и нажмите Enter · потяните квадратик, чтобы продолжить значения · Delete удаляет", "Поиск…", "Ничего не найдено", "Переносит x и f(x) в списки; при добавлении точек функция подстраивается сама", "Какие списки? (их значения будут заменены)"};
            case "CS" -> new String[]{"Seznamy", "Napište hodnotu a stiskněte Enter · tažením čtverečku pokračujete v hodnotách · Delete maže", "Hledat…", "Žádné výsledky", "Přenese x a f(x) do seznamů; po přidání bodů se funkce sama upraví", "Které seznamy? (jejich hodnoty se nahradí)"};
            case "SK" -> new String[]{"Zoznamy", "Napíšte hodnotu a stlačte Enter · ťahaním štvorčeka pokračujete v hodnotách · Delete maže", "Hľadať…", "Žiadne výsledky", "Prenesie x a f(x) do zoznamov; po pridaní bodov sa funkcia sama upraví", "Ktoré zoznamy? (ich hodnoty sa nahradia)"};
            case "TR" -> new String[]{"Listeler", "Bir değer yazıp Enter'a basın · değerleri sürdürmek için küçük kareyi sürükleyin · Delete siler", "Ara…", "Sonuç yok", "x ve f(x) değerlerini listelere aktarır; oraya nokta eklenince fonksiyon kendini ayarlar", "Hangi listeler? (değerleri değiştirilir)"};
            case "RO" -> new String[]{"Liste", "Scrieți o valoare și apăsați Enter · trageți pătrățelul pentru a continua valorile · Delete șterge", "Căutare…", "Niciun rezultat", "Trimite x și f(x) în liste; adăugând puncte acolo, funcția se ajustează singură", "Ce liste? (valorile lor sunt înlocuite)"};
            case "HR", "BS" -> new String[]{"Liste", "Upišite vrijednost i pritisnite Enter · povucite kvadratić za nastavak vrijednosti · Delete briše", "Pretraži…", "Nema rezultata", "Prenosi x i f(x) u liste; dodavanjem točaka funkcija se sama prilagođava", "Koje liste? (njihove vrijednosti se zamjenjuju)"};
            case "SL" -> new String[]{"Seznami", "Vpišite vrednost in pritisnite Enter · povlecite kvadratek za nadaljevanje vrednosti · Delete briše", "Iskanje…", "Ni zadetkov", "Prenese x in f(x) v sezname; ko tam dodate točke, se funkcija sama prilagodi", "Kateri seznami? (njihove vrednosti se zamenjajo)"};
            case "LV" -> new String[]{"Saraksti", "Ierakstiet vērtību un nospiediet Enter · velciet kvadrātiņu, lai turpinātu vērtības · Delete dzēš", "Meklēt…", "Nav rezultātu", "Pārnes x un f(x) uz sarakstiem; pievienojot punktus, funkcija pielāgojas pati", "Kurus sarakstus? (to vērtības tiks aizstātas)"};
            default -> new String[]{"Listas", "Escreve um valor e carrega Enter · arrasta o quadradinho para continuar os valores · Delete apaga", "Pesquisar…", "Sem resultados", "Passa x e f(x) para as listas; ao juntar pontos lá, a função ajusta-se sozinha", "Que listas usar? (os valores são substituídos)"};
        };
        return t[i];
    }

    void setTextos(Map<String, String> textos, boolean portugues) {
        this.t = textos;
        lblTituloApps.setText(textos.get("apps"));
        String[] nomes = nomesApps(textos);
        for (int i = 0; i < icones.length; i++) icones[i].nome = nomes[i];
        for (int i = 0; i < IDS_APPS.length; i++) {
            JLabel tl = tituloPorPagina.get(IDS_APPS[i]);
            if (tl != null) tl.setText(nomes[i]);
        }
        for (java.util.Map.Entry<String, JLabel> d : dicaPorPagina.entrySet()) d.getValue().setText(textos.getOrDefault(d.getKey() + "Hint", ""));
        for (Aplicacao a : extras.values()) a.setTextos(textos, idiomaCalc);
        for (JButton b : botoesVoltar) b.setText("‹  " + textos.get("apps"));
        dicas.get(0).setText(textos.get("calcHint"));
        dicas.get(1).setText(textos.get(vendoTabela ? "funcTableHint" : "funcHint"));
        dicas.get(2).setText(textos.get("eqHint"));
        dicas.get(3).setText(textos.get("tabHint"));
        btnLimparContas.setText(textos.get("calcClear"));
        btnHistCalculos.setText(textos.get("calcHistory"));
        for (JButton b : botoesHistorico) b.setText(textos.get("calcHistory"));
        btnResolver.setText(textos.get("eqSolve"));
        for (JButton b : botoesTeclado) b.setText(textos.get("calcKeyboard"));
        btnVerExpressoes.setText(textos.getOrDefault("funcExpr", "Expressões"));
        btnVerGrafico.setText(textos.get("funcGraph"));
        btnVerTabela.setText(textos.get("funcTable"));
        btnVerListas.setText(textoListas(0));
        if (vistaFuncoes == 3) dicas.get(1).setText(textoListas(1));
        btnAdicionarFuncao.setText("+  " + textos.getOrDefault("funcAdd", "Função"));
        String[] calc = {"funcZero", "funcMin", "funcMax", "funcInter"};
        for (int i = 0; i < 4; i++) botoesCalculo[i].setText(textos.get(calc[i]));
        btnIntegral.setText("∫ dx");
        btnIntegral.setToolTipText(textoExtra(1));
        btnTangente.setText(textoExtra(0));
        marcarTangente();
        grafico.atualizarBotaoIntersecao();
        atualizarListaContas();
        tabela.setTextos(textos, portugues);
        repaint();
    }

    public void aplicarEstilo(Estilo e) {
        this.est = e;
        aplicarEstiloEm(this);
        for (Aplicacao a : extras.values()) a.estiloMudou();
        grafico.atualizar();                     // repõe o vermelho nas funções com erro
        atualizarPrevisao();
        estiloTabelaValores();
        estiloTabelaListas();
        marcarFuncaoTabela();
        atualizarListaContas();
        repaint();
    }

    // volta ao ecrã das aplicações (ex.: ao sair do conversor)
    public void mostrarApps() {
        paginaAtual = "apps";
        cartoes.show(paginas, "apps");
        aoMostrar();
    }

    // quando se abre a secção da calculadora: põe o foco no sítio certo para o teclado funcionar logo
    public void aoMostrar() {
        SwingUtilities.invokeLater(this::focarPagina);
    }

    // ===================== AJUDANTES DE ESTILO =====================
    void aplicarEstiloEm(Component c) {
        Font normal = new Font(est.fonte, Font.PLAIN, est.tamanho);
        Font negrito = new Font(est.fonte, Font.BOLD, est.tamanho);
        if (c instanceof Campo) {
            Campo f = (Campo) c;
            f.setBackground(est.campo);
            f.setForeground(est.texto);
            f.setCaretColor(est.texto);
            f.setSelectionColor(est.destaque);
            f.setSelectedTextColor(est.destaqueTexto);
            f.borda = est.campoBorda;
            f.foco = est.destaque;
            f.setFont(new Font(est.fonte, Font.PLAIN, est.tamanho + 2));
        } else if (c instanceof Botao) {
            Botao b = (Botao) c;
            b.setCursor(Cursor.getPredefinedCursor(b.isEnabled() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            Object tipo = b.getClientProperty("tecla");
            if ("numero".equals(tipo)) {
                b.setBackground(misturar(est.campo, est.texto, 0.10f));
                b.setForeground(est.texto);
            } else if ("ativo".equals(tipo)) {
                b.setBackground(est.destaque);
                b.setForeground(est.destaqueTexto);
            } else if (b.secundario) {
                b.setBackground(est.campo);
                b.setForeground(est.texto);
            } else {
                b.setBackground(est.destaque);
                b.setForeground(est.destaqueTexto);
            }
            b.setFont(b.getClientProperty("tecla") != null && !"ativo".equals(b.getClientProperty("tecla"))
                    ? new Font(est.fonte, Font.PLAIN, est.tamanho) : negrito);
            // símbolos que a letra escolhida não tem (ex.: ⌫ ou ∛ na Segoe UI): usa a letra do Java, que os tem
            if (b.getText() != null && b.getFont().canDisplayUpTo(b.getText()) != -1) {
                b.setFont(new Font(Font.DIALOG, b.getFont().getStyle(), b.getFont().getSize()));
            }
        } else if (c instanceof JLabel) {
            JLabel l = (JLabel) c;
            if (Boolean.TRUE.equals(l.getClientProperty("dica"))) {
                l.setForeground(misturar(est.texto, est.fundo, 0.4f));
                l.setFont(new Font(est.fonte, Font.PLAIN, Math.max(12, est.tamanho - 3)));
            } else if (Boolean.TRUE.equals(l.getClientProperty("titulo"))) {
                l.setForeground(est.texto);
                l.setFont(new Font(est.fonte, Font.BOLD, est.tamanho + 4));
                if (Boolean.TRUE.equals(l.getClientProperty("sublinhado"))) {
                    // traço da cor de destaque por baixo do nome (como um separador ativo)
                    l.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createEmptyBorder(4, 2, 0, 2),
                            BorderFactory.createMatteBorder(0, 0, 3, 0, est.destaque)));
                }
            } else if (Boolean.TRUE.equals(l.getClientProperty("resultado"))) {
                l.setForeground(est.resultado);
                l.setFont(new Font(est.fonte, Font.BOLD, est.tamanho + 2));
            } else if (l.getClientProperty("corFuncao") == null) {
                l.setForeground(est.texto);
                l.setFont(normal);
            } else {
                l.setFont(negrito);
            }
        } else if (c instanceof JScrollPane && Boolean.TRUE.equals(((JScrollPane) c).getClientProperty("semBorda"))) {
            // lista das funções: transparente, sem moldura
        } else if (c instanceof JScrollPane) {
            JScrollPane s = (JScrollPane) c;
            s.getViewport().setBackground(est.cartao);
            s.setBackground(est.cartao);
            s.setBorder(BorderFactory.createLineBorder(est.borda));
        }
        if (c instanceof Container) {
            for (Component filho : ((Container) c).getComponents()) aplicarEstiloEm(filho);
        }
    }

    static Color misturar(Color a, Color b, float p) {
        return new Color(
                Math.round(a.getRed() * (1 - p) + b.getRed() * p),
                Math.round(a.getGreen() * (1 - p) + b.getGreen() * p),
                Math.round(a.getBlue() * (1 - p) + b.getBlue() * p));
    }

    // caixa de texto de cantos redondos
    static class Campo extends JTextField {
        Color borda = Color.GRAY, foco = Color.BLUE;

        Campo() {
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fill(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 12, 12));
            boolean f = isFocusOwner();
            g2.setColor(f ? foco : borda);
            g2.setStroke(new BasicStroke(f ? 2f : 1f));
            g2.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, 12, 12));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // botão de cantos redondos
    static class Botao extends JButton {
        final boolean secundario;

        Botao(boolean secundario) {
            this.secundario = secundario;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = getBackground();
            if (!isEnabled()) c = new Color(c.getRed(), c.getGreen(), c.getBlue(), 110);     // desligado: mais apagado
            else if (getModel().isPressed()) c = misturar(c, Color.BLACK, 0.2f);
            else if (getModel().isRollover()) c = misturar(c, Color.WHITE, 0.15f);
            g2.setColor(c);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // triângulo de aviso (laranja) desenhado à mão
    static class IconeAviso implements Icon {
        @Override public int getIconWidth() { return 34; }
        @Override public int getIconHeight() { return 30; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            java.awt.geom.Path2D.Float tri = new java.awt.geom.Path2D.Float();
            tri.moveTo(17, 2); tri.lineTo(32, 28); tri.lineTo(2, 28); tri.closePath();
            g2.setColor(new Color(245, 158, 11));
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.fill(tri);
            g2.draw(tri);
            g2.setColor(new Color(30, 30, 34));
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(17, 10, 17, 19);
            g2.fillOval(15, 22, 4, 4);
            g2.dispose();
        }
    }

    // cruz (apagar) desenhada à mão, na cor do texto do botão
    static class IconeCruz implements Icon {
        @Override public int getIconWidth() { return 12; }
        @Override public int getIconHeight() { return 12; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c.getForeground());
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 1, y + 1, x + 11, y + 11);
            g2.drawLine(x + 11, y + 1, x + 1, y + 11);
            g2.dispose();
        }
    }

    // ícone de teclado desenhado à mão, na cor do texto do botão
    static class IconeTeclado implements Icon {
        @Override public int getIconWidth() { return 20; }
        @Override public int getIconHeight() { return 14; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c.getForeground());
            g2.setStroke(new BasicStroke(1.4f));
            g2.draw(new RoundRectangle2D.Float(x + 0.7f, y + 0.7f, 18.6f, 12.6f, 4, 4));
            for (int fila = 0; fila < 2; fila++) {
                for (int col = 0; col < 5; col++) {
                    g2.fill(new Rectangle2D.Float(x + 3.2f + col * 3, y + 3.2f + fila * 3, 1.8f, 1.8f));
                }
            }
            g2.fill(new Rectangle2D.Float(x + 6, y + 9.2f, 8, 1.8f));      // barra de espaços
            g2.dispose();
        }
    }

    // ícones das teclas ⌫ (apagar), ◀ e ▶ (mover o cursor), na cor do texto da tecla
    static class IconeTecla implements Icon {
        final char tipo;
        IconeTecla(char tipo) { this.tipo = tipo; }
        @Override public int getIconWidth() { return tipo == '⌫' ? 22 : tipo == 'F' ? 14 : 12; }
        @Override public int getIconHeight() { return tipo == 'F' ? 20 : 14; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c.getForeground());
            if (tipo == 'F') {
                // fração: duas caixinhas, uma em cima da outra, com o traço no meio
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new Rectangle2D.Float(x + 3, y + 1, 8, 6.5f));
                g2.draw(new Rectangle2D.Float(x + 3, y + 12.5f, 8, 6.5f));
                g2.setStroke(new BasicStroke(1.6f));
                g2.draw(new Line2D.Float(x + 0.5f, y + 10, x + 13.5f, y + 10));
            } else if (tipo == '⌫') {
                Path2D p = new Path2D.Float();
                p.moveTo(x + 6, y + 1);
                p.lineTo(x + 20, y + 1);
                p.lineTo(x + 20, y + 13);
                p.lineTo(x + 6, y + 13);
                p.lineTo(x + 1, y + 7);
                p.closePath();
                g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(p);
                g2.draw(new Line2D.Float(x + 10, y + 4.5f, x + 15, y + 9.5f));
                g2.draw(new Line2D.Float(x + 15, y + 4.5f, x + 10, y + 9.5f));
            } else {
                Path2D p = new Path2D.Float();
                if (tipo == '◀') { p.moveTo(x + 10, y + 1); p.lineTo(x + 10, y + 13); p.lineTo(x + 2, y + 7); }
                else             { p.moveTo(x + 2, y + 1);  p.lineTo(x + 2, y + 13);  p.lineTo(x + 10, y + 7); }
                p.closePath();
                g2.fill(p);
            }
            g2.dispose();
        }
    }

    private JLabel dica() {
        JLabel l = new JLabel();
        l.putClientProperty("dica", Boolean.TRUE);
        dicas.add(l);
        return l;
    }

    // cabeçalho de cada aplicação: botão para voltar às aplicações + título
    private JPanel cabecalho() {
        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        Botao voltar = new Botao(true);
        voltar.setFocusable(false);
        voltar.addActionListener(e -> mostrar("apps"));
        botoesVoltar.add(voltar);
        JLabel titulo = new JLabel();
        titulo.putClientProperty("titulo", Boolean.TRUE);
        titulo.putClientProperty("sublinhado", Boolean.TRUE);       // o nome da app aberta fica sublinhado
        titulosApps.add(titulo);
        tituloPorPagina.put(paginaEmConstrucao, titulo);
        // dentro de um painel próprio, para o sublinhado ter só a largura do nome
        JPanel caixaTitulo = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        caixaTitulo.setOpaque(false);
        caixaTitulo.add(titulo);
        p.add(voltar, BorderLayout.WEST);
        p.add(caixaTitulo, BorderLayout.CENTER);
        return p;
    }

    // página base: cabeçalho em cima, conteúdo ao centro; Esc volta às aplicações
    private JPanel pagina(JComponent conteudo, JComponent rodape) {
        return pagina(conteudo, rodape, null);
    }

    // com teclado: o botão "⌨ Teclado" no cabeçalho mostra/esconde o teclado por baixo do conteúdo
    private JPanel pagina(JComponent conteudo, JComponent rodape, JPanel teclado) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JPanel cab = cabecalho();
        p.add(cab, BorderLayout.NORTH);
        p.add(conteudo, BorderLayout.CENTER);
        if (teclado != null) {
            Botao b = new Botao(true);
            b.setFocusable(false);
            b.setIcon(new IconeTeclado());          // desenhado: o símbolo ⌨ não existe na Segoe UI
            b.setIconTextGap(8);
            b.addActionListener(e -> mostrarTeclado(!tecladoVisivel));
            botoesTeclado.add(b);
            cab.add(b, BorderLayout.EAST);
            teclado.setVisible(tecladoVisivel);
            teclados.add(teclado);
            JPanel sul = new JPanel(new BorderLayout(0, 10));
            sul.setOpaque(false);
            sul.add(teclado, BorderLayout.NORTH);
            if (rodape != null) sul.add(rodape, BorderLayout.CENTER);
            rodape = sul;
        }
        if (rodape != null) p.add(rodape, BorderLayout.SOUTH);
        p.registerKeyboardAction(e -> mostrar("apps"), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        return p;
    }

    private void mostrar(String id) {
        // ao sair das Funções ou do Xénon guarda o que lá estava (se mudou desde a última vez)
        if ("func".equals(paginaAtual) && !"func".equals(id)) guardarFuncoes();
        paginaAtual = id;
        cartoes.show(paginas, id);
        focarPagina();
    }

    private void focarPagina() {
        switch (paginaAtual) {
            case "calc": entradaCalculo.requestFocusInWindow(); break;
            case "func":
                if (vistaFuncoes == 0) (ultimoCampoFuncao[0] != null ? ultimoCampoFuncao[0] : camposFuncao.get(0)).requestFocusInWindow();
                else if (vistaFuncoes == 1) grafico.requestFocusInWindow();
                else selecionarLinhaEmBranco();
                break;
            case "eq":   camposEquacao[0].requestFocusInWindow(); break;
            case "tab":  tabela.requestFocusInWindow(); break;
            case "apps": icones[iconeSelecionado].requestFocusInWindow(); break;
            default: {
                Aplicacao a = extras.get(paginaAtual);
                if (a != null) a.focar(); else icones[iconeSelecionado].requestFocusInWindow();
            }
        }
    }

    // ===================== ECRÃ DAS APLICAÇÕES =====================
    private JPanel construirApps() {
        JPanel p = new JPanel(new BorderLayout(0, 18));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(22, 30, 22, 30));

        lblTituloApps = new JLabel("", SwingConstants.CENTER);
        lblTituloApps.putClientProperty("titulo", Boolean.TRUE);
        p.add(lblTituloApps, BorderLayout.NORTH);

        // as aplicações em filas de 5; se a janela for baixa, desliza (como na NumWorks)
        final int colunas = 5;
        class Grelha extends JPanel implements Scrollable {
            Grelha() { super(new GridLayout(0, colunas, 18, 18)); }
            public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
            public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 40; }
            public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
            public boolean getScrollableTracksViewportWidth() { return true; }
            public boolean getScrollableTracksViewportHeight() {
                return getParent() != null && getParent().getHeight() > getPreferredSize().height;
            }
        }
        JPanel grelha = new Grelha();
        grelha.setOpaque(false);
        for (int i = 0; i < icones.length; i++) {
            final int n = i;
            icones[i] = new AppIcone(i);
            icones[i].addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { abrirApp(n); }
                @Override public void mouseEntered(MouseEvent e) { selecionarIcone(n); }
            });
            icones[i].addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    int s = iconeSelecionado;
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_LEFT:  if (s % colunas > 0) s--; break;
                        case KeyEvent.VK_RIGHT: if (s % colunas < colunas - 1 && s + 1 < icones.length) s++; break;
                        case KeyEvent.VK_UP:    if (s >= colunas) s -= colunas; break;
                        case KeyEvent.VK_DOWN:  s = Math.min(s + colunas, icones.length - 1); break;
                        case KeyEvent.VK_ENTER:
                        case KeyEvent.VK_SPACE: abrirApp(iconeSelecionado); return;
                        default: return;
                    }
                    selecionarIcone(s);
                }
            });
            icones[i].setPreferredSize(new Dimension(150, 150));
            grelha.add(icones[i]);
        }
        JScrollPane sc = new JScrollPane(grelha, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sc.putClientProperty("semBorda", Boolean.TRUE);
        sc.setOpaque(false);
        sc.getViewport().setOpaque(false);
        sc.setBorder(BorderFactory.createEmptyBorder());
        sc.getVerticalScrollBar().setUnitIncrement(40);
        sc.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        sc.getVerticalScrollBar().setOpaque(false);
        p.add(sc, BorderLayout.CENTER);
        return p;
    }

    private String[] nomesApps(Map<String, String> textos) {
        String[] r = new String[IDS_APPS.length];
        for (int i = 0; i < r.length; i++) r[i] = textos.getOrDefault(CHAVES_APPS[i], CHAVES_APPS[i]);
        return r;
    }

    private void abrirApp(int n) {
        String id = IDS_APPS[n];
        JLabel tf = tituloPorPagina.get("func");
        if (id.equals("stat") || id.equals("reg")) {
            // a Estatística e a Regressão usam as listas das Funções (L1…L6, Plot1…Plot3)
            tf.setText(icones[n].nome);
            mostrar("func");
            mostrarVistaFuncoes(id.equals("stat") ? 3 : 1);
            return;
        }
        if (id.equals("func")) tf.setText(icones[n].nome);
        mostrar(id);
    }

    private void selecionarIcone(int n) {
        iconeSelecionado = n;
        icones[n].requestFocusInWindow();
        icones[n].scrollRectToVisible(new Rectangle(0, 0, icones[n].getWidth(), icones[n].getHeight()));
        for (AppIcone a : icones) a.repaint();
    }

    // "botão" de cada aplicação, com um ícone desenhado à mão
    private class AppIcone extends JComponent {
        final int tipo;
        String nome = "";

        AppIcone(int tipo) {
            this.tipo = tipo;
            setFocusable(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            boolean sel = tipo == iconeSelecionado;

            g2.setColor(est.cartao);
            g2.fill(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 22, 22));
            g2.setColor(sel ? est.destaque : est.borda);
            g2.setStroke(new BasicStroke(sel ? 3f : 1f));
            g2.draw(new RoundRectangle2D.Float(1.5f, 1.5f, w - 3, h - 3, 22, 22));

            // ícone
            int lado = Math.min(w, h) / 2;
            int ix = (w - lado) / 2, iy = Math.max(10, (h - lado) / 2 - est.tamanho);
            desenharIcone(g2, ix, iy, lado);

            // nome: se não couber numa linha parte-se em duas (ex.: "Периодическая таблица"),
            // e se mesmo assim não couber a letra encolhe
            g2.setColor(sel ? est.destaque : est.texto);
            int margem = 16;
            String[] linhas = {nome};
            Font fonte = new Font(est.fonte, Font.BOLD, est.tamanho + 1);
            FontMetrics fm = g2.getFontMetrics(fonte);
            if (fm.stringWidth(nome) > w - margem && nome.contains(" ")) {
                int meio = nome.length() / 2, corte = -1;
                for (int d = 0; d < nome.length() && corte < 0; d++) {
                    if (meio - d >= 0 && nome.charAt(meio - d) == ' ') corte = meio - d;
                    else if (meio + d < nome.length() && nome.charAt(meio + d) == ' ') corte = meio + d;
                }
                linhas = new String[]{nome.substring(0, corte), nome.substring(corte + 1)};
            }
            int maior = 0;
            for (String l : linhas) maior = Math.max(maior, fm.stringWidth(l));
            while (maior > w - margem && fonte.getSize() > 9) {
                fonte = fonte.deriveFont((float) fonte.getSize() - 1);
                fm = g2.getFontMetrics(fonte);
                maior = 0;
                for (String l : linhas) maior = Math.max(maior, fm.stringWidth(l));
            }
            g2.setFont(fonte);
            int yTexto = iy + lado + fm.getAscent() + 10;
            for (String l : linhas) {
                g2.drawString(l, (w - fm.stringWidth(l)) / 2, yTexto);
                yTexto += fm.getHeight();
            }
            g2.dispose();
        }

        private void desenharIcone(Graphics2D g2, int x, int y, int l) {
            Color a = est.destaque, b = est.texto;
            g2.setStroke(new BasicStroke(Math.max(2f, l / 16f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            String idApp = IDS_APPS[tipo];
            Aplicacao extra = extras.get(idApp);
            if (extra != null) { extra.icone(g2, x, y, l, a, b); return; }
            switch (idApp) {
                case "calc": { // cálculo: + − × =
                    g2.setFont(new Font(est.fonte, Font.BOLD, l / 3));
                    FontMetrics fm = g2.getFontMetrics();
                    String[] s = {"+", "−", "×", "="};
                    for (int i = 0; i < 4; i++) {
                        int cx = x + (i % 2) * l / 2 + l / 4, cy = y + (i / 2) * l / 2 + l / 4;
                        g2.setColor(i == 3 ? a : b);
                        g2.drawString(s[i], cx - fm.stringWidth(s[i]) / 2, cy + fm.getAscent() / 2 - 2);
                    }
                    break;
                }
                case "func": { // funções: eixos e uma curva
                    g2.setColor(b);
                    g2.drawLine(x + l / 8, y + l * 7 / 8, x + l * 7 / 8, y + l * 7 / 8);
                    g2.drawLine(x + l / 8, y + l / 8, x + l / 8, y + l * 7 / 8);
                    g2.setColor(a);
                    Path2D c = new Path2D.Float();
                    c.moveTo(x + l / 8.0, y + l * 0.8);
                    c.curveTo(x + l * 0.45, y + l * 0.8, x + l * 0.5, y + l * 0.2, x + l * 0.88, y + l * 0.18);
                    g2.draw(c);
                    break;
                }
                case "eq": { // equações: x = ?
                    g2.setColor(b);
                    g2.setFont(new Font(est.fonte, Font.BOLD | Font.ITALIC, l / 2));
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString("x", x + l / 10, y + l / 2 + fm.getAscent() / 3);
                    g2.setColor(a);
                    g2.setFont(new Font(est.fonte, Font.BOLD, l / 2));
                    g2.drawString("=?", x + l / 10 + fm.stringWidth("x") + 4, y + l / 2 + fm.getAscent() / 3);
                    break;
                }
                case "stat": { // estatística: barras de um histograma
                    int[] alt = {3, 6, 9, 7, 4};
                    float lb = l / 6f;
                    for (int i = 0; i < 5; i++) {
                        float hb = l * 0.85f * alt[i] / 9f;
                        g2.setColor(i == 2 ? a : misturar(b, est.cartao, 0.25f));
                        g2.fill(new RoundRectangle2D.Float(x + l * 0.06f + i * (lb + l * 0.03f), y + l * 0.92f - hb, lb, hb, 4, 4));
                    }
                    break;
                }
                case "reg": { // regressão: pontos e a reta
                    g2.setColor(b);
                    double[][] pt = {{0.12, 0.78}, {0.3, 0.7}, {0.42, 0.5}, {0.6, 0.46}, {0.75, 0.28}, {0.88, 0.2}};
                    for (double[] q : pt) g2.fill(new java.awt.geom.Ellipse2D.Double(x + q[0] * l - l / 22.0, y + q[1] * l - l / 22.0, l / 11.0, l / 11.0));
                    g2.setColor(a);
                    g2.drawLine(x + l / 20, y + l * 17 / 20, x + l * 19 / 20, y + l * 3 / 20);
                    break;
                }
                default: { // tabela periódica: blocos
                    int c = l / 6;
                    int[][] blocos = {{0, 0}, {5, 0}, {0, 1}, {1, 1}, {3, 1}, {4, 1}, {5, 1}, {0, 2}, {1, 2}, {2, 2}, {3, 2}, {4, 2}, {5, 2}};
                    for (int[] bl : blocos) {
                        g2.setColor(bl[0] == 5 ? a : bl[0] >= 3 ? misturar(a, b, 0.5f) : b);
                        g2.fill(new RoundRectangle2D.Float(x + bl[0] * c + 1, y + l / 5f + bl[1] * c + 1, c - 3, c - 3, 4, 4));
                    }
                    g2.setColor(misturar(b, est.cartao, 0.4f));
                    for (int i = 0; i < 4; i++) {
                        g2.fill(new RoundRectangle2D.Float(x + (1 + i) * c + 1, y + l / 5f + 3.4f * c, c - 3, c - 3, 4, 4));
                    }
                }
            }
        }
    }

    // ===================== CÁLCULO =====================
    // ===================== TECLADO NO ECRÃ =====================
    // como o teclado da NumWorks: funções à esquerda, números à direita. Escreve no campo onde
    // se estava a escrever; com texto selecionado, "sin" fica à volta dele: sin(texto).
    // cada tecla: {o que aparece, o que escreve}; as especiais começam por "#"
    private static final String[][] TECLAS_FUNCOES = {
        {"sin", "sin("}, {"cos", "cos("}, {"tan", "tan("}, {"ln", "ln("}, {"log", "log("}, {"eˣ", "e^("},
        {"sin⁻¹", "asin("}, {"cos⁻¹", "acos("}, {"tan⁻¹", "atan("}, {"√", "√("}, {"x²", "²"}, {"xʸ", "^"},
        {"π", "π"}, {"e", "e"}, {"(", "("}, {")", ")"}, {"▭/▭", "#fracao"}, {"|x|", "abs("}
    };
    private static final String[][] TECLAS_NUMEROS = {
        {"7", "7"}, {"8", "8"}, {"9", "9"}, {"⌫", "#apagar"}, {"C", "#limpar"},
        {"4", "4"}, {"5", "5"}, {"6", "6"}, {"×", "*"}, {"÷", "/"},
        {"1", "1"}, {"2", "2"}, {"3", "3"}, {"+", "+"}, {"−", "-"},
        {"0", "0"}, {".", "."}, {"×10ˣ", "*10^"}, {"ans", "ans"}, {"EXE", "#exe"}
    };

    // ultimaFila: 6 teclas próprias de cada aplicação (ex.: x, y, z, =)
    private JPanel criarTeclado(JTextField[] alvos, String[][] ultimaFila, Runnable exe) {
        final JTextField[] ultimo = {alvos[0]};
        for (JTextField c : alvos) {
            c.addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { ultimo[0] = c; }
            });
        }
        return criarTecladoPara(ultimo, ultimaFila, exe);
    }

    // versão em que quem chama guarda o campo de destino (as funções têm campos que vão aparecendo)
    private JPanel criarTecladoPara(final JTextField[] ultimo, String[][] ultimaFila, Runnable exe) {
        JPanel funcoes = new JPanel(new GridLayout(4, 6, 5, 5));
        funcoes.setOpaque(false);
        for (String[] t : TECLAS_FUNCOES) funcoes.add(tecla(t, "funcao", ultimo, exe));
        for (String[] t : ultimaFila) funcoes.add(tecla(t, "funcao", ultimo, exe));

        JPanel numeros = new JPanel(new GridLayout(4, 5, 5, 5));
        numeros.setOpaque(false);
        for (String[] t : TECLAS_NUMEROS) numeros.add(tecla(t, "#exe".equals(t[1]) ? "ativo" : "numero", ultimo, exe));

        JPanel p = new JPanel(new GridLayout(1, 2, 14, 0));
        p.setOpaque(false);
        p.add(funcoes);
        p.add(numeros);
        return p;
    }

    private Botao tecla(String[] t, String tipo, JTextField[] ultimo, Runnable exe) {
        Botao b = new Botao(true);
        b.putClientProperty("tecla", tipo);
        // ⌫ ◀ ▶ não existem na letra do Windows: são desenhados
        if (t[0].equals("⌫") || t[0].equals("◀") || t[0].equals("▶")) b.setIcon(new IconeTecla(t[0].charAt(0)));
        else if (t[0].equals("▭/▭")) b.setIcon(new IconeTecla('F'));
        else b.setText(t[0]);
        b.setFocusable(false);
        b.setBorder(BorderFactory.createEmptyBorder(5, 2, 5, 2));
        b.addActionListener(e -> {
            JTextField c = ultimo[0];
            if (c == null) return;
            // tecla com modelo (ex.: d/dx): o "¦" marca onde fica o cursor e onde entra o texto selecionado
            if (t[1].startsWith("#modelo:")) {
                String modelo = t[1].substring(8);
                int marca = modelo.indexOf('¦');
                String sel = c.getSelectedText();
                String meio = sel == null ? "" : sel;
                int ini = c.getSelectionStart();
                c.replaceSelection(modelo.substring(0, marca) + meio + modelo.substring(marca + 1));
                // sem seleção o cursor fica dentro dos ( ); com seleção passa para o fim (ex.: para o valor de x=)
                c.setCaretPosition(meio.isEmpty() ? ini + marca : ini + modelo.length() - 1 + meio.length());
                c.requestFocusInWindow();
                return;
            }
            switch (t[1]) {
                case "#apagar":
                    if (c.getSelectedText() != null) c.replaceSelection("");
                    else if (c.getCaretPosition() > 0) {
                        int pos = c.getCaretPosition();
                        c.setText(c.getText().substring(0, pos - 1) + c.getText().substring(pos));
                        c.setCaretPosition(pos - 1);
                    }
                    break;
                case "#limpar": c.setText(""); break;
                case "#fracao": escreverFracao(c); break;
                case "#esq": c.setCaretPosition(Math.max(0, c.getCaretPosition() - 1)); break;
                case "#dir": c.setCaretPosition(Math.min(c.getText().length(), c.getCaretPosition() + 1)); break;
                case "#exe": c.requestFocusInWindow(); exe.run(); return;
                case "#ferramentas": mostrarFerramentas(b, c); return;
                default:
                    String sel = c.getSelectedText();
                    if (t[1].endsWith("(") && sel != null && !sel.isEmpty()) c.replaceSelection(t[1] + sel + ")");
                    else c.replaceSelection(t[1]);
            }
            c.requestFocusInWindow();
        });
        return b;
    }

    // caixa de ferramentas (como a tecla da NumWorks). Cada grupo: {chave do nome traduzido, símbolos};
    // cada linha: {chave do nome traduzido, sintaxe que se mostra, o que escreve}.
    // O "¦" marca onde fica o cursor (e onde entra o texto selecionado)
    private static final String[][][] FERRAMENTAS = {
        {{"tbG1", "∫ Σ Π d/dx"},
         {"tbInt", "int(f, x, a, b)", "int(¦,x,,)"}, {"tbSum", "sum(f, n, a, b)", "sum(¦,n,,)"},
         {"tbProd", "product(f, n, a, b)", "product(¦,n,,)"}, {"tbDer", "d/dx(f)|x=a", "d/dx(¦)|x="}},
        {{"tbG2", ""},
         {"tbGcd", "gcd(a, b)", "gcd(¦,)"}, {"tbLcm", "lcm(a, b)", "lcm(¦,)"}, {"tbFactor", "factor(n)", "factor(¦)"},
         {"tbRem", "rem(a, b)", "rem(¦,)"}, {"tbQuo", "quo(a, b)", "quo(¦,)"}},
        {{"tbG3", "⌊x⌋ ⌈x⌉"},
         {"tbFloor", "floor(x)", "floor(¦)"}, {"tbCeil", "ceil(x)", "ceil(¦)"}, {"tbRound", "round(x, n)", "round(¦,)"}, {"tbFrac", "frac(x)", "frac(¦)"}},
        {{"tbG4", "(n k)"},
         {"tbBinom", "binomial(n, k)", "binomial(¦,)"}, {"tbPerm", "permute(n, k)", "permute(¦,)"},
         {"tbRand", "random()", "random()¦"}, {"tbRandint", "randint(a, b)", "randint(¦,)"}},
        {{"tbG5", "logₐ ⁿ√"},
         {"tbLogA", "log(x, a)", "log(¦,)"}, {"tbRoot", "root(x, n)", "root(¦,)"},
         {"tbSinh", "sinh(x)", "sinh(¦)"}, {"tbCosh", "cosh(x)", "cosh(¦)"}, {"tbTanh", "tanh(x)", "tanh(¦)"},
         {"tbAsinh", "arsinh(x)", "arsinh(¦)"}, {"tbAcosh", "arcosh(x)", "arcosh(¦)"}, {"tbAtanh", "artanh(x)", "artanh(¦)"}}
    };

    private String nomeFerramenta(String chave) {
        String s = t == null ? null : t.get(chave);
        return s == null ? chave : s;
    }

    // menus (caixa de ferramentas e escolha da função) com as cores do tema da app:
    // fundo do cartão, texto do tema e a cor de destaque na opção escolhida
    private void temaMenus() {
        Color fundo = est.cartao, texto = est.texto;
        for (String k : new String[]{"MenuItem", "Menu"}) {
            UIManager.put(k + ".selectionBackground", est.destaque);
            UIManager.put(k + ".selectionForeground", est.destaqueTexto);
            UIManager.put(k + ".background", fundo);
            UIManager.put(k + ".foreground", texto);
            UIManager.put(k + ".acceleratorForeground", texto);
            UIManager.put(k + ".acceleratorSelectionForeground", est.destaqueTexto);
        }
        UIManager.put("PopupMenu.background", fundo);
        UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(est.borda));
    }

    JPopupMenu novoMenu() {
        temaMenus();
        JPopupMenu m = new JPopupMenu();
        m.setBackground(est.cartao);
        m.setBorder(BorderFactory.createLineBorder(est.borda));
        return m;
    }

    <T extends JMenuItem> T itemTema(T item) {
        item.setOpaque(true);
        item.setBackground(est.cartao);
        item.setForeground(est.texto);
        item.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        if (item instanceof JMenu) {
            JPopupMenu p = ((JMenu) item).getPopupMenu();
            p.setBackground(est.cartao);
            p.setBorder(BorderFactory.createLineBorder(est.borda));
        }
        return item;
    }

    // tecla de ferramentas (∫Σ ou a tecla de menu do teclado): dentro da função de int(…), sum(…),
    // product(…) ou d/dx(…) pergunta primeiro se queres usar uma das funções já escritas (f, g, h…);
    // noutro sítio, ou se não houver funções, abre logo a caixa de ferramentas
    private void mostrarFerramentas(Component origem, JTextField c) {
        String[] arg = argumentoAberto(c.getText(), c.getCaretPosition());
        java.util.List<Integer> escritas = new java.util.ArrayList<>();
        if (arg != null) {
            for (int i = 0; i < camposFuncao.size(); i++) {
                JTextField f = camposFuncao.get(i);
                if (f != c && !f.getText().trim().isEmpty()) escritas.add(i);   // f não se usa dentro de f
            }
        }
        if (escritas.isEmpty()) { mostrarCaixaFerramentas(origem, c); return; }

        fecharMenuFerramentas();
        JPopupMenu menu = novoMenu();
        menuFerramentas = menu;
        Font fonte = new Font(est.fonte, Font.PLAIN, est.tamanho);
        JMenuItem titulo = itemTema(new JMenuItem(nomeFerramenta("tbUseFunc")));
        titulo.setFont(fonte.deriveFont(Font.BOLD));
        titulo.setEnabled(false);
        menu.add(titulo);
        for (int i : escritas) {
            String nome = nomeFuncao(i), chamada = nome + "(" + arg[1] + ")";
            JMenuItem item = itemTema(new JMenuItem(chamada + "   ·   " + nome + "(x) = " + camposFuncao.get(i).getText().trim()));
            item.setFont(fonte);
            item.setForeground(corFuncao(i));
            item.addActionListener(e -> {
                c.replaceSelection(chamada);
                c.requestFocusInWindow();
            });
            menu.add(item);
        }
        menu.addSeparator();
        JMenuItem caixa = itemTema(new JMenuItem("∫Σ   " + nomeFerramenta("tbOpenTools")));
        caixa.setFont(fonte);
        caixa.addActionListener(e -> SwingUtilities.invokeLater(() -> mostrarCaixaFerramentas(origem, c)));
        menu.add(caixa);
        menu.show(origem, 0, -menu.getPreferredSize().height);
    }

    // O cursor está dentro da função de int( sum( product( d/dx( ? Devolve {nome, variável} ou null.
    // Também conta dentro de outras funções lá dentro (int(sin(¦ …)); nos limites (depois da 1.ª vírgula) não.
    static String[] argumentoAberto(String txt, int cur) {
        int nivel = 0;
        boolean virgula = false;
        for (int k = Math.min(cur, txt.length()) - 1; k >= 0; k--) {
            char ch = txt.charAt(k);
            if (ch == ')') nivel++;
            else if (ch == ',' && nivel == 0) virgula = true;
            else if (ch == '(') {
                if (nivel > 0) { nivel--; continue; }
                String antes = txt.substring(0, k);
                String nome = null;
                for (String n : new String[]{"int", "sum", "product", "d/dx"}) if (antes.endsWith(n)) { nome = n; break; }
                if (nome != null) {
                    if (virgula) return null;
                    String variavel = nome.equals("sum") || nome.equals("product") ? "n" : "x";
                    int n2 = 0;
                    for (int j = cur; j < txt.length(); j++) {
                        char d = txt.charAt(j);
                        if (d == '(') n2++;
                        else if (d == ')') { if (n2-- == 0) break; }
                        else if (d == ',' && n2 == 0) {
                            String resto = txt.substring(j + 1).trim();
                            if (!resto.isEmpty() && Character.isLetter(resto.charAt(0))) variavel = String.valueOf(resto.charAt(0));
                            break;
                        }
                    }
                    return new String[]{nome, variavel};
                }
                virgula = false;            // outra função (sin, cos…): continua para fora
            }
        }
        return null;
    }

    private void fecharMenuFerramentas() {
        if (menuFerramentas != null) menuFerramentas.setVisible(false);
        menuFerramentas = null;
    }

    private void mostrarCaixaFerramentas(Component origem, JTextField c) {
        fecharMenuFerramentas();
        JPopupMenu menu = novoMenu();
        menuFerramentas = menu;
        Font fonte = new Font(est.fonte, Font.PLAIN, est.tamanho);
        for (String[][] grupo : FERRAMENTAS) {
            String simbolos = grupo[0][1];
            JMenu sub = itemTema(new JMenu(nomeFerramenta(grupo[0][0]) + (simbolos.isEmpty() ? "" : "   " + simbolos)));
            sub.setFont(fonte.deriveFont(Font.BOLD));
            for (int k = 1; k < grupo.length; k++) {
                String modelo = grupo[k][2];
                JMenuItem item = itemTema(new JMenuItem(nomeFerramenta(grupo[k][0]) + "   ·   " + grupo[k][1]));
                item.setFont(fonte);
                item.addActionListener(e -> {
                    int marca = modelo.indexOf('¦');
                    String sel = c.getSelectedText();
                    String antes = modelo.substring(0, marca), depois = modelo.substring(marca + 1);
                    String meio = sel == null ? "" : sel;
                    int ini = c.getSelectionStart();
                    c.replaceSelection(antes + meio + depois);
                    c.setCaretPosition(ini + antes.length() + meio.length());
                    c.requestFocusInWindow();
                });
                sub.add(item);
            }
            menu.add(sub);
        }
        menu.show(origem, 0, -menu.getPreferredSize().height);        // abre para cima, por cima do teclado
    }

    // tecla de fração, como na NumWorks:
    //  - com texto selecionado, ele fica em cima:            2+3  -> (2+3)/()
    //  - logo a seguir a um número ou a um ( ), ele sobe:    12   -> (12)/()
    //  - sem nada antes, abre uma fração vazia:                    -> ()/()
    // o cursor fica na caixa que falta preencher. Os parênteses não aparecem no desenho.
    private void escreverFracao(JTextField c) {
        String txt = c.getText();
        String sel = c.getSelectedText();
        if (sel != null && !sel.isEmpty()) {
            int ini = c.getSelectionStart();
            c.replaceSelection("(" + sel + ")/()");
            c.setCaretPosition(ini + sel.length() + 4);
            return;
        }
        int pos = c.getCaretPosition();
        int ini = pos;
        if (pos > 0 && txt.charAt(pos - 1) == ')') {
            // recua até ao "(" correspondente (e ao nome da função, se houver: sin(…))
            int nivel = 0;
            for (int k = pos - 1; k >= 0; k--) {
                char ch = txt.charAt(k);
                if (ch == ')') nivel++;
                else if (ch == '(' && --nivel == 0) { ini = k; break; }
            }
            while (ini > 0 && Character.isLetter(txt.charAt(ini - 1))) ini--;
        } else {
            while (ini > 0 && (Character.isDigit(txt.charAt(ini - 1)) || txt.charAt(ini - 1) == '.'
                    || txt.charAt(ini - 1) == 'π')) ini--;
        }
        if (ini < pos) {
            String numerador = txt.substring(ini, pos);
            c.setText(txt.substring(0, ini) + "(" + numerador + ")/()" + txt.substring(pos));
            c.setCaretPosition(ini + numerador.length() + 4);
        } else {
            c.setText(txt.substring(0, pos) + "()/()" + txt.substring(pos));
            c.setCaretPosition(pos + 1);
        }
    }

    private void mostrarTeclado(boolean ver) {
        tecladoVisivel = ver;
        for (JPanel t : teclados) t.setVisible(ver);
        for (JButton b : botoesTeclado) {
            b.putClientProperty("tecla", ver ? "ativo" : null);
            aplicarEstiloEm(b);
        }
        revalidate();
        repaint();
        focarPagina();
    }

    private JPanel construirCalculo() {
        listaContas = new JPanel();
        listaContas.setLayout(new BoxLayout(listaContas, BoxLayout.Y_AXIS));
        listaContas.setOpaque(false);

        JPanel envolvente = new JPanel(new BorderLayout());   // mantém as contas encostadas em baixo, como na calculadora
        envolvente.setOpaque(false);
        envolvente.add(listaContas, BorderLayout.SOUTH);

        scrollContas = new JScrollPane(envolvente);
        scrollContas.getVerticalScrollBar().setUnitIncrement(16);
        scrollContas.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        entradaCalculo = new Campo();
        entradaCalculo.addActionListener(e -> calcularEntrada());
        entradaCalculo.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_UP) { navegarHistorico(-1); e.consume(); }
                else if (e.getKeyCode() == KeyEvent.VK_DOWN) { navegarHistorico(1); e.consume(); }
            }
        });

        btnAngulo = new Botao(true);
        btnAngulo.setFocusable(false);
        btnAngulo.setText("rad");
        btnAngulo.addActionListener(e -> {
            motor.setGraus(!motor.isGraus());
            btnAngulo.setText(motor.isGraus() ? "deg" : "rad");
            entradaCalculo.requestFocusInWindow();
        });

        btnLimparContas = new Botao(true);
        btnLimparContas.setFocusable(false);
        btnLimparContas.addActionListener(e -> {
            contas.clear();
            posHistorico = -1;
            atualizarListaContas();
            entradaCalculo.requestFocusInWindow();
        });

        JPanel linha = new JPanel(new BorderLayout(8, 0));
        linha.setOpaque(false);
        linha.add(entradaCalculo, BorderLayout.CENTER);
        // histórico: os cálculos ficam guardados na base de dados e podem ir-se buscar mais tarde
        btnHistCalculos = new Botao(true);
        btnHistCalculos.setFocusable(false);
        btnHistCalculos.addActionListener(e -> abrirHistorico("calc"));

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.add(btnAngulo);
        botoes.add(btnHistCalculos);
        botoes.add(btnLimparContas);
        linha.add(botoes, BorderLayout.EAST);

        // ecrã (contas + linha de escrever) em cima; o teclado, quando aberto, fica por baixo
        JPanel ecra = new JPanel(new BorderLayout(0, 10));
        ecra.setOpaque(false);
        ecra.add(scrollContas, BorderLayout.CENTER);
        // pré-visualização da conta "como no caderno" (frações, potências, raízes), enquanto se escreve
        previsao = new Formula2D();
        previsao.setVisible(false);
        entradaCalculo.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { atualizarPrevisao(); }
            public void removeUpdate(DocumentEvent e) { atualizarPrevisao(); }
            public void changedUpdate(DocumentEvent e) { atualizarPrevisao(); }
        });
        JPanel escrita = new JPanel(new BorderLayout(0, 6));
        escrita.setOpaque(false);
        escrita.add(previsao, BorderLayout.NORTH);
        escrita.add(linha, BorderLayout.CENTER);
        ecra.add(escrita, BorderLayout.SOUTH);

        JPanel teclado = criarTeclado(new JTextField[]{entradaCalculo},
                new String[][]{{"◀", "#esq"}, {"▶", "#dir"}, {"x⁻¹", "^(-1)"}, {"∫Σ", "#ferramentas"}, {"deriv", "#modelo:d/dx(¦)|x="}, {"³√", "^(1/3)"}},
                this::calcularEntrada);
        return pagina(ecra, dica(), teclado);
    }

    private void atualizarPrevisao() {
        String s = entradaCalculo.getText();
        boolean ver = Formula2D.temDesenho(s);
        previsao.setFont(new Font(est.fonte, Font.PLAIN, est.tamanho + 3));
        previsao.setForeground(est.texto);
        previsao.setTexto(ver ? s : "");
        if (previsao.isVisible() != ver) {
            previsao.setVisible(ver);
            previsao.getParent().revalidate();
        }
    }

    private void calcularEntrada() {
        String exp = entradaCalculo.getText().trim();
        if (exp.isEmpty()) return;
        if (Complexo.temI(exp)) {
            // números complexos: 3+2i, (1+i)^2, sqrt(-4)…
            try {
                Complexo z = Complexo.calcular(exp, motor.isGraus());
                contas.add(new String[]{exp, null, z.texto(), "0"});
                guardarNaBD("calc", exp, null, z.texto(), null);
            } catch (Calculadora.ErroSintaxe e) {
                contas.add(new String[]{exp, null, "syntax", "1"});
            } catch (Calculadora.ErroMatematico e) {
                contas.add(new String[]{exp, null, "math", "1"});
            }
            entradaCalculo.setText("");
            posHistorico = -1;
            atualizarListaContas();
            return;
        }
        try {
            Calculadora.Resultado r = motor.calcular(exp);
            contas.add(new String[]{exp, r.exato, r.aproximado, "0"});
            // guarda na base de dados sem atrasar o ecrã (só as contas que deram resultado)
            guardarNaBD("calc", exp, r.exato, r.aproximado, null);
        } catch (Calculadora.ErroSintaxe e) {
            contas.add(new String[]{exp, null, "syntax", "1"});
        } catch (Calculadora.ErroMatematico e) {
            // sem resultado real (ex.: √(−4), ln(−1)): tenta nos complexos
            String z = null;
            try {
                Complexo c = Complexo.calcular(exp, motor.isGraus());
                if (!c.ehReal()) z = c.texto();
            } catch (Calculadora.ErroSintaxe | Calculadora.ErroMatematico | RuntimeException ignorado) { }
            if (z != null) {
                contas.add(new String[]{exp, null, z, "0"});
                guardarNaBD("calc", exp, null, z, null);
            } else contas.add(new String[]{exp, null, "math", "1"});
        }
        entradaCalculo.setText("");
        posHistorico = -1;
        atualizarListaContas();
    }

    // ===================== HISTÓRICO DE CÁLCULOS (base de dados) =====================
    // janela com os cálculos guardados: procurar, usar (volta para a caixa), apagar um ou apagar todos
    private void abrirHistorico(String app) {
        Window dono = SwingUtilities.getWindowAncestor(this);
        JDialog d = new JDialog(dono, t.get("calcHistTitle"), Dialog.ModalityType.APPLICATION_MODAL);
        Font normal = new Font(est.fonte, Font.PLAIN, est.tamanho);
        Font negrito = new Font(est.fonte, Font.BOLD, est.tamanho + 1);
        Font pequena = new Font(est.fonte, Font.PLAIN, Math.max(10, est.tamanho - 2));

        DefaultListModel<String[]> modelo = new DefaultListModel<>();
        JList<String[]> lista = new JList<>(modelo);
        lista.setBackground(est.cartao);
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.setCellRenderer((l, v, i, sel, foco) -> {
            JPanel c = new JPanel(new BorderLayout(12, 2));
            c.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, est.borda),
                    BorderFactory.createEmptyBorder(8, 12, 8, 12)));
            c.setBackground(sel ? est.destaque : est.cartao);
            Color tx = sel ? est.destaqueTexto : est.texto;
            JLabel conta = new JLabel(v[1]);
            conta.setFont(negrito);
            conta.setForeground(tx);
            String res = v[2] != null ? v[2] + (v[3] != null && !v[3].equals(v[2]) ? "  ≈  " + v[3] : "") : v[3];
            JLabel resultado = new JLabel(res == null ? " " : "calc".equals(app) ? "= " + res : res);
            resultado.setFont(normal);
            resultado.setForeground(sel ? est.destaqueTexto : est.resultado);
            JLabel data = new JLabel(v[4] == null ? "" : v[4]);
            data.setFont(pequena);
            data.setForeground(sel ? est.destaqueTexto : misturar(est.texto, est.cartao, 0.45f));
            JPanel textos = new JPanel(new GridLayout(2, 1, 0, 2));
            textos.setOpaque(false);
            textos.add(conta);
            textos.add(resultado);
            c.add(textos, BorderLayout.CENTER);
            c.add(data, BorderLayout.EAST);
            return c;
        });

        Campo procurar = new Campo();
        aplicarEstiloEm(procurar);
        JLabel lblProcurar = new JLabel(t.get("calcHistSearch"));
        lblProcurar.setFont(negrito);
        lblProcurar.setForeground(est.texto);
        JLabel vazio = new JLabel(t.get("histEmpty"), SwingConstants.CENTER);
        vazio.setFont(normal);
        vazio.setForeground(misturar(est.texto, est.fundo, 0.4f));

        JScrollPane scroll = new JScrollPane(lista);
        scroll.setBorder(BorderFactory.createLineBorder(est.borda));
        scroll.getViewport().setBackground(est.cartao);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        CardLayout cartoes = new CardLayout();
        JPanel meio = new JPanel(cartoes);
        meio.setOpaque(false);
        meio.add(scroll, "lista");
        meio.add(vazio, "vazio");

        // quanto ocupa: este histórico, todos os históricos e o ficheiro da base de dados
        JLabel lblTamanho = new JLabel(" ");
        lblTamanho.setFont(pequena);
        lblTamanho.setForeground(misturar(est.texto, est.fundo, 0.35f));
        Runnable carregar = () -> {
            modelo.clear();
            for (Historico.Registo c : historico.listar(app, procurar.getText())) modelo.addElement(c.comoLinha());
            if (!modelo.isEmpty()) lista.setSelectedIndex(0);
            cartoes.show(meio, modelo.isEmpty() ? "vazio" : "lista");
            long[] este = historico.tamanho(app), todos = historico.tamanho(null);
            long bd = todos[1];
            lblTamanho.setText(t.get("calcHistSize")
                    .replace("{0}", tamanho(este[1])).replace("{1}", String.valueOf(este[0]))
                    .replace("{2}", tamanho(todos[1])).replace("{3}", tamanho(bd)));
            // a base de dados passou dos 200 MB: o aviso fica a vermelho (convém limpar históricos)
            boolean grande = bd > LIMITE_BD;
            lblTamanho.setForeground(grande ? new Color(239, 68, 68) : misturar(est.texto, est.fundo, 0.35f));
            lblTamanho.setFont(grande ? pequena.deriveFont(Font.BOLD) : pequena);
        };
        procurar.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { carregar.run(); }
            public void removeUpdate(DocumentEvent e) { carregar.run(); }
            public void changedUpdate(DocumentEvent e) { carregar.run(); }
        });

        Runnable usar = () -> {
            String[] v = lista.getSelectedValue();
            if (v == null) return;
            d.dispose();
            usarRegisto(app, v);
        };
        Runnable apagar = () -> {
            String[] v = lista.getSelectedValue();
            if (v == null) return;
            int i = lista.getSelectedIndex();
            historico.apagar(Long.parseLong(v[0]));
            carregar.run();
            if (!modelo.isEmpty()) lista.setSelectedIndex(Math.min(i, modelo.size() - 1));
        };
        lista.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2) usar.run(); }
        });
        lista.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) usar.run();
                else if (e.getKeyCode() == KeyEvent.VK_DELETE) apagar.run();
            }
        });
        procurar.addActionListener(e -> usar.run());
        procurar.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                int n = modelo.size();
                if (n == 0) return;
                if (e.getKeyCode() == KeyEvent.VK_DOWN) { lista.setSelectedIndex(Math.min(n - 1, lista.getSelectedIndex() + 1)); e.consume(); }
                else if (e.getKeyCode() == KeyEvent.VK_UP) { lista.setSelectedIndex(Math.max(0, lista.getSelectedIndex() - 1)); e.consume(); }
                lista.ensureIndexIsVisible(lista.getSelectedIndex());
            }
        });

        Botao btUsar = new Botao(false);
        btUsar.setText(t.get("calcHistUse"));
        btUsar.addActionListener(e -> usar.run());
        Botao btApagar = new Botao(true);
        btApagar.setText(t.get("histDeleteRow"));
        btApagar.addActionListener(e -> apagar.run());
        // apagar tudo pede confirmação: o 1.º clique muda o botão para vermelho, o 2.º apaga
        Botao btLimpar = new Botao(true);
        btLimpar.setText(t.get("histClear"));
        Timer desarmar = new Timer(4000, null);
        desarmar.setRepeats(false);
        btLimpar.addActionListener(e -> {
            if (!Boolean.TRUE.equals(btLimpar.getClientProperty("armado"))) {
                btLimpar.putClientProperty("armado", true);
                btLimpar.setText(t.get("histDelete") + "?");
                btLimpar.setBackground(new Color(220, 38, 38));
                btLimpar.setForeground(Color.WHITE);
                desarmar.restart();
                return;
            }
            historico.limpar(app);
            btLimpar.putClientProperty("armado", false);
            btLimpar.setText(t.get("histClear"));
            aplicarEstiloEm(btLimpar);
            carregar.run();
        });
        desarmar.addActionListener(e -> {
            btLimpar.putClientProperty("armado", false);
            btLimpar.setText(t.get("histClear"));
            aplicarEstiloEm(btLimpar);
        });
        // apagar os históricos de TODAS as aplicações: pede confirmação com um aviso
        Botao btTodos = new Botao(true);
        btTodos.setText(t.get("calcHistClearAll"));
        btTodos.addActionListener(e -> {
            if (confirmarApagarTudo(d)) {
                historico.limparTudo();
                carregar.run();
            }
        });
        Botao btFechar = new Botao(true);
        btFechar.setText(t.get("cancel"));
        btFechar.addActionListener(e -> d.dispose());
        for (Botao b : new Botao[]{btUsar, btApagar, btLimpar, btTodos, btFechar}) {
            b.setFocusable(false);
            aplicarEstiloEm(b);
            b.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        }

        JPanel topo = new JPanel(new BorderLayout(10, 0));
        topo.setOpaque(false);
        topo.add(lblProcurar, BorderLayout.WEST);
        topo.add(procurar, BorderLayout.CENTER);
        JPanel esquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        esquerda.setOpaque(false);
        esquerda.add(btApagar);
        esquerda.add(btLimpar);
        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        direita.setOpaque(false);
        direita.add(btFechar);
        direita.add(btUsar);
        JPanel botoesRodape = new JPanel(new BorderLayout());
        botoesRodape.setOpaque(false);
        botoesRodape.add(esquerda, BorderLayout.WEST);
        botoesRodape.add(direita, BorderLayout.EAST);
        JPanel rodape = new JPanel(new BorderLayout(0, 8));
        rodape.setOpaque(false);
        // em cima: quanto ocupa; por baixo, à direita, "Apagar todos os históricos"
        JPanel linhaTodos = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        linhaTodos.setOpaque(false);
        linhaTodos.add(btTodos);
        JPanel linhaTamanho = new JPanel(new BorderLayout(0, 6));
        linhaTamanho.setOpaque(false);
        linhaTamanho.add(lblTamanho, BorderLayout.NORTH);
        linhaTamanho.add(linhaTodos, BorderLayout.CENTER);
        rodape.add(linhaTamanho, BorderLayout.NORTH);
        rodape.add(botoesRodape, BorderLayout.CENTER);

        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBackground(est.fundo);
        raiz.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        raiz.add(topo, BorderLayout.NORTH);
        raiz.add(meio, BorderLayout.CENTER);
        raiz.add(rodape, BorderLayout.SOUTH);

        d.setContentPane(raiz);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        carregar.run();
        btTodos.setForeground(new Color(239, 68, 68));
        d.setSize(780, 560);
        d.setLocationRelativeTo(dono);
        SwingUtilities.invokeLater(procurar::requestFocusInWindow);
        d.setVisible(true);
    }

    // aviso antes de apagar todos os históricos: "Cancelar" (por defeito) ou "Apagar tudo" (vermelho)
    private boolean confirmarApagarTudo(Window dono) {
        JDialog c = new JDialog(dono, t.get("calcHistClearAll"), Dialog.ModalityType.APPLICATION_MODAL);
        boolean[] sim = {false};
        JLabel icone = new JLabel(new IconeAviso());           // desenhado: a fonte do Windows não tem o ⚠
        icone.setVerticalAlignment(SwingConstants.TOP);
        JLabel titulo = new JLabel(t.get("calcHistClearAll"));
        titulo.setFont(new Font(est.fonte, Font.BOLD, est.tamanho + 3));
        titulo.setForeground(est.texto);
        JLabel msg = new JLabel("<html><div style='width:360px'>" + t.get("calcHistClearAllMsg") + "</div></html>");
        msg.setFont(new Font(est.fonte, Font.PLAIN, est.tamanho));
        msg.setForeground(misturar(est.texto, est.fundo, 0.15f));
        JPanel textos = new JPanel(new BorderLayout(0, 8));
        textos.setOpaque(false);
        textos.add(titulo, BorderLayout.NORTH);
        textos.add(msg, BorderLayout.CENTER);

        Botao cancelar = new Botao(true);
        cancelar.setText(t.get("cancel"));
        cancelar.addActionListener(e -> c.dispose());
        Botao apagar = new Botao(false);
        apagar.setText(t.get("calcHistClearAllOk"));
        apagar.addActionListener(e -> { sim[0] = true; c.dispose(); });
        for (Botao b : new Botao[]{cancelar, apagar}) {
            aplicarEstiloEm(b);
            b.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        }
        apagar.setBackground(new Color(220, 38, 38));
        apagar.setForeground(Color.WHITE);
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoes.setOpaque(false);
        botoes.add(cancelar);
        botoes.add(apagar);

        JPanel raiz = new JPanel(new BorderLayout(16, 18));
        raiz.setBackground(est.cartao);
        raiz.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(est.borda),
                BorderFactory.createEmptyBorder(20, 20, 16, 20)));
        raiz.add(icone, BorderLayout.WEST);
        raiz.add(textos, BorderLayout.CENTER);
        raiz.add(botoes, BorderLayout.SOUTH);
        c.setContentPane(raiz);
        c.getRootPane().registerKeyboardAction(e -> c.dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        c.getRootPane().setDefaultButton(cancelar);           // Enter = Cancelar (não apaga por engano)
        c.pack();
        c.setLocationRelativeTo(dono);
        c.setVisible(true);
        return sim[0];
    }

    private static final long LIMITE_BD = 200L * 1024 * 1024;     // 200 MB

    // bytes em B / KB / MB (como o Explorador do Windows: 1 KB = 1024 bytes)
    private static String tamanho(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.2f MB", bytes / (1024.0 * 1024));
    }

    // põe o botão "Histórico" no cabeçalho de uma página (à esquerda do "Teclado", se houver)
    private JPanel comHistorico(JPanel pagina, String app) {
        JPanel cab = (JPanel) ((BorderLayout) pagina.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        Component leste = ((BorderLayout) cab.getLayout()).getLayoutComponent(BorderLayout.EAST);
        Botao b = new Botao(true);
        b.setFocusable(false);
        b.addActionListener(e -> {
            if ("func".equals(app)) guardarFuncoes();       // o que está escrito agora também fica no histórico
            abrirHistorico(app);
        });
        botoesHistorico.add(b);
        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        direita.setOpaque(false);
        direita.add(b);
        if (leste != null) { cab.remove(leste); direita.add(leste); }
        cab.add(direita, BorderLayout.EAST);
        return pagina;
    }

    // guarda na base de dados sem atrasar o ecrã; uma gravação de cada vez, pela ordem
    private static final java.util.concurrent.ExecutorService GRAVAR = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
        Thread th = new Thread(r, "guardar-calculos");
        th.setDaemon(true);
        return th;
    });

    private void guardarNaBD(String app, String expressao, String exato, String aproximado, String dados) {
        GRAVAR.execute(() -> {
            // não guarda duas vezes seguidas a mesma coisa (ex.: abrir o gráfico várias vezes)
            Historico h = historico;
            if (dados != null && dados.equals(h.ultimosDados(app))) return;
            h.guardar(app, expressao, exato, aproximado, dados);
        });
    }

    // Funções: guarda o texto de todas as caixas (por ordem, para f, g, h… manterem o nome)
    private void guardarFuncoes() {
        ArrayList<String> textos = new ArrayList<>();
        for (JTextField c : camposFuncao) textos.add(c.getText().trim());
        while (!textos.isEmpty() && textos.get(textos.size() - 1).isEmpty()) textos.remove(textos.size() - 1);
        if (textos.isEmpty()) return;
        StringBuilder mostrar = new StringBuilder();
        for (int i = 0; i < textos.size(); i++) {
            if (textos.get(i).isEmpty()) continue;
            if (mostrar.length() > 0) mostrar.append("   ·   ");
            mostrar.append(nomeFuncao(i)).append("(x) = ").append(textos.get(i));
        }
        guardarNaBD("func", mostrar.toString(), null, null, String.join("\n", textos));
    }

    // Equações: guarda as equações e as soluções (só se resolveu sem erro)
    private void guardarEquacoes(ArrayList<String> linhas) {
        ArrayList<String> eqs = new ArrayList<>();
        for (String s : textosEquacoes()) eqs.add(s.trim());
        if (eqs.stream().allMatch(String::isEmpty)) return;
        ArrayList<String> sol = new ArrayList<>();
        for (String l : linhas) {
            if (l.startsWith("!")) return;
            if (!l.startsWith("~")) sol.add(l);
        }
        if (sol.isEmpty()) return;
        String mostrar = String.join("   ;   ", eqs.stream().filter(x -> !x.isEmpty()).toArray(String[]::new));
        guardarNaBD("eq", mostrar, null, String.join("   ·   ", sol), String.join("\n", eqs));
    }

    // escolher um registo do histórico: volta tudo para os campos da aplicação
    private void usarRegisto(String app, String[] v) {
        String dados = v[5] != null ? v[5] : v[1];
        switch (app) {
            case "calc":
                entradaCalculo.setText(v[1]);
                entradaCalculo.requestFocusInWindow();
                break;
            case "func": {
                String[] linhas = dados.split("\n", -1);
                for (int i = 0; i < linhas.length; i++) {
                    if (i < camposFuncao.size()) camposFuncao.get(i).setText(linhas[i]);
                    else adicionarFuncao(linhas[i]);
                }
                for (int i = linhas.length; i < camposFuncao.size(); i++) camposFuncao.get(i).setText("");
                grafico.atualizar();
                mostrarVistaFuncoes(0);
                break;
            }
            case "eq": {
                String[] linhas = dados.split("\n", -1);
                for (int i = 0; i < 3; i++) camposEquacao[i].setText(i < linhas.length ? linhas[i] : "");
                resolver();
                camposEquacao[0].requestFocusInWindow();
                break;
            }
            default:
        }
    }

    // ↑ e ↓ trazem para a caixa as contas anteriores
    private void navegarHistorico(int passo) {
        if (contas.isEmpty()) return;
        if (posHistorico == -1) posHistorico = contas.size();
        posHistorico = Math.max(0, Math.min(contas.size(), posHistorico + passo));
        entradaCalculo.setText(posHistorico == contas.size() ? "" : contas.get(posHistorico)[0]);
    }

    // true se a fração (ex.: "1/2") for exatamente igual ao decimal mostrado (ex.: "0.5")
    private static boolean decimalExato(String fracao, String decimal) {
        try {
            String[] p = fracao.replace('−', '-').split("/");
            java.math.BigDecimal valor = new java.math.BigDecimal(p[0].trim());
            if (p.length == 2) valor = valor.divide(new java.math.BigDecimal(p[1].trim()));   // dá erro se a dízima for infinita
            return valor.compareTo(new java.math.BigDecimal(decimal.replace('−', '-'))) == 0;
        } catch (RuntimeException e) {
            // formas com potências, como a decomposição de factor(360) = 2^3×3^2×5: faz a conta
            if (fracao.contains("^") || fracao.contains("*")) {
                try {
                    Calculadora.Resultado r = new Calculadora().calcular(fracao);
                    return r.exato == null ? r.aproximado.equals(decimal) : decimalExato(r.exato, decimal);
                } catch (Exception ignorado) {
                    return false;
                }
            }
            return false;
        }
    }

    private void atualizarListaContas() {
        if (listaContas == null || t == null) return;
        listaContas.removeAll();
        for (int i = 0; i < contas.size(); i++) {
            String[] c = contas.get(i);
            JPanel linha = new JPanel(new BorderLayout(10, 2));
            linha.setOpaque(true);
            linha.setBackground(i % 2 == 0 ? est.cartao : misturar(est.cartao, est.texto, 0.05f));
            linha.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));

            // a conta e o resultado exato desenhados como no caderno (frações em pé, potências, raízes)
            Formula2D exp = new Formula2D(c[0], new Font(est.fonte, Font.PLAIN, est.tamanho + 1), est.texto, SwingConstants.LEFT);

            String texto;
            Color cor;
            if ("1".equals(c[3])) {
                texto = "syntax".equals(c[2]) ? t.get("calcSyntax") : t.get("calcMath");
                cor = new Color(239, 68, 68);
            } else {
                texto = c[2];
                cor = est.resultado;
            }
            JComponent res;
            Font fRes = new Font(est.fonte, Font.BOLD, est.tamanho + 3);
            if (!"1".equals(c[3]) && c[1] != null) {
                JPanel p = new JPanel();
                p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
                p.setOpaque(false);
                Formula2D fr = new Formula2D(c[1], fRes, cor, SwingConstants.RIGHT);
                fr.setMaximumSize(fr.getPreferredSize());
                fr.setAlignmentY(0.5f);
                // como na NumWorks: "=" quando o decimal é o valor certo (1/2 = 0.5), "≈" quando é arredondado (1/3 ≈ 0.333…)
                JLabel aprox = new JLabel((decimalExato(c[1], c[2]) ? "   = " : "   ≈ ") + c[2]);
                aprox.setForeground(cor);
                aprox.setFont(fRes);
                aprox.setAlignmentY(0.5f);
                p.add(Box.createHorizontalGlue());
                p.add(fr);
                p.add(aprox);
                res = p;
            } else {
                JLabel l = new JLabel(texto, SwingConstants.RIGHT);
                l.setForeground(cor);
                l.setFont(fRes);
                res = l;
            }

            linha.add(exp, BorderLayout.NORTH);
            linha.add(res, BorderLayout.SOUTH);
            linha.setMaximumSize(new Dimension(Integer.MAX_VALUE, linha.getPreferredSize().height));
            listaContas.add(linha);
        }
        listaContas.revalidate();
        listaContas.repaint();
        SwingUtilities.invokeLater(() -> {
            JScrollBar b = scrollContas.getVerticalScrollBar();
            b.setValue(b.getMaximum());
        });
    }

    // ===================== FUNÇÕES =====================
    // como a NumWorks: três separadores, Expressões (as funções), Gráfico e Tabela
    private JPanel construirFuncoes() {
        grafico = new Grafico();

        // ---------- Expressões: lista de funções, quantas forem precisas ----------
        listaFuncoes = new JPanel();
        listaFuncoes.setLayout(new BoxLayout(listaFuncoes, BoxLayout.Y_AXIS));
        listaFuncoes.setOpaque(false);
        btnAdicionarFuncao = new Botao(true);
        btnAdicionarFuncao.setFocusable(false);
        btnAdicionarFuncao.addActionListener(e -> {
            JTextField c = adicionarFuncao("");
            c.requestFocusInWindow();
        });
        JPanel conteudoLista = new JPanel(new BorderLayout(0, 8));
        conteudoLista.setOpaque(false);
        conteudoLista.add(listaFuncoes, BorderLayout.NORTH);
        JPanel linhaBotao = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        linhaBotao.setOpaque(false);
        linhaBotao.add(btnAdicionarFuncao);
        conteudoLista.add(linhaBotao, BorderLayout.CENTER);
        JPanel envolve = new JPanel(new BorderLayout());
        envolve.setOpaque(false);
        envolve.add(conteudoLista, BorderLayout.NORTH);
        scrollFuncoes = new JScrollPane(envolve);
        scrollFuncoes.setOpaque(false);
        scrollFuncoes.getViewport().setOpaque(false);
        scrollFuncoes.setBorder(BorderFactory.createEmptyBorder());
        scrollFuncoes.getVerticalScrollBar().setUnitIncrement(16);
        scrollFuncoes.putClientProperty("semBorda", Boolean.TRUE);
        adicionarFuncao("");                   // começa com f(x) vazia

        // ---------- Gráfico ----------
        // barra por baixo do gráfico: ir para um x e cálculos sobre a curva (como o "Calcular" da NumWorks)
        JPanel barra = new JPanel();
        barra.setLayout(new BoxLayout(barra, BoxLayout.X_AXIS));
        barra.setOpaque(false);
        JLabel lblX = new JLabel("x =");
        campoIrX = new Campo();
        campoIrX.setColumns(7);
        campoIrX.setMaximumSize(new Dimension(150, 60));
        campoIrX.addActionListener(e -> grafico.irPara(campoIrX.getText()));
        campoIrX.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_UP) { grafico.requestFocusInWindow(); e.consume(); }
            }
        });
        // ao escrever um x aparece logo o valor da função (a do cursor, ou a primeira): f(x) = ...
        lblValorY = new JLabel(" ");
        lblValorY.putClientProperty("corFuncao", Boolean.TRUE);
        campoIrX.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { atualizarValorY(); }
            public void removeUpdate(DocumentEvent e) { atualizarValorY(); }
            public void changedUpdate(DocumentEvent e) { atualizarValorY(); }
        });
        barra.add(lblX);
        barra.add(Box.createHorizontalStrut(8));
        barra.add(campoIrX);
        btnFuncaoY = new Botao(true);
        btnFuncaoY.setFocusable(false);
        btnFuncaoY.putClientProperty("corFuncao", Boolean.TRUE);
        btnFuncaoY.addActionListener(e -> escolherFuncaoY());
        barra.add(Box.createHorizontalStrut(10));
        barra.add(btnFuncaoY);
        barra.add(Box.createHorizontalStrut(6));
        barra.add(lblValorY);
        barra.add(Box.createHorizontalStrut(14));
        for (int i = 0; i < 4; i++) {
            final int tipo = i;
            botoesCalculo[i] = new Botao(true);
            botoesCalculo[i].setFocusable(false);
            botoesCalculo[i].addActionListener(e -> grafico.calcular(tipo));
            barra.add(botoesCalculo[i]);
            barra.add(Box.createHorizontalStrut(6));
        }
        btnIntegral = new Botao(true);
        btnIntegral.setFocusable(false);
        btnIntegral.addActionListener(e -> pedirLimitesIntegral());
        barra.add(btnIntegral);
        barra.add(Box.createHorizontalStrut(6));
        btnTangente = new Botao(true);
        btnTangente.setFocusable(false);
        btnTangente.addActionListener(e -> grafico.alternarTangente());
        barra.add(btnTangente);
        barra.add(Box.createHorizontalStrut(6));
        Botao btnAuto = new Botao(true);
        btnAuto.setText("Auto");
        btnAuto.setFocusable(false);
        btnAuto.addActionListener(e -> { grafico.autoAjustar(); grafico.requestFocusInWindow(); });
        barra.add(btnAuto);
        barra.add(Box.createHorizontalGlue());

        JPanel zonaGrafico = new JPanel(new BorderLayout(0, 8));
        zonaGrafico.setOpaque(false);
        zonaGrafico.add(grafico, BorderLayout.CENTER);
        zonaGrafico.add(barra, BorderLayout.SOUTH);

        vistasFuncoes = new JPanel(cartoesFuncoes);
        vistasFuncoes.setOpaque(false);
        vistasFuncoes.add(scrollFuncoes, "expressoes");
        vistasFuncoes.add(zonaGrafico, "grafico");
        vistasFuncoes.add(construirTabelaValores(), "tabela");
        vistasFuncoes.add(construirListas(), "listas");

        JPanel teclado = criarTecladoPara(ultimoCampoFuncao,
                new String[][]{{"◀", "#esq"}, {"▶", "#dir"}, {"x", "x"}, {"x⁻¹", "^(-1)"}, {"∫Σ", "#ferramentas"}, {"deriv", "#modelo:d/dx(¦)"}},
                () -> mostrarVistaFuncoes(1));
        JPanel pag = pagina(vistasFuncoes, dica(), teclado);

        // no cabeçalho, ao lado do "Teclado": os três separadores
        btnVerExpressoes = new Botao(true);
        btnVerGrafico = new Botao(true);
        btnVerTabela = new Botao(true);
        btnVerListas = new Botao(true);
        Botao[] separadores = {btnVerExpressoes, btnVerGrafico, btnVerTabela, btnVerListas};
        for (int i = 0; i < 4; i++) {
            final int v = i;
            separadores[i].setFocusable(false);
            separadores[i].addActionListener(e -> mostrarVistaFuncoes(v));
        }
        JPanel cab = (JPanel) ((BorderLayout) pag.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        Component btnTeclado = ((BorderLayout) cab.getLayout()).getLayoutComponent(BorderLayout.EAST);
        JPanel direita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        direita.setOpaque(false);
        for (Botao b : separadores) direita.add(b);
        direita.add(Box.createHorizontalStrut(10));
        direita.add(btnTeclado);
        cab.add(direita, BorderLayout.EAST);
        marcarVistaFuncoes();
        return pag;
    }

    // menu com as funções que têm expressão, cada uma com a sua cor
    private void escolherFuncaoY() {
        JPopupMenu menu = novoMenu();
        for (int k = 0; k < grafico.funcoes.size(); k++) {
            if (grafico.funcoes.get(k) == null) continue;
            final int n = k;
            JMenuItem item = itemTema(new JMenuItem(nomeFuncao(k) + "(x) = " + camposFuncao.get(k).getText().trim()));
            item.setForeground(corFuncao(k));
            item.setFont(new Font(est.fonte, Font.BOLD, est.tamanho));
            item.addActionListener(e -> {
                funcaoY = n;
                // o cursor do gráfico (e o tracejado) passa para a função escolhida
                if (grafico.cursorAtivo()) { grafico.curva = n; ultimaCurvaCursor = n; grafico.etiqueta = null; grafico.repaint(); }
                atualizarValorY();
                campoIrX.requestFocusInWindow();
            });
            menu.add(item);
        }
        if (menu.getComponentCount() > 0) menu.show(btnFuncaoY, 0, btnFuncaoY.getHeight());
    }

    // valor da função escolhida para o x escrito na caixa "x =" (aceita contas: pi/2, 2^3...)
    private void atualizarValorY() {
        if (lblValorY == null || grafico == null || btnFuncaoY == null) return;
        // a curva do cursor mudou (↑ ↓ ou clique no gráfico): o "f(x) =" passa para essa curva
        if (grafico.cursorAtivo() && grafico.curva >= 0 && grafico.curva != ultimaCurvaCursor) {
            ultimaCurvaCursor = grafico.curva;
            funcaoY = grafico.curva;
        }
        int i = funcaoY >= 0 && funcaoY < grafico.funcoes.size() && grafico.funcoes.get(funcaoY) != null ? funcaoY : -1;
        if (i < 0 && grafico.cursorAtivo()) i = grafico.curva;
        for (int k = 0; k < grafico.funcoes.size() && i < 0; k++) if (grafico.funcoes.get(k) != null) i = k;
        String texto = campoIrX.getText().trim();
        String novo;
        btnFuncaoY.setVisible(i >= 0);
        if (i < 0) {
            novo = " ";
        } else {
            String v = "…";
            if (!texto.isEmpty()) {
                try {
                    double x = motor.compilar(texto).valor(0, 0, 0);
                    double y = Double.isFinite(x) ? grafico.funcoes.get(i).valor(x) : Double.NaN;
                    v = valorTabela(y);
                } catch (Calculadora.ErroSintaxe e) {
                    v = "—";
                }
            }
            novo = "y = " + v;
            String nomeBtn = nomeFuncao(i) + "(x)";
            if (!nomeBtn.equals(btnFuncaoY.getText())) btnFuncaoY.setText(nomeBtn);
            btnFuncaoY.setForeground(corFuncao(i));
            lblValorY.setForeground(corFuncao(i));
        }
        if (!novo.equals(lblValorY.getText())) {
            lblValorY.setText(novo);
            lblValorY.revalidate();
        }
    }

    // junta uma linha "nome(x) = [campo] [✕]" com a derivada por baixo; devolve o campo
    private JTextField adicionarFuncao(String texto) {
        final int n = camposFuncao.size();
        JPanel linha = new JPanel(new BorderLayout(10, 2));
        linha.setOpaque(false);
        linha.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        JLabel nome = new JLabel(nomeFuncao(n) + "(x) =");
        nome.putClientProperty("corFuncao", Boolean.TRUE);
        nome.setForeground(corFuncao(n));
        Campo campo = new Campo();
        campo.setText(texto);
        Botao apagar = new Botao(true);
        apagar.setIcon(new IconeCruz());                       // desenhado: a fonte do Windows não tem o ✕
        apagar.setFocusable(false);
        if (t != null) apagar.setToolTipText(t.get("histDelete"));
        JLabel derivada = new JLabel(" ");
        derivada.putClientProperty("dica", Boolean.TRUE);

        campo.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { grafico.atualizar(); }
            public void removeUpdate(DocumentEvent e) { grafico.atualizar(); }
            public void changedUpdate(DocumentEvent e) { grafico.atualizar(); }
        });
        // se o utilizador escrever na função, ela deixa de seguir os pontos das listas
        campo.getDocument().addDocumentListener(new DocumentListener() {
            void soltar() {
                if (aEscreverFuncao) return;
                int i = camposFuncao.indexOf(campo);
                boolean mudou = false;
                for (int p = 0; p < N_PLOTS; p++) if (i >= 0 && plotFuncao[p] == i) { plotFuncao[p] = -1; mudou = true; }
                if (mudou) SwingUtilities.invokeLater(UnifildGraph.this::marcarPlots);
            }
            public void insertUpdate(DocumentEvent e) { soltar(); }
            public void removeUpdate(DocumentEvent e) { soltar(); }
            public void changedUpdate(DocumentEvent e) { }
        });
        campo.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { ultimoCampoFuncao[0] = campo; }
        });
        campo.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int i = camposFuncao.indexOf(campo);
                int k = e.getKeyCode();
                if (k == KeyEvent.VK_ENTER || k == KeyEvent.VK_DOWN) {
                    // Enter / ↓: função seguinte; na última, Enter abre o gráfico
                    if (i < camposFuncao.size() - 1) camposFuncao.get(i + 1).requestFocusInWindow();
                    else if (k == KeyEvent.VK_ENTER) mostrarVistaFuncoes(1);
                    e.consume();
                } else if (k == KeyEvent.VK_UP && i > 0) {
                    camposFuncao.get(i - 1).requestFocusInWindow();
                    e.consume();
                }
            }
        });
        apagar.addActionListener(e -> apagarFuncao(campo));

        JPanel centro = new JPanel(new BorderLayout(0, 2));
        centro.setOpaque(false);
        centro.add(campo, BorderLayout.CENTER);
        centro.add(derivada, BorderLayout.SOUTH);
        JPanel esquerda = new JPanel(new BorderLayout());
        esquerda.setOpaque(false);
        // o nome fica à altura da caixa de texto (e não da linha da derivada)
        nome.setPreferredSize(new Dimension(72, campo.getPreferredSize().height));
        esquerda.add(nome, BorderLayout.NORTH);
        JPanel fimLinha = new JPanel(new BorderLayout());
        fimLinha.setOpaque(false);
        fimLinha.add(apagar, BorderLayout.NORTH);
        linha.add(esquerda, BorderLayout.WEST);
        linha.add(centro, BorderLayout.CENTER);
        linha.add(fimLinha, BorderLayout.EAST);
        linha.setAlignmentX(Component.LEFT_ALIGNMENT);
        linha.setMaximumSize(new Dimension(Integer.MAX_VALUE, linha.getPreferredSize().height + 40));

        camposFuncao.add(campo);
        nomesFuncao.add(nome);
        derivadasFuncao.add(derivada);
        linhasFuncao.add(linha);
        listaFuncoes.add(linha);
        if (ultimoCampoFuncao[0] == null) ultimoCampoFuncao[0] = campo;
        if (est.cartao != null) aplicarEstiloEm(linha);
        listaFuncoes.revalidate();
        listaFuncoes.repaint();
        SwingUtilities.invokeLater(() -> {
            if (scrollFuncoes != null) linha.scrollRectToVisible(new Rectangle(0, 0, linha.getWidth(), linha.getHeight() + 60));
        });
        grafico.atualizar();
        return campo;
    }

    // tira uma função; as de baixo sobem e mudam de nome (como na NumWorks). Fica sempre pelo menos uma.
    private void apagarFuncao(JTextField campo) {
        int i = camposFuncao.indexOf(campo);
        if (i < 0) return;
        if (camposFuncao.size() == 1) { campo.setText(""); campo.requestFocusInWindow(); return; }
        listaFuncoes.remove(linhasFuncao.get(i));
        camposFuncao.remove(i);
        nomesFuncao.remove(i);
        derivadasFuncao.remove(i);
        linhasFuncao.remove(i);
        for (int j = 0; j < nomesFuncao.size(); j++) {
            nomesFuncao.get(j).setText(nomeFuncao(j) + "(x) =");
            nomesFuncao.get(j).setForeground(corFuncao(j));
        }
        if (ultimoCampoFuncao[0] == campo) ultimoCampoFuncao[0] = camposFuncao.get(Math.max(0, i - 1));
        if (grafico.curva == i) grafico.curva = -1;
        else if (grafico.curva > i) grafico.curva--;
        if (funcaoTabela >= i && funcaoTabela > 0) funcaoTabela--;
        for (int p = 0; p < N_PLOTS; p++) {
            if (plotFuncao[p] == i) plotFuncao[p] = -1;
            else if (plotFuncao[p] > i) plotFuncao[p]--;
        }
        if (funcaoY == i) funcaoY = -1;
        else if (funcaoY > i) funcaoY--;
        listaFuncoes.revalidate();
        listaFuncoes.repaint();
        grafico.atualizar();
        camposFuncao.get(Math.max(0, i - 1)).requestFocusInWindow();
    }

    // ===================== TABELA DE VALORES =====================
    // como a "Tabela" da NumWorks: x de 0 a 10 por defeito e uma linha em branco no fim
    // para o utilizador escrever o x que quiser (aceita contas, ex.: pi/2).
    // Mudar um x da tabela altera essa linha; apagar o x tira a linha.
    private JPanel construirTabelaValores() {
        for (int i = 0; i <= 10; i++) xsTabela.add((double) i);
        modeloValores = new ModeloValores();
        tabelaValores = new JTable(modeloValores);
        tabelaValores.setFillsViewportHeight(true);
        tabelaValores.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelaValores.setCellSelectionEnabled(true);
        tabelaValores.getTableHeader().setReorderingAllowed(false);
        tabelaValores.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        tabelaValores.setShowVerticalLines(true);
        tabelaValores.setShowHorizontalLines(false);
        tabelaValores.setIntercellSpacing(new Dimension(1, 0));
        tabelaValores.setDefaultRenderer(Object.class, new RenderValores());
        tabelaValores.getTableHeader().setDefaultRenderer(new RenderCabecalhoValores());

        // apagar uma linha com Delete
        tabelaValores.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "apagarLinha");
        // no teclado do Mac a tecla "delete" é o Backspace
        if (Plataforma.MAC) tabelaValores.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0), "apagarLinha");
        tabelaValores.getActionMap().put("apagarLinha", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int r = tabelaValores.getSelectedRow();
                if (r >= 0 && r < xsTabela.size()) modeloValores.setValueAt("", r, 0);
            }
        });

        scrollValores = new JScrollPane(tabelaValores);
        scrollValores.getVerticalScrollBar().setUnitIncrement(16);
        estiloTabelaValores();

        // escolher a função a calcular: um botão por função (os botões refazem-se quando há funções novas)
        escolhaFuncaoTabela = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        escolhaFuncaoTabela.setOpaque(false);

        // "→ Listas": x e f(x) passam para as listas, para se juntarem pontos e a função se ajustar
        btnParaListas = new Botao(true);
        btnParaListas.setFocusable(false);
        btnParaListas.addActionListener(e -> paraListas(btnParaListas));
        JPanel topo = new JPanel(new BorderLayout());
        topo.setOpaque(false);
        topo.add(escolhaFuncaoTabela, BorderLayout.CENTER);
        topo.add(btnParaListas, BorderLayout.EAST);

        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.add(topo, BorderLayout.NORTH);
        p.add(scrollValores, BorderLayout.CENTER);
        return p;
    }

    // botão da função escolhida pintado com a cor dela; funções vazias ficam desligadas
    private void marcarFuncaoTabela() {
        if (escolhaFuncaoTabela == null || grafico == null) return;
        // um botão por função
        while (botoesFuncaoTabela.size() < grafico.funcoes.size()) {
            final int n = botoesFuncaoTabela.size();
            Botao b = new Botao(true);
            b.setFocusable(false);
            b.addActionListener(e -> {
                funcaoTabela = n;
                modeloValores.atualizar();
                selecionarLinhaEmBranco();
            });
            botoesFuncaoTabela.add(b);
            escolhaFuncaoTabela.add(b);
        }
        while (botoesFuncaoTabela.size() > grafico.funcoes.size()) {
            escolhaFuncaoTabela.remove(botoesFuncaoTabela.remove(botoesFuncaoTabela.size() - 1));
        }
        escolhaFuncaoTabela.revalidate();
        if (est.cartao == null) return;
        if (btnParaListas != null) {
            btnParaListas.setText("→ " + textoListas(0));
            btnParaListas.setToolTipText(textoListas(4));
            btnParaListas.setFont(new Font(est.fonte, Font.BOLD, est.tamanho));
            boolean ha = funcaoTabela < grafico.funcoes.size() && grafico.funcoes.get(funcaoTabela) != null;
            btnParaListas.setEnabled(ha);
            btnParaListas.setBackground(est.campo);
            btnParaListas.setForeground(ha ? est.texto : misturar(est.texto, est.cartao, 0.6f));
        }
        for (int i = 0; i < botoesFuncaoTabela.size(); i++) {
            Botao b = botoesFuncaoTabela.get(i);
            b.setText(nomeFuncao(i) + "(x)");
            boolean existe = grafico.funcoes.get(i) != null;
            b.setEnabled(existe);
            b.setFont(new Font(est.fonte, Font.BOLD, est.tamanho));
            if (i == funcaoTabela && existe) {
                b.setBackground(corFuncao(i));
                b.setForeground(Color.WHITE);
            } else {
                b.setBackground(est.campo);
                b.setForeground(existe ? corFuncao(i) : misturar(est.texto, est.cartao, 0.6f));
            }
            b.repaint();
        }
    }

    // 0 = expressões, 1 = gráfico, 2 = tabela
    private void mostrarVistaFuncoes(int vista) {
        // um valor ainda a ser escrito nas listas conta (os separadores não tiram o foco da tabela)
        if (tabelaListas != null && tabelaListas.isEditing()) tabelaListas.getCellEditor().stopCellEditing();
        vistaFuncoes = vista;
        vendoTabela = vista == 2;
        cartoesFuncoes.show(vistasFuncoes, vista == 0 ? "expressoes" : vista == 1 ? "grafico" : vista == 2 ? "tabela" : "listas");
        if (t != null) dicas.get(1).setText(vista == 3 ? textoListas(1) : t.get(vendoTabela ? "funcTableHint" : "funcHint"));
        marcarVistaFuncoes();
        if (vista == 3) {
            marcarPlots();
            SwingUtilities.invokeLater(() -> {
                int c = Math.max(0, tabelaListas.getSelectedColumn());
                tabelaListas.changeSelection(listas.get(c).size(), c, false, false);
                tabelaListas.requestFocusInWindow();
            });
        } else if (vista == 2) {
            if (tabelaValores.isEditing()) tabelaValores.getCellEditor().stopCellEditing();
            modeloValores.atualizar();
            selecionarLinhaEmBranco();
        } else if (vista == 1) {
            guardarFuncoes();
            // como o "Auto" da NumWorks: ao abrir o gráfico com funções novas, a vista ajusta-se a elas
            if (grafico.precisaAuto) SwingUtilities.invokeLater(grafico::autoAjustar);
            grafico.requestFocusInWindow();
        } else {
            JTextField c = ultimoCampoFuncao[0] != null ? ultimoCampoFuncao[0] : camposFuncao.get(0);
            c.requestFocusInWindow();
        }
    }

    private void marcarVistaFuncoes() {
        Botao[] sep = {btnVerExpressoes, btnVerGrafico, btnVerTabela, btnVerListas};
        for (int i = 0; i < 4; i++) {
            sep[i].putClientProperty("tecla", i == vistaFuncoes ? "ativo" : null);
            aplicarEstiloEm(sep[i]);
        }
    }

    // a linha em branco fica escolhida: é só escrever o x e carregar Enter
    private void selecionarLinhaEmBranco() {
        SwingUtilities.invokeLater(() -> {
            int r = xsTabela.size();
            tabelaValores.changeSelection(r, 0, false, false);
            tabelaValores.requestFocusInWindow();
        });
    }

    private void estiloTabelaValores() {
        if (tabelaValores == null || est.cartao == null) return;   // o tema ainda não chegou
        Font f = new Font(est.fonte, Font.PLAIN, est.tamanho);
        tabelaValores.setFont(f);
        tabelaValores.setRowHeight(est.tamanho + 16);
        tabelaValores.setBackground(est.cartao);
        tabelaValores.setForeground(est.texto);
        tabelaValores.setGridColor(misturar(est.cartao, est.texto, 0.12f));
        tabelaValores.getTableHeader().setFont(new Font(est.fonte, Font.BOLD, est.tamanho));
        tabelaValores.getTableHeader().setPreferredSize(new Dimension(10, est.tamanho + 18));
        JTextField editor = new JTextField();
        editor.setFont(f);
        editor.setHorizontalAlignment(JTextField.CENTER);
        editor.setBackground(est.campo);
        editor.setForeground(est.texto);
        editor.setCaretColor(est.texto);
        editor.setBorder(BorderFactory.createLineBorder(est.destaque, 2));
        DefaultCellEditor ed = new DefaultCellEditor(editor);
        ed.setClickCountToStart(1);
        tabelaValores.setDefaultEditor(Object.class, ed);
        if (scrollValores != null) {
            scrollValores.getViewport().setBackground(est.cartao);
            scrollValores.setBorder(BorderFactory.createLineBorder(est.borda));
        }
        tabelaValores.repaint();
    }

    // valor arredondado a 10 algarismos (como no resto da calculadora)
    private static String valorTabela(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "—";
        if (v == 0) return "0";
        double r = new java.math.BigDecimal(v).round(new java.math.MathContext(10)).doubleValue();
        return Calculadora.formatar(Math.abs(r) < 1e-12 ? 0 : r);
    }


    // ===================== LISTAS (como o STAT › EDIT da TI-84) =====================
    private JPanel construirListas() {
        for (int i = 0; i < N_LISTAS; i++) listas.add(new ArrayList<>());
        modeloListas = new ModeloListas();
        // como no Excel: um quadradinho no canto do último valor da lista; arrastá-lo continua os números
        tabelaListas = new JTable(modeloListas) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Rectangle q = quadradoPreencher();
                if (q == null) return;
                Graphics2D g2 = (Graphics2D) g.create();
                int c = getSelectedColumn();
                if (alvoPreencher > listas.get(c).size() - 1) {
                    // pré-visualização das células que vão ser preenchidas
                    Rectangle a = getCellRect(listas.get(c).size(), c, true), b = getCellRect(alvoPreencher, c, true);
                    g2.setColor(est.destaque);
                    g2.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{5, 4}, 0));
                    g2.drawRect(a.x + 1, a.y + 1, a.width - 3, b.y + b.height - a.y - 3);
                }
                // a célula escolhida já é da cor de destaque: o quadradinho fica branco com contorno
                g2.setColor(est.destaqueTexto);
                g2.fillRect(q.x, q.y, q.width, q.height);
                g2.setColor(misturar(est.destaque, Color.BLACK, 0.45f));
                g2.drawRect(q.x - 1, q.y - 1, q.width + 1, q.height + 1);
                g2.dispose();
            }
        };
        tabelaListas.setFillsViewportHeight(true);
        tabelaListas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelaListas.setCellSelectionEnabled(true);
        tabelaListas.getTableHeader().setReorderingAllowed(false);
        tabelaListas.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        tabelaListas.setShowVerticalLines(true);
        tabelaListas.setShowHorizontalLines(false);
        tabelaListas.setIntercellSpacing(new Dimension(1, 0));
        tabelaListas.setDefaultRenderer(Object.class, new RenderListas());
        tabelaListas.getTableHeader().setDefaultRenderer(new RenderCabecalhoListas());

        // Delete apaga o valor (os de baixo sobem, como na TI-84)
        tabelaListas.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "apagarValor");
        if (Plataforma.MAC) tabelaListas.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0), "apagarValor");
        tabelaListas.getActionMap().put("apagarValor", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int r = tabelaListas.getSelectedRow(), c = tabelaListas.getSelectedColumn();
                if (c >= 0 && r >= 0 && r < listas.get(c).size()) modeloListas.setValueAt("", r, c);
            }
        });

        instalarPreencher();
        scrollListas = new JScrollPane(tabelaListas);
        scrollListas.getVerticalScrollBar().setUnitIncrement(16);

        // Plot1…Plot3 (um por linha): ligar/desligar, lista do x, lista do y, tipo (pontos ou linha),
        // regressão e, à frente, a equação com r²
        JPanel plots = new JPanel();
        plots.setLayout(new BoxLayout(plots, BoxLayout.Y_AXIS));
        plots.setOpaque(false);
        // uma só linha com os três plots; por baixo, as equações das regressões (só ocupam espaço se houver)
        JPanel linhaPlots = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        linhaPlots.setOpaque(false);
        linhaPlots.setAlignmentX(Component.LEFT_ALIGNMENT);
        linhaEquacoes = new JPanel(new FlowLayout(FlowLayout.LEFT, 24, 0));
        linhaEquacoes.setOpaque(false);
        linhaEquacoes.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (int p = 0; p < N_PLOTS; p++) {
            final int n = p;
            Botao liga = new Botao(true), bx = new Botao(true), by = new Botao(true), tipo = new Botao(true), reg = new Botao(true);
            for (Botao b : new Botao[]{liga, bx, by, tipo, reg}) b.setFocusable(false);
            reg.addActionListener(e -> escolherRegressao(reg, n));
            liga.addActionListener(e -> { plotLigado[n] = !plotLigado[n]; dadosMudaram(); });
            bx.addActionListener(e -> escolherLista(bx, n, true));
            by.addActionListener(e -> { if (plotTipo[n] >= 2) escolherFreq(by, n); else escolherLista(by, n, false); });
            tipo.addActionListener(e -> escolherTipoPlot(tipo, n));
            botoesPlot[n] = new Botao[]{liga, bx, by, tipo, reg};
            if (p > 0) linhaPlots.add(Box.createHorizontalStrut(12));        // espaço entre os três plots
            for (Botao b : botoesPlot[n]) linhaPlots.add(b);
            lblReg[n] = new JLabel(" ");
            linhaEquacoes.add(lblReg[n]);
        }
        plots.add(linhaPlots);
        plots.add(Box.createVerticalStrut(6));
        plots.add(linhaEquacoes);
        estiloTabelaListas();
        marcarPlots();

        // estatísticas da lista escolhida (como o 1-Var Stats da TI-84)
        lblEstatLista = new JLabel(" ");
        tabelaListas.getColumnModel().getSelectionModel().addListSelectionListener(e -> atualizarEstatLista());
        tabelaListas.getSelectionModel().addListSelectionListener(e -> atualizarEstatLista());

        JPanel pn = new JPanel(new BorderLayout(0, 8));
        pn.setOpaque(false);
        pn.add(plots, BorderLayout.NORTH);
        pn.add(scrollListas, BorderLayout.CENTER);
        pn.add(lblEstatLista, BorderLayout.SOUTH);
        return pn;
    }

    private void escolherLista(Botao origem, int plot, boolean eixoX) {
        JPopupMenu menu = novoMenu();
        for (int i = 0; i < N_LISTAS; i++) {
            final int l = i;
            JMenuItem item = itemTema(new JMenuItem(nomeLista(i) + "   (" + listas.get(i).size() + ")"));
            item.setFont(new Font(est.fonte, (eixoX ? plotX[plot] : plotY[plot]) == i ? Font.BOLD : Font.PLAIN, est.tamanho));
            item.addActionListener(e -> {
                if (eixoX) plotX[plot] = l; else plotY[plot] = l;
                plotLigado[plot] = true;
                dadosMudaram();
            });
            menu.add(item);
        }
        menu.show(origem, 0, origem.getHeight());
    }

    // as listas ou os plots mudaram: o gráfico redesenha-se e ajusta a vista da próxima vez que se abrir
    private void dadosMudaram() {
        for (int p = 0; p < N_PLOTS; p++) {
            calcularRegressao(p);
            limparCoeficientes(p);
        }
        for (int p = 0; p < N_PLOTS; p++) {
            int fn = plotFuncao[p];
            if (fn < 0) continue;
            if (plotReg[p] == 0 || fn >= camposFuncao.size()) { plotFuncao[p] = -1; continue; }   // sem modelo, deixa de seguir
            double[] c = coefReg[p];
            if (c == null || iguais(c, coefLigado[p])) continue;
            coefLigado[p] = c.clone();
            String expr = expressaoRegressao(plotReg[p], c);
            if (expr == null) continue;
            aEscreverFuncao = true;
            try { camposFuncao.get(fn).setText(expr); } finally { aEscreverFuncao = false; }
        }
        marcarPlots();
        atualizarEstatLista();
        if (grafico != null) { grafico.precisaAuto = true; grafico.repaint(); }
    }




    // ---------- quadradinho de preencher (como no Excel) ----------
    // só aparece no último valor da coluna escolhida
    private Rectangle quadradoPreencher() {
        if (tabelaListas == null || est.destaque == null) return null;
        int c = tabelaListas.getSelectedColumn(), r = tabelaListas.getSelectedRow();
        if (c < 0 || r < 0 || tabelaListas.isEditing()) return null;
        int n = listas.get(c).size();
        if (n == 0 || r != n - 1) return null;
        Rectangle cel = tabelaListas.getCellRect(r, c, true);
        return new Rectangle(cel.x + cel.width - 8, cel.y + cel.height - 8, 7, 7);
    }

    private boolean sobreQuadrado(Point p) {
        Rectangle q = quadradoPreencher();
        if (q == null) return false;
        q.grow(4, 4);
        return q.contains(p);
    }

    private void instalarPreencher() {
        java.awt.event.MouseAdapter m = new java.awt.event.MouseAdapter() {
            boolean aArrastar;
            @Override public void mousePressed(java.awt.event.MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e) || !sobreQuadrado(e.getPoint())) return;
                int c = tabelaListas.getSelectedColumn();
                e.consume();                                      // a tabela não começa a editar
                if (e.getClickCount() == 2) { preencher(c, linhaFinalDuploClique(c)); return; }
                aArrastar = true;
                alvoPreencher = listas.get(c).size() - 1;
            }
            @Override public void mouseDragged(java.awt.event.MouseEvent e) {
                if (!aArrastar) return;
                e.consume();
                int r = tabelaListas.rowAtPoint(new Point(e.getX(), Math.max(0, e.getY())));
                if (r < 0) r = tabelaListas.getRowCount() - 1;
                // ao passar do fim, a tabela cresce para se poder continuar a arrastar
                int c = tabelaListas.getSelectedColumn();
                int min = listas.get(c).size() - 1;
                if (e.getY() > tabelaListas.getHeight() - 4) r = Math.max(r, alvoPreencher + 1);
                alvoPreencher = Math.max(min, r);
                tabelaListas.scrollRectToVisible(tabelaListas.getCellRect(alvoPreencher, c, true));
                tabelaListas.repaint();
            }
            @Override public void mouseReleased(java.awt.event.MouseEvent e) {
                if (!aArrastar) return;
                e.consume();
                aArrastar = false;
                int c = tabelaListas.getSelectedColumn(), alvo = alvoPreencher;
                alvoPreencher = -1;
                preencher(c, alvo);
            }
            @Override public void mouseMoved(java.awt.event.MouseEvent e) {
                tabelaListas.setCursor(sobreQuadrado(e.getPoint()) ? Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR) : Cursor.getDefaultCursor());
            }
        };
        // o nosso tem de vir antes dos da tabela, para poder impedir a edição
        java.awt.event.MouseListener[] antes = tabelaListas.getMouseListeners();
        java.awt.event.MouseMotionListener[] antesM = tabelaListas.getMouseMotionListeners();
        for (java.awt.event.MouseListener l : antes) tabelaListas.removeMouseListener(l);
        for (java.awt.event.MouseMotionListener l : antesM) tabelaListas.removeMouseMotionListener(l);
        tabelaListas.addMouseListener(m);
        tabelaListas.addMouseMotionListener(m);
        for (java.awt.event.MouseListener l : antes) tabelaListas.addMouseListener(l);
        for (java.awt.event.MouseMotionListener l : antesM) tabelaListas.addMouseMotionListener(l);
    }

    // duplo clique: até ao tamanho da lista do x do plot (ou da maior das outras listas)
    private int linhaFinalDuploClique(int c) {
        int n = 0;
        for (int p = 0; p < N_PLOTS; p++) if (plotY[p] == c && plotX[p] != c) n = Math.max(n, listas.get(plotX[p]).size());
        if (n == 0) for (int i = 0; i < N_LISTAS; i++) if (i != c) n = Math.max(n, listas.get(i).size());
        return n - 1;
    }

    // junta valores à lista c até à linha alvo
    private void preencher(int c, int alvo) {
        ArrayList<Double> l = listas.get(c);
        int n = l.size(), quantos = alvo - (n - 1);
        if (n == 0 || quantos <= 0) { tabelaListas.repaint(); return; }
        double[] novos = continuar(c, quantos);
        if (novos == null) { Toolkit.getDefaultToolkit().beep(); tabelaListas.repaint(); return; }
        for (double v : novos) if (finito(v)) l.add(v); else break;
        modeloListas.fireTableDataChanged();
        dadosMudaram();
        int ult = l.size() - 1;
        SwingUtilities.invokeLater(() -> tabelaListas.changeSelection(ult, c, false, false));
    }

    // os próximos valores da lista c
    private double[] continuar(int c, int quantos) {
        ArrayList<Double> l = listas.get(c);
        int n = l.size();
        double[] r = new double[quantos];
        // 1) é o y de um plot com regressão: usa a regressão nos x da outra lista
        for (int p = 0; p < N_PLOTS; p++) {
            if (plotY[p] != c || plotX[p] == c || plotReg[p] == 0 || coefReg[p] == null) continue;
            ArrayList<Double> xs = listas.get(plotX[p]);
            if (xs.size() <= n) continue;
            int k = Math.min(quantos, xs.size() - n);
            double[] v = new double[k];
            for (int i = 0; i < k; i++) v[i] = limparNumero(valorRegressao(p, xs.get(n + i)));
            return v;
        }
        // 2) um só valor: conta de 1 em 1
        if (n == 1) {
            for (int i = 0; i < quantos; i++) r[i] = l.get(0) + i + 1;
            return r;
        }
        double[] a = new double[n];
        for (int i = 0; i < n; i++) a[i] = l.get(i);
        // 3) progressão aritmética (diferenças iguais)
        if (ordemDiferencas(a) == 1) return extrapolar(a, 1, quantos);
        // 4) progressão geométrica (razão igual): 2, 4, 8, 16…
        if (n >= 3 && a[n - 2] != 0) {
            double razao = a[n - 1] / a[n - 2];
            boolean geo = true;
            for (int i = 1; i < n && geo; i++) geo = a[i - 1] != 0 && Math.abs(a[i] / a[i - 1] - razao) <= 1e-9 * Math.max(1, Math.abs(razao));
            if (geo) {
                double v = a[n - 1];
                for (int i = 0; i < quantos; i++) { v *= razao; r[i] = limparNumero(v); }
                return r;
            }
        }
        // 5) polinómio (diferenças de 2.ª, 3.ª ou 4.ª ordem iguais): 60, 240, 540…
        int k = ordemDiferencas(a);
        if (k > 1) return extrapolar(a, k, quantos);
        // 6) sem padrão: segue a tendência dos dois últimos
        return extrapolar(new double[]{a[n - 2], a[n - 1]}, 1, quantos);
    }

    // a menor ordem k (1 a 4) em que as diferenças são todas iguais, ou -1
    private static int ordemDiferencas(double[] a) {
        double[] d = a.clone();
        double escala = 0;
        for (double v : a) escala = Math.max(escala, Math.abs(v));
        // para a ordem k são precisos pelo menos k + 2 valores (duas diferenças de ordem k para comparar)
        for (int k = 1; k <= 4 && a.length >= k + 2; k++) {
            double[] e = new double[d.length - 1];
            for (int i = 0; i < e.length; i++) e[i] = d[i + 1] - d[i];
            d = e;
            boolean iguais = true;
            for (int i = 1; i < d.length && iguais; i++) iguais = Math.abs(d[i] - d[0]) <= 1e-9 * Math.max(1, escala);
            if (iguais) return k;
        }
        return -1;
    }

    // continua a sequência mantendo as diferenças de ordem k constantes
    private static double[] extrapolar(double[] a, int k, int quantos) {
        double[][] t = new double[k + 1][];
        t[0] = a.clone();
        for (int j = 1; j <= k; j++) {
            t[j] = new double[t[j - 1].length - 1];
            for (int i = 0; i < t[j].length; i++) t[j][i] = t[j - 1][i + 1] - t[j - 1][i];
        }
        double[] ult = new double[k + 1];
        for (int j = 0; j <= k; j++) ult[j] = t[j][t[j].length - 1];
        double[] r = new double[quantos];
        for (int q = 0; q < quantos; q++) {
            for (int j = k - 1; j >= 0; j--) ult[j] += ult[j + 1];
            r[q] = limparNumero(ult[0]);
        }
        return r;
    }

    // tira o ruído das contas (0.30000000000000004 → 0.3)
    private static double limparNumero(double v) {
        if (!finito(v) || v == 0) return v;
        return new java.math.BigDecimal(v).round(new java.math.MathContext(12)).doubleValue();
    }

    // nos polinómios, coeficientes que são só ruído das contas (1E-12) passam a 0
    private void limparCoeficientes(int p) {
        int m = plotReg[p];
        double[] c = coefReg[p];
        if (c == null || !(m == 1 || m == 2 || m == 3 || m == 8)) return;
        double maior = 0;
        for (double v : c) maior = Math.max(maior, Math.abs(v));
        for (int i = 0; i < c.length; i++) if (Math.abs(c[i]) < 1e-9 * maior) c[i] = 0;
    }

    // ---------- Tabela → Listas ----------
    private void paraListas(Component origem) {
        if (tabelaValores.isEditing()) tabelaValores.getCellEditor().stopCellEditing();
        int fn = funcaoTabela;
        if (fn >= grafico.funcoes.size() || grafico.funcoes.get(fn) == null) { Toolkit.getDefaultToolkit().beep(); return; }
        // o plot que já segue esta função volta a ser usado, com as mesmas listas
        for (int p = 0; p < N_PLOTS; p++) {
            if (plotFuncao[p] == fn) { enviarParaListas(fn, p, plotX[p], plotY[p]); return; }
        }
        int[] livres = new int[2];
        int k = 0;
        for (int i = 0; i < N_LISTAS && k < 2; i++) if (listas.get(i).isEmpty()) livres[k++] = i;
        if (k == 2) { enviarParaListas(fn, plotLivre(), livres[0], livres[1]); return; }
        // não há duas listas vazias: pergunta quais substituir
        JPopupMenu menu = novoMenu();
        JMenuItem titulo = itemTema(new JMenuItem(textoListas(5)));
        titulo.setEnabled(false);
        titulo.setFont(new Font(est.fonte, Font.ITALIC, est.tamanho));
        menu.add(titulo);
        for (int i = 0; i + 1 < N_LISTAS; i += 2) {
            final int a = i, b = i + 1;
            JMenuItem item = itemTema(new JMenuItem(nomeLista(a) + ", " + nomeLista(b) + "   (" + listas.get(a).size() + ", " + listas.get(b).size() + ")"));
            item.setFont(new Font(est.fonte, Font.PLAIN, est.tamanho));
            item.addActionListener(e -> enviarParaListas(fn, plotLivre(), a, b));
            menu.add(item);
        }
        menu.show(origem, 0, origem.getHeight());
    }

    // o primeiro plot desligado e sem função; senão o primeiro sem função; senão o Plot1
    private int plotLivre() {
        for (int p = 0; p < N_PLOTS; p++) if (!plotLigado[p] && plotFuncao[p] < 0) return p;
        for (int p = 0; p < N_PLOTS; p++) if (plotFuncao[p] < 0) return p;
        return 0;
    }

    private void enviarParaListas(int fn, int p, int lx, int ly) {
        Calculadora.Expressao f = grafico.funcoes.get(fn);
        ArrayList<Double> xs = listas.get(lx), ys = listas.get(ly);
        xs.clear();
        ys.clear();
        for (double x : xsTabela) {
            double y = f.valor(x);
            if (!finito(y)) continue;
            xs.add(x);
            ys.add(y);
        }
        plotX[p] = lx;
        plotY[p] = ly;
        plotLigado[p] = true;
        plotTipo[p] = 0;
        for (int q = 0; q < N_PLOTS; q++) if (plotFuncao[q] == fn) plotFuncao[q] = -1;
        plotReg[p] = detectarModelo(p, camposFuncao.get(fn).getText());
        calcularRegressao(p);
        limparCoeficientes(p);
        plotFuncao[p] = fn;
        coefLigado[p] = coefReg[p] == null ? null : coefReg[p].clone();   // a função original fica como está
        dadosMudaram();
        modeloListas.fireTableDataChanged();
        mostrarVistaFuncoes(3);
        SwingUtilities.invokeLater(() -> {
            tabelaListas.changeSelection(listas.get(lx).size(), lx, false, false);
            tabelaListas.requestFocusInWindow();
        });
    }

    // o modelo de regressão que descreve a função: o mais simples que passa por todos os pontos
    // (se nenhum passar, o que fica mais perto)
    private int detectarModelo(int p, String texto) {
        String t = texto.toLowerCase().replace(" ", "");
        boolean temE = t.contains("e^") || t.contains("exp");
        // y = a·eᵇˣ e y = a·bˣ são a mesma curva: fica a forma parecida com a que foi escrita
        int[] ordem = temE ? new int[]{7, 1, 2, 3, 8, 4, 5, 6, 10, 11} : new int[]{7, 1, 2, 3, 8, 9, 5, 6, 10, 11};
        int melhor = 2;
        double melhorR2 = Double.NEGATIVE_INFINITY;
        for (int m : ordem) {
            plotReg[p] = m;
            calcularRegressao(p);
            double r2 = r2Reg[p];
            if (coefReg[p] == null || !finito(r2)) continue;
            if (r2 > 1 - 1e-9) return m;
            if (r2 > melhorR2 + 1e-9) { melhorR2 = r2; melhor = m; }
        }
        return melhor;
    }

    private static boolean iguais(double[] a, double[] b) {
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (Math.abs(a[i] - b[i]) > 1e-12 * Math.max(1, Math.abs(a[i]))) return false;
        return true;
    }

    // número para escrever na função (7 algarismos significativos, sem ruído)
    private static String numero(double v) {
        if (Math.abs(v) < 1e-12) return "0";
        return new java.math.BigDecimal(v).round(new java.math.MathContext(7)).stripTrailingZeros().toPlainString();
    }

    // a·termo com o sinal certo: primeiro termo "2x²", os seguintes " - 3x"
    private static void termo(StringBuilder b, double c, String t) {
        String n = numero(Math.abs(c));
        if (n.equals("0")) return;
        boolean primeiro = b.length() == 0;
        if (c < 0) b.append(primeiro ? "-" : " - ");
        else if (!primeiro) b.append(" + ");
        if (t.isEmpty()) b.append(n);
        else b.append(n.equals("1") ? "" : n).append(t);
    }

    // a regressão escrita como função da calculadora
    private String expressaoRegressao(int m, double[] c) {
        StringBuilder b = new StringBuilder();
        switch (m) {
            case 1: termo(b, c[0], "x"); termo(b, c[1], ""); break;
            case 7: termo(b, c[0], "x"); break;
            case 2: termo(b, c[0], "x^2"); termo(b, c[1], "x"); termo(b, c[2], ""); break;
            case 3: termo(b, c[0], "x^3"); termo(b, c[1], "x^2"); termo(b, c[2], "x"); termo(b, c[3], ""); break;
            case 8: termo(b, c[0], "x^4"); termo(b, c[1], "x^3"); termo(b, c[2], "x^2"); termo(b, c[3], "x"); termo(b, c[4], ""); break;
            case 4: return numero(c[0]) + "*e^(" + numero(c[1]) + "x)";
            case 5: termo(b, c[0], ""); termo(b, c[1], "ln(x)"); break;
            case 6: return numero(c[0]) + "*x^(" + numero(c[1]) + ")";
            case 9: return numero(c[0]) + "*" + numero(c[1]) + "^x";
            case 10: {
                // com a calculadora em graus, o seno recebe graus
                double k = motor.isGraus() ? 180 / Math.PI : 1;
                StringBuilder dentro = new StringBuilder();
                termo(dentro, c[1] * k, "x");
                termo(dentro, c[2] * k, "");
                termo(b, c[0], "sin(" + dentro + ")");
                termo(b, c[3], "");
                break;
            }
            case 11: return numero(c[2]) + "/(1 + " + numero(c[0]) + "*e^(" + numero(-c[1]) + "x))";
            default: return null;
        }
        return b.length() == 0 ? "0" : b.toString();
    }

    // menu dos modelos: barra de pesquisa pequena em cima e lista com scroll
    private void escolherRegressao(Botao origem, int plot) {
        JPopupMenu menu = novoMenu();
        menu.setLayout(new BorderLayout());
        String cinza = String.format("#%06x", misturar(est.texto, est.cartao, 0.45f).getRGB() & 0xffffff);
        Font fonte = new Font(est.fonte, Font.PLAIN, est.tamanho);

        String dica = "🔍  " + textoListas(2);
        // texto de ajuda dentro da barra enquanto está vazia
        JTextField pesquisa = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setFont(getFont().deriveFont(Font.ITALIC));
                    g2.setColor(misturar(est.texto, est.campo, 0.5f));
                    Insets in = getInsets();
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(dica, in.left + 2, in.top + fm.getAscent() + (getHeight() - in.top - in.bottom - fm.getHeight()) / 2);
                    g2.dispose();
                }
            }
        };
        pesquisa.setFont(fonte);
        pesquisa.setBackground(est.campo);
        pesquisa.setForeground(est.texto);
        pesquisa.setCaretColor(est.texto);
        pesquisa.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, est.borda),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        DefaultListModel<Integer> modelo = new DefaultListModel<>();
        JList<Integer> lista = new JList<>(modelo);
        lista.setBackground(est.cartao);
        lista.setForeground(est.texto);
        lista.setSelectionBackground(misturar(est.destaque, est.cartao, 0.35f));
        lista.setSelectionForeground(est.texto);
        lista.setCellRenderer((l, v, idx, sel, foco) -> {
            JLabel r = new JLabel(v == 0 ? "—" : "<html>" + nomeModelo(v) + "&nbsp;&nbsp;&nbsp;<font color='" + cinza + "'>"
                    + MODELOS_REG[v] + "</font></html>");
            r.setFont(new Font(est.fonte, plotReg[plot] == v ? Font.BOLD : Font.PLAIN, est.tamanho));
            r.setOpaque(true);
            r.setBackground(sel ? l.getSelectionBackground() : est.cartao);
            r.setForeground(est.texto);
            r.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            return r;
        });
        JLabel vazio = new JLabel(textoListas(3));
        vazio.setFont(fonte.deriveFont(Font.ITALIC));
        vazio.setForeground(misturar(est.texto, est.cartao, 0.45f));
        vazio.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        Runnable filtrar = () -> {
            String q = semAcentos(pesquisa.getText().trim());
            modelo.clear();
            for (int i : ORDEM_REG) {
                String alvo = semAcentos((i == 0 ? "— " : nomeModelo(i) + " " + MODELOS_REG[i]));
                if (q.isEmpty() || alvo.contains(q)) modelo.addElement(i);
            }
            int sel = modelo.indexOf(plotReg[plot]);
            lista.setSelectedIndex(q.isEmpty() && sel >= 0 ? sel : (modelo.isEmpty() ? -1 : 0));
            lista.ensureIndexIsVisible(Math.max(0, lista.getSelectedIndex()));
            vazio.setVisible(modelo.isEmpty());
        };
        filtrar.run();

        // a lista fica sempre com a altura de 8 linhas; o resto vê-se com scroll
        lista.setVisibleRowCount(Math.min(8, ORDEM_REG.length));
        int largura = 0;
        for (int i : ORDEM_REG) {
            Component c = lista.getCellRenderer().getListCellRendererComponent(lista, i, 0, false, false);
            largura = Math.max(largura, c.getPreferredSize().width);
        }
        lista.setFixedCellWidth(largura + 4);
        JScrollPane scroll = new JScrollPane(lista);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(est.cartao);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        scroll.getVerticalScrollBar().setUI(new BarraFina());

        Runnable escolher = () -> {
            Integer v = lista.getSelectedValue();
            if (v == null) return;
            menu.setVisible(false);
            plotReg[plot] = v;
            if (v > 0) plotLigado[plot] = true;
            dadosMudaram();
        };
        lista.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseReleased(java.awt.event.MouseEvent e) {
                int k = lista.locationToIndex(e.getPoint());
                if (k >= 0 && lista.getCellBounds(k, k).contains(e.getPoint())) { lista.setSelectedIndex(k); escolher.run(); }
            }
        });
        lista.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent e) {
                int k = lista.locationToIndex(e.getPoint());
                if (k >= 0) lista.setSelectedIndex(k);
            }
        });
        pesquisa.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filtrar.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filtrar.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filtrar.run(); }
        });
        pesquisa.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override public void keyPressed(java.awt.event.KeyEvent e) {
                int k = lista.getSelectedIndex(), n = modelo.size();
                switch (e.getKeyCode()) {
                    case java.awt.event.KeyEvent.VK_DOWN -> { if (n > 0) lista.setSelectedIndex(Math.min(n - 1, k + 1)); }
                    case java.awt.event.KeyEvent.VK_UP -> { if (n > 0) lista.setSelectedIndex(Math.max(0, k - 1)); }
                    case java.awt.event.KeyEvent.VK_ENTER -> escolher.run();
                    case java.awt.event.KeyEvent.VK_ESCAPE -> menu.setVisible(false);
                    default -> { return; }
                }
                lista.ensureIndexIsVisible(Math.max(0, lista.getSelectedIndex()));
                e.consume();
            }
        });

        JPanel corpo = new JPanel(new BorderLayout());
        corpo.setBackground(est.cartao);
        corpo.add(scroll, BorderLayout.CENTER);
        corpo.add(vazio, BorderLayout.SOUTH);
        menu.add(pesquisa, BorderLayout.NORTH);
        menu.add(corpo, BorderLayout.CENTER);
        menu.pack();
        menu.show(origem, 0, origem.getHeight());
        SwingUtilities.invokeLater(pesquisa::requestFocusInWindow);
    }

    // barra de scroll fina com as cores do tema
    private class BarraFina extends javax.swing.plaf.basic.BasicScrollBarUI {
        @Override protected void configureScrollBarColors() { trackColor = est.cartao; thumbColor = misturar(est.texto, est.cartao, 0.3f); }
        private JButton semBotao() { JButton b = new JButton(); b.setPreferredSize(new Dimension(0, 0)); return b; }
        @Override protected JButton createDecreaseButton(int o) { return semBotao(); }
        @Override protected JButton createIncreaseButton(int o) { return semBotao(); }
        @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { g.setColor(est.cartao); g.fillRect(r.x, r.y, r.width, r.height); }
        @Override protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(isDragging ? misturar(est.texto, est.cartao, 0.55f) : thumbColor);
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 6, 6);
            g2.dispose();
        }
    }

    private static String semAcentos(String t) {
        return java.text.Normalizer.normalize(t.toLowerCase(), java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    // ---------- regressão (mínimos quadrados) ----------
    private void calcularRegressao(int p) {
        coefReg[p] = null;
        rReg[p] = Double.NaN;
        r2Reg[p] = Double.NaN;
        int m = plotReg[p];
        if (m == 0 || plotTipo[p] >= 2) return;           // histograma e caixa não têm regressão
        ArrayList<double[]> pts = pontosPlot(p);
        int grau = m <= 3 ? m : 1;
        if (m == 7) {
            // y = ax (passa pela origem): a = Σxy / Σx²
            double sxy = 0, sxx = 0;
            for (double[] pt : pts) { sxy += pt[0] * pt[1]; sxx += pt[0] * pt[0]; }
            if (pts.isEmpty() || sxx == 0) return;
            coefReg[p] = new double[]{sxy / sxx};
            double media = 0;
            for (double[] pt : pts) media += pt[1];
            media /= pts.size();
            double ssRes = 0, ssTot = 0;
            for (double[] pt : pts) {
                double f = coefReg[p][0] * pt[0];
                ssRes += (pt[1] - f) * (pt[1] - f);
                ssTot += (pt[1] - media) * (pt[1] - media);
            }
            r2Reg[p] = ssTot == 0 ? (ssRes == 0 ? 1 : Double.NaN) : 1 - ssRes / ssTot;
            return;
        }
        if (m >= 8) {
            double[] coef = ajusteEspecial(m, pts);
            if (coef == null) return;
            coefReg[p] = coef;
            r2Reg[p] = calcularR2(p, pts);
            return;
        }
        if (pts.size() < grau + 1 || (m == 1 && pts.size() < 2)) return;
        int n = pts.size();
        double[] xs = new double[n], ys = new double[n];
        for (int i = 0; i < n; i++) {
            double x = pts.get(i)[0], y = pts.get(i)[1];
            // linearizar: exponencial usa ln y; logarítmica ln x; potência ln x e ln y
            if ((m == 4 || m == 6) && y <= 0) return;
            if ((m == 5 || m == 6) && x <= 0) return;
            xs[i] = m == 5 || m == 6 ? Math.log(x) : x;
            ys[i] = m == 4 || m == 6 ? Math.log(y) : y;
        }
        double[] c = ajustePolinomio(xs, ys, grau);       // c[0] + c[1]x + c[2]x² + ...
        if (c == null) return;
        double[] coef;
        switch (m) {
            case 1: coef = new double[]{c[1], c[0]}; break;                      // a, b
            case 2: coef = new double[]{c[2], c[1], c[0]}; break;                // a, b, c
            case 3: coef = new double[]{c[3], c[2], c[1], c[0]}; break;          // a, b, c, d
            case 4: coef = new double[]{Math.exp(c[0]), c[1]}; break;            // a·e^(bx)
            case 5: coef = new double[]{c[0], c[1]}; break;                      // a + b·ln x
            default: coef = new double[]{Math.exp(c[0]), c[1]}; break;           // a·x^b
        }
        coefReg[p] = coef;
        // r² com os valores originais de y
        double media = 0;
        for (double[] pt : pts) media += pt[1];
        media /= n;
        double ssRes = 0, ssTot = 0;
        for (double[] pt : pts) {
            double f = valorRegressao(p, pt[0]);
            ssRes += (pt[1] - f) * (pt[1] - f);
            ssTot += (pt[1] - media) * (pt[1] - media);
        }
        r2Reg[p] = ssTot == 0 ? (ssRes == 0 ? 1 : Double.NaN) : 1 - ssRes / ssTot;
        if (m == 1) {
            double mx = 0;
            for (double x : xs) mx += x;
            mx /= n;
            double sxy = 0, sxx = 0, syy = 0;
            for (int i = 0; i < n; i++) {
                sxy += (xs[i] - mx) * (ys[i] - media);
                sxx += (xs[i] - mx) * (xs[i] - mx);
                syy += (ys[i] - media) * (ys[i] - media);
            }
            rReg[p] = sxx > 0 && syy > 0 ? sxy / Math.sqrt(sxx * syy) : Double.NaN;
        }
    }


    // r² = 1 − SSres / SStot, com os valores originais de y
    private double calcularR2(int p, ArrayList<double[]> pts) {
        double media = 0;
        for (double[] pt : pts) media += pt[1];
        media /= pts.size();
        double ssRes = 0, ssTot = 0;
        for (double[] pt : pts) {
            double f = valorRegressao(p, pt[0]);
            if (!finito(f)) return Double.NaN;
            ssRes += (pt[1] - f) * (pt[1] - f);
            ssTot += (pt[1] - media) * (pt[1] - media);
        }
        return ssTot == 0 ? (ssRes == 0 ? 1 : Double.NaN) : 1 - ssRes / ssTot;
    }

    private interface ModeloReg { double f(double[] c, double x); }

    static double sinusoidal(double[] c, double x) { return c[0] * Math.sin(c[1] * x + c[2]) + c[3]; }
    static double logistica(double[] c, double x) { return c[2] / (1 + c[0] * Math.exp(-c[1] * x)); }

    // quártica, exponencial a·bˣ, sinusoidal e logística
    private static double[] ajusteEspecial(int m, ArrayList<double[]> pts) {
        int n = pts.size();
        double[] xs = new double[n], ys = new double[n];
        for (int i = 0; i < n; i++) { xs[i] = pts.get(i)[0]; ys[i] = pts.get(i)[1]; }
        switch (m) {
            case 8: {                                           // ax⁴ + bx³ + cx² + dx + e
                if (n < 5) return null;
                double[] c = ajustePolinomio(xs, ys, 4);
                return c == null ? null : new double[]{c[4], c[3], c[2], c[1], c[0]};
            }
            case 9: {                                           // a·bˣ  (ln y = ln a + x·ln b)
                if (n < 2) return null;
                double[] ly = new double[n];
                for (int i = 0; i < n; i++) { if (ys[i] <= 0) return null; ly[i] = Math.log(ys[i]); }
                double[] c = ajustePolinomio(xs, ly, 1);
                return c == null ? null : new double[]{Math.exp(c[0]), Math.exp(c[1])};
            }
            case 10: {                                          // a·sin(bx + c) + d
                if (n < 4) return null;
                double[] ini = inicioSinusoidal(xs, ys);
                return ini == null ? null : levenbergMarquardt(UnifildGraph::sinusoidal, ini, xs, ys);
            }
            case 11: {                                          // c / (1 + a·e^(−bx))
                if (n < 3) return null;
                double max = -Double.MAX_VALUE;
                for (double y : ys) { if (y <= 0) return null; max = Math.max(max, y); }
                double c0 = max * 1.05;
                double[] t = new double[n];
                for (int i = 0; i < n; i++) t[i] = Math.log(c0 / ys[i] - 1);      // ln(c/y − 1) = ln a − b·x
                double[] l = ajustePolinomio(xs, t, 1);
                if (l == null) return null;
                double[] ini = {Math.exp(l[0]), -l[1], c0};
                return levenbergMarquardt(UnifildGraph::logistica, ini, xs, ys);
            }
            default: return null;
        }
    }

    // ponto de partida da sinusoidal: experimenta muitas frequências b e, para cada uma,
    // resolve A·sin(bx) + B·cos(bx) + d por mínimos quadrados; fica a melhor
    private static double[] inicioSinusoidal(double[] xs, double[] ys) {
        double[] o = xs.clone();
        java.util.Arrays.sort(o);
        double alcance = o[o.length - 1] - o[0], passoMin = Double.MAX_VALUE;
        for (int i = 1; i < o.length; i++) if (o[i] > o[i - 1]) passoMin = Math.min(passoMin, o[i] - o[i - 1]);
        if (alcance <= 0 || passoMin == Double.MAX_VALUE) return null;
        double bMin = Math.PI / alcance, bMax = Math.PI / passoMin;          // de meia onda até ao limite de Nyquist
        double[] melhor = null;
        double melhorErro = Double.MAX_VALUE;
        for (int k = 0; k <= 600; k++) {
            double b = bMin * Math.pow(bMax / bMin, k / 600.0);
            double[][] a = new double[3][4];
            for (int i = 0; i < xs.length; i++) {
                double[] v = {Math.sin(b * xs[i]), Math.cos(b * xs[i]), 1};
                for (int r = 0; r < 3; r++) {
                    for (int c = 0; c < 3; c++) a[r][c] += v[r] * v[c];
                    a[r][3] += v[r] * ys[i];
                }
            }
            double[] s = resolver(a);
            if (s == null) continue;
            double erro = 0;
            for (int i = 0; i < xs.length; i++) {
                double f = s[0] * Math.sin(b * xs[i]) + s[1] * Math.cos(b * xs[i]) + s[2];
                erro += (ys[i] - f) * (ys[i] - f);
            }
            if (erro < melhorErro) {
                melhorErro = erro;
                // A·sin + B·cos = a·sin(bx + c), com a = √(A² + B²) e c = atan2(B, A)
                melhor = new double[]{Math.hypot(s[0], s[1]), b, Math.atan2(s[1], s[0]), s[2]};
            }
        }
        return melhor;
    }

    // afina os coeficientes de um modelo não linear (Levenberg–Marquardt, com derivadas numéricas)
    private static double[] levenbergMarquardt(ModeloReg mod, double[] c0, double[] xs, double[] ys) {
        double[] c = c0.clone();
        int k = c.length, n = xs.length;
        double lambda = 1e-3, erro = somaQuadrados(mod, c, xs, ys);
        if (!finito(erro)) return null;
        for (int it = 0; it < 300; it++) {
            double[][] jac = new double[n][k];
            double[] res = new double[n];
            for (int i = 0; i < n; i++) {
                double f = mod.f(c, xs[i]);
                res[i] = ys[i] - f;
                for (int j = 0; j < k; j++) {
                    double h = 1e-7 * Math.max(1, Math.abs(c[j]));
                    double guardado = c[j];
                    c[j] = guardado + h;
                    jac[i][j] = (mod.f(c, xs[i]) - f) / h;
                    c[j] = guardado;
                }
            }
            boolean melhorou = false;
            for (int tentativa = 0; tentativa < 12 && !melhorou; tentativa++) {
                double[][] a = new double[k][k + 1];
                for (int r = 0; r < k; r++) {
                    for (int s = 0; s < k; s++) {
                        double v = 0;
                        for (int i = 0; i < n; i++) v += jac[i][r] * jac[i][s];
                        a[r][s] = v;
                    }
                    a[r][r] += lambda * Math.max(a[r][r], 1e-12);
                    double g = 0;
                    for (int i = 0; i < n; i++) g += jac[i][r] * res[i];
                    a[r][k] = g;
                }
                double[] d = resolver(a);
                if (d == null) { lambda *= 10; continue; }
                double[] novo = new double[k];
                for (int j = 0; j < k; j++) novo[j] = c[j] + d[j];
                double e = somaQuadrados(mod, novo, xs, ys);
                if (finito(e) && e < erro) {
                    double ganho = erro - e;
                    c = novo;
                    erro = e;
                    lambda = Math.max(1e-12, lambda / 10);
                    melhorou = true;
                    if (ganho < 1e-14 * Math.max(1, erro)) return c;
                } else {
                    lambda *= 10;
                }
            }
            if (!melhorou) break;
        }
        return c;
    }

    private static double somaQuadrados(ModeloReg mod, double[] c, double[] xs, double[] ys) {
        double s = 0;
        for (int i = 0; i < xs.length; i++) { double r = ys[i] - mod.f(c, xs[i]); s += r * r; }
        return s;
    }

    // sistema linear (matriz aumentada k × (k+1)) por eliminação de Gauss com pivô
    private static double[] resolver(double[][] a) {
        int k = a.length;
        for (int col = 0; col < k; col++) {
            int piv = col;
            for (int r = col + 1; r < k; r++) if (Math.abs(a[r][col]) > Math.abs(a[piv][col])) piv = r;
            if (Math.abs(a[piv][col]) < 1e-300) return null;
            double[] tmp = a[col]; a[col] = a[piv]; a[piv] = tmp;
            for (int r = 0; r < k; r++) {
                if (r == col) continue;
                double f = a[r][col] / a[col][col];
                for (int c = col; c <= k; c++) a[r][c] -= f * a[col][c];
            }
        }
        double[] res = new double[k];
        for (int i = 0; i < k; i++) {
            res[i] = a[i][k] / a[i][i];
            if (!finito(res[i])) return null;
        }
        return res;
    }

    // mínimos quadrados: equações normais resolvidas por eliminação de Gauss (com pivô)
    private static double[] ajustePolinomio(double[] xs, double[] ys, int grau) {
        int k = grau + 1;
        double[][] a = new double[k][k + 1];
        for (int i = 0; i < xs.length; i++) {
            double[] pot = new double[2 * grau + 1];
            pot[0] = 1;
            for (int j = 1; j < pot.length; j++) pot[j] = pot[j - 1] * xs[i];
            for (int r = 0; r < k; r++) {
                for (int c = 0; c < k; c++) a[r][c] += pot[r + c];
                a[r][k] += pot[r] * ys[i];
            }
        }
        for (int col = 0; col < k; col++) {
            int piv = col;
            for (int r = col + 1; r < k; r++) if (Math.abs(a[r][col]) > Math.abs(a[piv][col])) piv = r;
            if (Math.abs(a[piv][col]) < 1e-300) return null;
            double[] tmp = a[col]; a[col] = a[piv]; a[piv] = tmp;
            for (int r = 0; r < k; r++) {
                if (r == col) continue;
                double f = a[r][col] / a[col][col];
                for (int c = col; c <= k; c++) a[r][c] -= f * a[col][c];
            }
        }
        double[] res = new double[k];
        for (int i = 0; i < k; i++) {
            res[i] = a[i][k] / a[i][i];
            if (!finito(res[i])) return null;
        }
        return res;
    }

    private double valorRegressao(int p, double x) {
        double[] c = coefReg[p];
        if (c == null) return Double.NaN;
        switch (plotReg[p]) {
            case 1: return c[0] * x + c[1];
            case 2: return (c[0] * x + c[1]) * x + c[2];
            case 3: return ((c[0] * x + c[1]) * x + c[2]) * x + c[3];
            case 4: return c[0] * Math.exp(c[1] * x);
            case 5: return x > 0 ? c[0] + c[1] * Math.log(x) : Double.NaN;
            case 6: return x > 0 ? c[0] * Math.pow(x, c[1]) : Double.NaN;
            case 7: return c[0] * x;
            case 8: return (((c[0] * x + c[1]) * x + c[2]) * x + c[3]) * x + c[4];
            case 9: return c[0] * Math.pow(c[1], x);
            case 10: return sinusoidal(c, x);
            case 11: return logistica(c, x);
            default: return Double.NaN;
        }
    }

    // número curto (6 algarismos) para equações e estatísticas
    private static String curto(double v) {
        if (!finito(v)) return "—";
        if (v == 0) return "0";
        double r = new java.math.BigDecimal(v).round(new java.math.MathContext(6)).doubleValue();
        return Calculadora.formatar(Math.abs(r) < 1e-12 ? 0 : r);
    }

    // "+ 2.5" / "− 2.5"
    private static String sinal(double v) { return (v < 0 ? " − " : " + ") + curto(Math.abs(v)); }

    // a equação da regressão já com os números, e o r² (e o r na linear)
    private String textoRegressao(int p) {
        if (plotReg[p] == 0) return " ";
        double[] c = coefReg[p];
        if (c == null) return "  —";
        String eq;
        switch (plotReg[p]) {
            case 1: eq = "y = " + curto(c[0]) + "x" + sinal(c[1]); break;
            case 2: eq = "y = " + curto(c[0]) + "x²" + sinal(c[1]) + "x" + sinal(c[2]); break;
            case 3: eq = "y = " + curto(c[0]) + "x³" + sinal(c[1]) + "x²" + sinal(c[2]) + "x" + sinal(c[3]); break;
            case 4: eq = "y = " + curto(c[0]) + "·e^(" + curto(c[1]) + "x)"; break;
            case 5: eq = "y = " + curto(c[0]) + sinal(c[1]) + "·ln x"; break;
            case 7: eq = "y = " + curto(c[0]) + "x"; break;
            case 8: eq = "y = " + curto(c[0]) + "x⁴" + sinal(c[1]) + "x³" + sinal(c[2]) + "x²" + sinal(c[3]) + "x" + sinal(c[4]); break;
            case 9: eq = "y = " + curto(c[0]) + "·" + curto(c[1]) + "^x"; break;
            case 10: eq = "y = " + curto(c[0]) + "·sin(" + curto(c[1]) + "x" + sinal(c[2]) + ")" + sinal(c[3]); break;
            case 11: eq = "y = " + curto(c[2]) + " / (1 + " + curto(c[0]) + "·e^(" + curto(-c[1]) + "x))"; break;
            default: eq = "y = " + curto(c[0]) + "·x^" + curto(c[1]); break;
        }
        String r = plotReg[p] == 1 && finito(rReg[p]) ? "    r = " + curto(rReg[p]) : "";
        return "  " + eq + "    r² = " + curto(r2Reg[p]) + r;
    }

    // estatísticas de uma variável da lista escolhida; se for os dados de um histograma/caixa com
    // lista de frequências, usa-as (como o 1-Var Stats L1, L2 da TI-84)
    private void atualizarEstatLista() {
        if (lblEstatLista == null || tabelaListas == null) return;
        int c = Math.max(0, tabelaListas.getSelectedColumn());
        ArrayList<Double> l = c < listas.size() ? listas.get(c) : new ArrayList<>();
        lblEstatLista.setFont(new Font(est.fonte, Font.PLAIN, est.tamanho));
        if (est.texto != null) lblEstatLista.setForeground(est.texto);
        int comFreq = -1;
        for (int p = 0; p < N_PLOTS; p++) if (plotTipo[p] >= 2 && plotX[p] == c && plotFreq[p] >= 0 && plotFreq[p] != c) { comFreq = p; break; }
        double[][] d;
        if (comFreq >= 0) d = dadosFreq(comFreq);
        else {
            d = new double[2][l.size()];
            for (int i = 0; i < l.size(); i++) { d[0][i] = l.get(i); d[1][i] = 1; }
        }
        String nome = nomeLista(c) + (comFreq >= 0 ? ", " + nomeLista(plotFreq[comFreq]) : "");
        if (d == null || d[0].length == 0) { lblEstatLista.setText(nome + ":  n = 0"); return; }
        double[] e = estatisticas(d[0], d[1]);
        String q = e[0] >= 2 && finito(e[7]) ? "    Q₁ = " + curto(e[7]) + "    Q₃ = " + curto(e[9]) : "";
        lblEstatLista.setText(("<html>" + nome + ":   n = " + curto(e[0]) + "    x̄ = " + curto(e[1]) + "    Σx = " + curto(e[2])
                + "    Σx² = " + curto(e[3]) + "    σ = " + curto(e[4]) + "    s = " + curto(e[5])
                + "<br>min = " + curto(e[6]) + q + "    Med = " + curto(e[8]) + "    max = " + curto(e[10]) + "</html>").replace("  ", "&nbsp;&nbsp;"));
    }

    private static double mediana(double[] o, int de, int ate) {
        int n = ate - de;
        if (n <= 0) return Double.NaN;
        return n % 2 == 1 ? o[de + n / 2] : (o[de + n / 2 - 1] + o[de + n / 2]) / 2;
    }


    // integral numérico (Simpson adaptativo); NaN se a função não estiver definida em todo o intervalo
    static double integrar(java.util.function.DoubleUnaryOperator f, double a, double b) {
        if (a == b) return 0;
        double fa = f.applyAsDouble(a), fb = f.applyAsDouble(b), m = (a + b) / 2, fm = f.applyAsDouble(m);
        if (!finito(fa) || !finito(fb) || !finito(fm)) return Double.NaN;
        double todo = (b - a) / 6 * (fa + 4 * fm + fb);
        return simpson(f, a, b, fa, fm, fb, todo, 1e-11 * Math.max(1, Math.abs(todo)), 0);
    }

    private static double simpson(java.util.function.DoubleUnaryOperator f, double a, double b,
                                  double fa, double fm, double fb, double todo, double tol, int nivel) {
        double m = (a + b) / 2, lm = (a + m) / 2, rm = (m + b) / 2;
        double flm = f.applyAsDouble(lm), frm = f.applyAsDouble(rm);
        if (!finito(flm) || !finito(frm)) return Double.NaN;
        double esq = (m - a) / 6 * (fa + 4 * flm + fm), dir = (b - m) / 6 * (fm + 4 * frm + fb);
        double soma = esq + dir;
        if (nivel >= 40 || (nivel >= 4 && Math.abs(soma - todo) <= 15 * tol)) return soma + (soma - todo) / 15;
        return simpson(f, a, m, fa, flm, fm, esq, tol / 2, nivel + 1) + simpson(f, m, b, fm, frm, fb, dir, tol / 2, nivel + 1);
    }

    // o botão da tangente fica com a cor de destaque enquanto está ligada
    private void marcarTangente() {
        if (btnTangente == null || est.campo == null) return;
        boolean on = grafico.tangente;
        btnTangente.setBackground(on ? est.destaque : est.campo);
        btnTangente.setForeground(on ? est.destaqueTexto : est.texto);
        btnTangente.repaint();
    }

    // pequena janela com os limites a e b do integral (aceita contas: pi/2, -1/3…)
    private void pedirLimitesIntegral() {
        Grafico g = grafico;
        if (!g.haCurvas()) { g.requestFocusInWindow(); return; }
        int w = Math.max(1, g.getWidth());
        double passo = g.passoCursor() * 10;
        double a = g.cursorAtivo() ? g.cursorX : Math.round(g.paraX((int) (w * 0.3)) / passo) * passo;
        double b = Math.round(g.paraX((int) (w * 0.7)) / passo) * passo;
        if (b <= a) b = a + passo * 5;
        JPopupMenu menu = novoMenu();
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(est.cartao);
        p.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        Font f = new Font(est.fonte, Font.PLAIN, est.tamanho);
        JLabel titulo = new JLabel(textoExtra(8));
        titulo.setFont(f.deriveFont(Font.BOLD));
        titulo.setForeground(est.texto);
        JTextField ca = new JTextField(Calculadora.formatar(g.limpar(a)), 7), cb = new JTextField(Calculadora.formatar(g.limpar(b)), 7);
        for (JTextField c : new JTextField[]{ca, cb}) {
            c.setFont(f);
            c.setBackground(est.campo);
            c.setForeground(est.texto);
            c.setCaretColor(est.texto);
            c.setHorizontalAlignment(JTextField.CENTER);
            c.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(est.borda),
                    BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        }
        Botao ok = new Botao(false);
        ok.setText("OK");
        ok.setFont(f.deriveFont(Font.BOLD));
        ok.setBackground(est.destaque);
        ok.setForeground(est.destaqueTexto);
        Runnable calcular = () -> {
            try {
                double va = motor.compilar(ca.getText()).valor(0, 0, 0), vb = motor.compilar(cb.getText()).valor(0, 0, 0);
                if (!finito(va) || !finito(vb)) throw new Calculadora.ErroSintaxe("");
                menu.setVisible(false);
                g.calcularIntegral(va, vb);
            } catch (Calculadora.ErroSintaxe ex) {
                Toolkit.getDefaultToolkit().beep();
            }
        };
        ca.addActionListener(e -> { cb.requestFocusInWindow(); cb.selectAll(); });
        cb.addActionListener(e -> calcular.run());
        ok.addActionListener(e -> calcular.run());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.gridx = 0; c.gridy = 0; c.gridwidth = 4; c.anchor = GridBagConstraints.WEST;
        p.add(titulo, c);
        c.gridwidth = 1; c.gridy = 1;
        JLabel la = new JLabel("a ="), lb = new JLabel("b =");
        for (JLabel l : new JLabel[]{la, lb}) { l.setFont(f); l.setForeground(est.texto); }
        c.gridx = 0; p.add(la, c);
        c.gridx = 1; p.add(ca, c);
        c.gridx = 2; p.add(lb, c);
        c.gridx = 3; p.add(cb, c);
        c.gridx = 4; p.add(ok, c);
        menu.add(p);
        menu.pack();
        menu.show(btnIntegral, 0, -menu.getPreferredSize().height - 4);
        SwingUtilities.invokeLater(() -> { ca.requestFocusInWindow(); ca.selectAll(); });
    }

    // valores (lista do x) e frequências de um histograma/caixa; null se não houver dados válidos
    private double[][] dadosFreq(int p) {
        ArrayList<Double> xs = listas.get(plotX[p]);
        ArrayList<Double> fs = plotFreq[p] >= 0 ? listas.get(plotFreq[p]) : null;
        int n = fs == null ? xs.size() : Math.min(xs.size(), fs.size());
        ArrayList<double[]> r = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double f = fs == null ? 1 : fs.get(i);
            if (f > 0) r.add(new double[]{xs.get(i), f});
        }
        if (r.isEmpty()) return null;
        double[][] d = new double[2][r.size()];
        for (int i = 0; i < r.size(); i++) { d[0][i] = r.get(i)[0]; d[1][i] = r.get(i)[1]; }
        return d;
    }

    // estatísticas de uma variável com frequências (como o 1-Var Stats L1, L2 da TI-84):
    // {n, média, Σx, Σx², σ, s, mín, Q1, mediana, Q3, máx}; os quartis só com frequências inteiras
    static double[] estatisticas(double[] x, double[] f) {
        double n = 0, soma = 0, soma2 = 0, min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        boolean inteiras = true;
        for (int i = 0; i < x.length; i++) {
            n += f[i];
            soma += f[i] * x[i];
            soma2 += f[i] * x[i] * x[i];
            min = Math.min(min, x[i]);
            max = Math.max(max, x[i]);
            inteiras &= f[i] == Math.rint(f[i]);
        }
        double media = soma / n, var = 0;
        for (int i = 0; i < x.length; i++) var += f[i] * (x[i] - media) * (x[i] - media);
        double sigma = Math.sqrt(var / n), sAm = n > 1 ? Math.sqrt(var / (n - 1)) : Double.NaN;
        double q1 = Double.NaN, med = Double.NaN, q3 = Double.NaN;
        if (inteiras && n <= 5_000_000) {
            // cada valor repetido tantas vezes quanto a frequência
            double[] o = new double[(int) n];
            int k = 0;
            for (int i = 0; i < x.length; i++) for (int j = 0; j < (int) f[i]; j++) o[k++] = x[i];
            java.util.Arrays.sort(o);
            int m = o.length;
            med = mediana(o, 0, m);
            if (m >= 2) {
                // quartis como a TI-84: medianas das metades (sem a mediana quando n é ímpar)
                int meio = m / 2;
                q1 = mediana(o, 0, meio);
                q3 = mediana(o, m % 2 == 0 ? meio : meio + 1, m);
            } else {
                q1 = q3 = med;
            }
        }
        return new double[]{n, media, soma, soma2, sigma, sAm, min, q1, med, q3, max};
    }

    // classes do histograma: {início, amplitude, número de classes, frequência de cada classe…}
    // amplitude "redonda" (1, 2, 2.5 ou 5 × 10ⁿ) para dar mais ou menos √n classes
    static double[] classesHistograma(double[][] d) {
        double[] x = d[0], f = d[1];
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE, n = 0;
        for (int i = 0; i < x.length; i++) { min = Math.min(min, x[i]); max = Math.max(max, x[i]); n += f[i]; }
        double alcance = max - min;
        double amp;
        if (alcance <= 0) amp = 1;
        else {
            double alvo = alcance / Math.max(4, Math.min(12, Math.ceil(Math.sqrt(n))));
            double pot = Math.pow(10, Math.floor(Math.log10(alvo)));
            double r = alvo / pot;
            amp = (r <= 1 ? 1 : r <= 2 ? 2 : r <= 2.5 ? 2.5 : r <= 5 ? 5 : 10) * pot;
        }
        double inicio = Math.floor(min / amp) * amp;
        int k = Math.max(1, (int) Math.floor((max - inicio) / amp + 1e-9) + 1);
        double[] h = new double[3 + k];
        h[0] = inicio; h[1] = amp; h[2] = k;
        for (int i = 0; i < x.length; i++) {
            int c = (int) Math.floor((x[i] - inicio) / amp + 1e-9);
            h[3 + Math.max(0, Math.min(k - 1, c))] += f[i];
        }
        return h;
    }

    private void escolherTipoPlot(Botao origem, int plot) {
        JPopupMenu menu = novoMenu();
        for (int i = 0; i < 4; i++) {
            final int tipo = i;
            JMenuItem item = itemTema(new JMenuItem(textoExtra(2 + i), new IconeTipoPlot(i)));
            item.setFont(new Font(est.fonte, plotTipo[plot] == i ? Font.BOLD : Font.PLAIN, est.tamanho));
            item.setIconTextGap(10);
            item.addActionListener(e -> {
                plotTipo[plot] = tipo;
                plotLigado[plot] = true;
                if (tipo >= 2) plotFuncao[plot] = -1;          // histograma e caixa não ajustam funções
                dadosMudaram();
                grafico.precisaAuto = true;
            });
            menu.add(item);
        }
        menu.show(origem, 0, origem.getHeight());
    }

    private void escolherFreq(Botao origem, int plot) {
        JPopupMenu menu = novoMenu();
        JMenuItem titulo = itemTema(new JMenuItem(textoExtra(6)));
        titulo.setEnabled(false);
        titulo.setFont(new Font(est.fonte, Font.ITALIC, est.tamanho));
        menu.add(titulo);
        for (int i = -1; i < N_LISTAS; i++) {
            final int l = i;
            JMenuItem item = itemTema(new JMenuItem(i < 0 ? "1" : nomeLista(i) + "   (" + listas.get(i).size() + ")"));
            item.setFont(new Font(est.fonte, plotFreq[plot] == i ? Font.BOLD : Font.PLAIN, est.tamanho));
            item.addActionListener(e -> { plotFreq[plot] = l; plotLigado[plot] = true; dadosMudaram(); });
            menu.add(item);
        }
        menu.show(origem, 0, origem.getHeight());
    }

    // ícone do tipo de plot, desenhado à mão na cor do texto do botão
    private static class IconeTipoPlot implements Icon {
        final int tipo;
        IconeTipoPlot(int tipo) { this.tipo = tipo; }
        @Override public int getIconWidth() { return 20; }
        @Override public int getIconHeight() { return 14; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            g2.setColor(c.getForeground());
            g2.setStroke(new BasicStroke(1.6f));
            switch (tipo) {
                case 0 -> { g2.fillRect(2, 8, 4, 4); g2.fillRect(8, 3, 4, 4); g2.fillRect(14, 6, 4, 4); }
                case 1 -> { g2.drawLine(4, 10, 10, 5); g2.drawLine(10, 5, 16, 8);
                            g2.fillRect(2, 8, 4, 4); g2.fillRect(8, 3, 4, 4); g2.fillRect(14, 6, 4, 4); }
                case 2 -> { g2.drawRect(2, 7, 5, 6); g2.drawRect(7, 2, 5, 11); g2.drawRect(12, 5, 5, 8); g2.drawLine(1, 13, 18, 13); }
                default -> { g2.drawLine(1, 7, 5, 7); g2.drawRect(5, 3, 9, 8); g2.drawLine(9, 3, 9, 11); g2.drawLine(14, 7, 18, 7);
                             g2.drawLine(1, 4, 1, 10); g2.drawLine(18, 4, 18, 10); }
            }
            g2.dispose();
        }
    }

    private void marcarPlots() {
        if (botoesPlot[0][0] == null || est.cartao == null) return;
        for (int p = 0; p < N_PLOTS; p++) {
            Botao[] b = botoesPlot[p];
            b[0].setText("Plot" + (p + 1));
            b[1].setText("X: " + nomeLista(plotX[p]) + " ▾");
            // no histograma e na caixa, a segunda lista é a das frequências
            b[2].setText(plotTipo[p] >= 2 ? "F: " + (plotFreq[p] < 0 ? "1" : nomeLista(plotFreq[p])) + " ▾" : "Y: " + nomeLista(plotY[p]) + " ▾");
            b[2].setToolTipText(plotTipo[p] >= 2 ? textoExtra(6) : null);
            b[3].setText("");
            b[3].setIcon(new IconeTipoPlot(plotTipo[p]));
            b[3].setToolTipText(textoExtra(2 + plotTipo[p]));
            b[4].setEnabled(plotTipo[p] < 2);
            b[4].setText("Reg ▾");                    // o modelo escolhido aparece na equação por baixo
            String liga = plotFuncao[p] >= 0 ? " → " + nomeFuncao(plotFuncao[p]) + "(x)" : "";
            lblReg[p].setText(plotReg[p] == 0 ? "" : "Plot" + (p + 1) + " (" + nomeModelo(plotReg[p]) + ")" + liga + ":" + textoRegressao(p));
            lblReg[p].setVisible(plotReg[p] != 0 && plotTipo[p] < 2);
            lblReg[p].setFont(new Font(est.fonte, Font.BOLD, Math.max(12, Math.min(16, est.tamanho - 1))));
            lblReg[p].setForeground(plotLigado[p] ? corPlot(p) : misturar(est.texto, est.cartao, 0.45f));
            int tam = Math.max(12, Math.min(16, est.tamanho - 1));    // com letra grande não crescem: cabem numa linha
            for (Botao x : b) {
                x.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));      // um pouco mais pequenos que os separadores
                x.setFont(new Font(est.fonte, Font.BOLD, tam));
                if (x.getFont().canDisplayUpTo(x.getText()) != -1) x.setFont(new Font(Font.DIALOG, Font.BOLD, tam));
                x.setBackground(est.campo);
                x.setForeground(plotLigado[p] ? corPlot(p) : misturar(est.texto, est.cartao, 0.45f));
            }
            b[3].setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));          // só o ícone: mais estreito
            if (plotLigado[p]) { b[0].setBackground(corPlot(p)); b[0].setForeground(Color.WHITE); }
            for (Botao x : b) x.repaint();
        }
        boolean algumaReg = false;
        for (int p = 0; p < N_PLOTS; p++) algumaReg |= plotReg[p] != 0 && plotTipo[p] < 2;
        if (linhaEquacoes != null) { linhaEquacoes.setVisible(algumaReg); linhaEquacoes.revalidate(); }
        if (tabelaListas != null) tabelaListas.getTableHeader().repaint();
    }

    private void estiloTabelaListas() {
        if (tabelaListas == null || est.cartao == null) return;
        Font f = new Font(est.fonte, Font.PLAIN, est.tamanho);
        tabelaListas.setFont(f);
        tabelaListas.setRowHeight(est.tamanho + 16);
        tabelaListas.setBackground(est.cartao);
        tabelaListas.setForeground(est.texto);
        tabelaListas.setGridColor(misturar(est.cartao, est.texto, 0.12f));
        tabelaListas.getTableHeader().setFont(new Font(est.fonte, Font.BOLD, est.tamanho));
        tabelaListas.getTableHeader().setPreferredSize(new Dimension(10, est.tamanho + 18));
        JTextField editor = new JTextField();
        editor.setFont(f);
        editor.setHorizontalAlignment(JTextField.CENTER);
        editor.setBackground(est.campo);
        editor.setForeground(est.texto);
        editor.setCaretColor(est.texto);
        editor.setBorder(BorderFactory.createLineBorder(est.destaque, 2));
        DefaultCellEditor ed = new DefaultCellEditor(editor);
        ed.setClickCountToStart(1);
        tabelaListas.setDefaultEditor(Object.class, ed);
        if (scrollListas != null) {
            scrollListas.getViewport().setBackground(est.cartao);
            scrollListas.setBorder(BorderFactory.createLineBorder(est.borda));
        }
        marcarPlots();
        tabelaListas.repaint();
    }

    private class ModeloListas extends AbstractTableModel {
        @Override public int getRowCount() {
            int n = 0;
            for (ArrayList<Double> l : listas) n = Math.max(n, l.size());
            return n + 1;                               // sempre uma linha em branco no fim
        }
        @Override public int getColumnCount() { return N_LISTAS; }
        @Override public String getColumnName(int c) { return nomeLista(c); }
        @Override public boolean isCellEditable(int r, int c) { return r <= listas.get(c).size(); }

        @Override
        public Object getValueAt(int r, int c) {
            ArrayList<Double> l = listas.get(c);
            return r < l.size() ? valorTabela(l.get(r)) : "";
        }

        @Override
        public void setValueAt(Object valor, int r, int c) {
            ArrayList<Double> l = listas.get(c);
            String s = valor == null ? "" : valor.toString().trim();
            if (s.isEmpty()) {
                if (r < l.size()) l.remove(r);
            } else {
                double v;
                try {
                    v = motor.compilar(s).valor(0, 0, 0);      // aceita contas: 1/3, pi, 2^10…
                } catch (Calculadora.ErroSintaxe e) {
                    v = Double.NaN;
                }
                if (!finito(v)) { Toolkit.getDefaultToolkit().beep(); return; }
                if (r < l.size()) l.set(r, v); else l.add(v);
            }
            fireTableDataChanged();
            dadosMudaram();
            final int proxima = Math.min(r + 1, l.size());
            SwingUtilities.invokeLater(() -> tabelaListas.changeSelection(proxima, c, false, false));
        }
    }

    private class RenderListas extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int r, int c) {
            super.getTableCellRendererComponent(t, v, sel, false, r, c);
            setHorizontalAlignment(CENTER);
            setFont(t.getFont());
            if (sel) {
                setBackground(est.destaque);
                setForeground(est.destaqueTexto);
            } else {
                setBackground(r % 2 == 0 ? est.cartao : misturar(est.cartao, est.texto, 0.05f));
                setForeground(est.texto);
            }
            if (r == listas.get(c).size() && sel) setText("…");
            setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
            return this;
        }
    }

    // cabeçalho: a lista fica com a cor do primeiro plot ligado que a usa
    private class RenderCabecalhoListas extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int r, int c) {
            super.getTableCellRendererComponent(t, v, false, false, r, c);
            setHorizontalAlignment(CENTER);
            setFont(t.getTableHeader().getFont());
            setOpaque(true);
            setBackground(est.campo);
            int m = t.convertColumnIndexToModel(c);
            Color cor = est.texto;
            for (int p = N_PLOTS - 1; p >= 0; p--)
                if (plotLigado[p] && (plotX[p] == m || (plotTipo[p] < 2 ? plotY[p] : plotFreq[p]) == m)) cor = corPlot(p);
            setForeground(cor);
            setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, est.borda));
            return this;
        }
    }

    // pontos (x, y) de um plot: pares das duas listas até à mais curta
    private ArrayList<double[]> pontosPlot(int p) {
        ArrayList<double[]> r = new ArrayList<>();
        ArrayList<Double> xs = listas.get(plotX[p]), ys = listas.get(plotY[p]);
        for (int i = 0; i < Math.min(xs.size(), ys.size()); i++) r.add(new double[]{xs.get(i), ys.get(i)});
        return r;
    }

    // {minX, maxX, minY, maxY} dos plots ligados, ou null
    private double[] limitesDados() {
        double[] b = null;
        for (int p = 0; p < N_PLOTS; p++) {
            if (!plotLigado[p]) continue;
            if (plotTipo[p] >= 2) {
                // histograma: das classes e de 0 à maior frequência; caixa: do mínimo ao máximo
                double[][] d = dadosFreq(p);
                if (d == null) continue;
                double[] lim;
                if (plotTipo[p] == 2) {
                    double[] h = classesHistograma(d);
                    double maior = 0;
                    for (int i = 3; i < h.length; i++) maior = Math.max(maior, h[i]);
                    lim = new double[]{h[0], h[0] + h[1] * h[2], 0, maior};
                } else {
                    double[] e = estatisticas(d[0], d[1]);
                    lim = new double[]{e[6], e[10], 0, 1};
                }
                if (b == null) b = lim.clone();
                b[0] = Math.min(b[0], lim[0]); b[1] = Math.max(b[1], lim[1]);
                b[2] = Math.min(b[2], lim[2]); b[3] = Math.max(b[3], lim[3]);
                continue;
            }
            for (double[] pt : pontosPlot(p)) {
                if (b == null) b = new double[]{pt[0], pt[0], pt[1], pt[1]};
                b[0] = Math.min(b[0], pt[0]); b[1] = Math.max(b[1], pt[0]);
                b[2] = Math.min(b[2], pt[1]); b[3] = Math.max(b[3], pt[1]);
            }
        }
        return b;
    }

    private static boolean finito(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }

    private class ModeloValores extends AbstractTableModel {
        int[] colunas = new int[0];          // a função escolhida (vazio se nenhuma tiver texto)

        void atualizar() {
            // se a função escolhida ficou vazia, passa para a primeira que tiver texto
            java.util.List<Calculadora.Expressao> fs = grafico.funcoes;
            if (funcaoTabela >= fs.size()) funcaoTabela = 0;
            if (fs.isEmpty() || fs.get(funcaoTabela) == null) {
                for (int i = 0; i < fs.size(); i++) if (fs.get(i) != null) { funcaoTabela = i; break; }
            }
            int[] novas = funcaoTabela < fs.size() && fs.get(funcaoTabela) != null ? new int[]{funcaoTabela} : new int[0];
            marcarFuncaoTabela();
            if (!java.util.Arrays.equals(novas, colunas)) {
                colunas = novas;
                fireTableStructureChanged();
            } else {
                fireTableDataChanged();
            }
        }

        @Override public int getRowCount() { return xsTabela.size() + 1; }
        @Override public int getColumnCount() { return 1 + colunas.length; }
        @Override public String getColumnName(int c) { return c == 0 ? "x" : nomeFuncao(colunas[c - 1]) + "(x)"; }
        @Override public boolean isCellEditable(int r, int c) { return c == 0; }

        @Override
        public Object getValueAt(int r, int c) {
            if (r >= xsTabela.size()) return "";
            double x = xsTabela.get(r);
            if (c == 0) return valorTabela(x);
            Calculadora.Expressao f = colunas[c - 1] < grafico.funcoes.size() ? grafico.funcoes.get(colunas[c - 1]) : null;
            return f == null ? "" : valorTabela(f.valor(x));
        }

        @Override
        public void setValueAt(Object valor, int r, int c) {
            String s = valor == null ? "" : valor.toString().trim();
            if (s.isEmpty()) {
                if (r < xsTabela.size()) xsTabela.remove(r);
            } else {
                double x;
                try {
                    x = motor.compilar(s).valor(0, 0, 0);
                } catch (Calculadora.ErroSintaxe e) {
                    x = Double.NaN;
                }
                if (Double.isNaN(x) || Double.isInfinite(x)) {
                    Toolkit.getDefaultToolkit().beep();
                    return;
                }
                if (r < xsTabela.size()) xsTabela.set(r, x);
                else xsTabela.add(x);
            }
            // por ordem e sem repetidos
            java.util.TreeSet<Double> ordem = new java.util.TreeSet<>(xsTabela);
            xsTabela.clear();
            xsTabela.addAll(ordem);
            fireTableDataChanged();
            selecionarLinhaEmBranco();
        }
    }

    private class RenderValores extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int r, int c) {
            super.getTableCellRendererComponent(t, v, sel, false, r, c);
            setHorizontalAlignment(CENTER);
            setFont(t.getFont());
            boolean branco = r >= xsTabela.size();
            if (sel && c == 0) {
                setBackground(est.destaque);
                setForeground(est.destaqueTexto);
            } else {
                setBackground(r % 2 == 0 ? est.cartao : misturar(est.cartao, est.texto, 0.05f));
                setForeground(c == 0 ? est.texto : misturar(est.texto, est.cartao, 0.1f));
            }
            if (branco && c == 0) {
                setText("x = …");
                if (!sel) setForeground(misturar(est.texto, est.cartao, 0.55f));
            }
            if (c == 0) setFont(t.getFont().deriveFont(Font.BOLD));
            setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
            return this;
        }
    }

    private class RenderCabecalhoValores extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int r, int c) {
            super.getTableCellRendererComponent(t, v, false, false, r, c);
            setHorizontalAlignment(CENTER);
            setFont(t.getTableHeader().getFont());
            setOpaque(true);
            setBackground(est.campo);
            int m = t.convertColumnIndexToModel(c);
            setForeground(m == 0 ? est.texto : corFuncao(modeloValores.colunas[m - 1]));
            setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, est.borda));
            return this;
        }
    }

    // área do gráfico, com um cursor que segue as curvas (como o "traço" da NumWorks):
    //  ← →  movem o cursor ao longo da curva      ↑ ↓  passam para a curva de cima / de baixo
    //  Shift + setas  deslocam a vista             + − zoom, 0 repõe, Enter escreve um x
    //  clicar perto de uma curva põe lá o cursor; arrastar desloca; a roda faz zoom
    private class Grafico extends JComponent {
        double cx = 0, cy = 0, escala = 10;     // centro da vista e meia-largura em unidades
        Point rato, arrasto, carregou;
        final ArrayList<Calculadora.Expressao> funcoes = new ArrayList<>();
        double razao = 1;                       // unidades em y por unidade em x (o "Auto" pode esticar o eixo y)
        boolean precisaAuto = false;            // houve mudanças nas funções desde o último ajuste automático
        private String ultimoTexto = "";

        int curva = -1;                         // curva onde está o cursor (-1 = sem cursor)
        double cursorX = 0;
        String etiqueta = null;                 // resultado do último cálculo ("Mínimo", "Zero"...)
        boolean mostrarIntegral = false;        // área do último integral (some quando a etiqueta some)
        double intA, intB;
        boolean tangente = false;               // reta tangente no cursor (acompanha o cursor)
        boolean etiquetaErro = false;

        Grafico() {
            setFocusable(true);
            setPreferredSize(new Dimension(400, 300));
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    double passo = escala * 0.1;
                    boolean shift = e.isShiftDown();
                    int k = e.getKeyCode();
                    boolean seta = k == KeyEvent.VK_LEFT || k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_UP || k == KeyEvent.VK_DOWN;
                    if (seta && !shift && haCurvas()) {
                        if (!cursorAtivo()) {
                            ligarCursor(cx);
                        } else if (k == KeyEvent.VK_LEFT || k == KeyEvent.VK_RIGHT) {
                            double p = passoCursor();
                            double base = Math.rint(cursorX / p) * p;
                            if (Math.abs(base - cursorX) > p * 1e-6) {
                                // vindo de um cálculo (ex.: x = 1.4142…), cai na marca seguinte da grelha
                                cursorX = k == KeyEvent.VK_RIGHT ? Math.ceil(cursorX / p) * p : Math.floor(cursorX / p) * p;
                            } else {
                                cursorX = base + (k == KeyEvent.VK_RIGHT ? p : -p);
                            }
                            etiqueta = null;
                        } else {
                            trocarCurva(k == KeyEvent.VK_UP);
                        }
                        manterCursorVisivel();
                        e.consume();
                        repaint();
                        return;
                    }
                    switch (k) {
                        case KeyEvent.VK_LEFT:  cx -= passo; break;
                        case KeyEvent.VK_RIGHT: cx += passo; break;
                        case KeyEvent.VK_UP:    cy += passo; break;
                        case KeyEvent.VK_DOWN:  cy -= passo; break;
                        case KeyEvent.VK_PLUS:
                        case KeyEvent.VK_ADD:
                        case KeyEvent.VK_EQUALS: zoom(1 / 1.5); break;
                        case KeyEvent.VK_MINUS:
                        case KeyEvent.VK_SUBTRACT: zoom(1.5); break;
                        case KeyEvent.VK_0:
                        case KeyEvent.VK_NUMPAD0: cx = 0; cy = 0; escala = 10; razao = 1; break;
                        case KeyEvent.VK_ENTER:
                            campoIrX.setText(cursorAtivo() ? Calculadora.formatar(limpar(cursorX)) : "");
                            campoIrX.selectAll();
                            campoIrX.requestFocusInWindow();
                            e.consume();
                            return;
                        case KeyEvent.VK_TAB: return;
                        default:
                            // ao escrever, volta às expressões, para a última função usada
                            if (e.getKeyChar() != KeyEvent.CHAR_UNDEFINED && !Character.isISOControl(e.getKeyChar())) {
                                mostrarVistaFuncoes(0);
                            }
                            return;
                    }
                    escala = Math.max(1e-6, Math.min(1e6, escala));
                    repaint();
                }
            });
            MouseAdapter m = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    requestFocusInWindow();
                    arrasto = e.getPoint();
                    carregou = e.getPoint();
                }
                @Override
                public void mouseReleased(MouseEvent e) {
                    // clique sem arrastar: põe o cursor na curva mais perto
                    if (carregou != null && carregou.distance(e.getPoint()) < 4) selecionarComRato(e.getPoint());
                    arrasto = null;
                    carregou = null;
                }
                @Override public void mouseMoved(MouseEvent e) { rato = e.getPoint(); repaint(); }
                @Override public void mouseExited(MouseEvent e) { rato = null; repaint(); }
                @Override
                public void mouseDragged(MouseEvent e) {
                    if (arrasto == null) return;
                    double u = unidadePorPixel();
                    cx -= (e.getX() - arrasto.x) * u;
                    cy += (e.getY() - arrasto.y) * u * razao;
                    arrasto = e.getPoint();
                    rato = e.getPoint();
                    repaint();
                }
                @Override
                public void mouseWheelMoved(MouseWheelEvent e) {
                    // zoom à volta do ponto onde está o rato
                    double antesX = paraX(e.getX()), antesY = paraY(e.getY());
                    escala *= e.getWheelRotation() > 0 ? 1.2 : 1 / 1.2;
                    escala = Math.max(1e-6, Math.min(1e6, escala));
                    cx += antesX - paraX(e.getX());
                    cy += antesY - paraY(e.getY());
                    repaint();
                }
            };
            addMouseListener(m);
            addMouseMotionListener(m);
            addMouseWheelListener(m);
            addFocusListener(new FocusAdapter() {
                @Override public void focusGained(FocusEvent e) { repaint(); }
                @Override public void focusLost(FocusEvent e) { repaint(); }
            });
        }

        void atualizar() {
            funcoes.clear();
            StringBuilder todos = new StringBuilder();
            // cada função pode usar as outras pelo nome: g(x) = d/dx(f(x)), h(x) = f(x) + g(x)
            java.util.Map<String, String> definidas = new java.util.HashMap<>();
            for (int i = 0; i < camposFuncao.size(); i++) definidas.put(nomeFuncao(i), camposFuncao.get(i).getText().trim());
            motor.definirFuncoes(definidas);
            for (int i = 0; i < camposFuncao.size(); i++) {
                String s = camposFuncao.get(i).getText().trim();
                Calculadora.Expressao f;
                try {
                    f = s.isEmpty() ? null : motor.compilar(s);
                } catch (Calculadora.ErroSintaxe e) {
                    f = null;
                }
                funcoes.add(f);
                todos.append(s).append('\n');
                // texto a vermelho se a função tiver um erro
                camposFuncao.get(i).setForeground(!s.isEmpty() && f == null ? new Color(239, 68, 68) : est.texto);
                // derivada por baixo, como a NumWorks: f′(x) = ...
                String d = f == null ? null : f.derivada();
                derivadasFuncao.get(i).setText(d == null ? " " : nomeFuncao(i) + "′(x) = " + d);
            }
            if (!todos.toString().equals(ultimoTexto)) { ultimoTexto = todos.toString(); precisaAuto = true; }
            atualizarBotaoIntersecao();
            if (curva >= funcoes.size() || (curva >= 0 && funcoes.get(curva) == null)) curva = -1;   // a curva do cursor foi apagada
            if (modeloValores != null) modeloValores.atualizar();
            etiqueta = null;
            atualizarValorY();
            repaint();
        }

        // zoom pelo teclado: à volta do cursor, se houver
        void zoom(double fator) {
            double fx = cursorAtivo() ? cursorX : cx;
            double fy = cursorAtivo() && finito(valorCursor()) ? valorCursor() : cy;
            cx = fx + (cx - fx) * fator;
            cy = fy + (cy - fy) * fator;
            escala *= fator;
        }

        int quantasCurvas() {
            int n = 0;
            for (Calculadora.Expressao f : funcoes) if (f != null) n++;
            return n;
        }

        // a interseção precisa de duas funções: com menos, o botão fica desligado e explica porquê
        void atualizarBotaoIntersecao() {
            JButton b = botoesCalculo[3];
            if (b == null) return;
            boolean pode = quantasCurvas() >= 2;
            b.setEnabled(pode);
            b.setToolTipText(pode || t == null ? null : t.getOrDefault("funcNeedTwo", "É preciso pelo menos duas funções"));
            b.setCursor(Cursor.getPredefinedCursor(pode ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            b.repaint();
        }

        // ---------- ajuste automático da vista ("Auto" da NumWorks) ----------
        // procura os pontos interessantes (zeros, mínimos, máximos e onde corta o eixo y) entre -50 e 50
        // e escolhe uma janela que os mostre todos; o eixo y pode ter escala diferente do x.
        void autoAjustar() {
            precisaAuto = false;
            double[] bd = limitesDados();                     // pontos das listas (como o ZoomStat da TI-84)
            boolean curvas = haCurvas();
            if ((!curvas && bd == null) || getWidth() == 0 || getHeight() == 0) return;
            double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE;
            final int N = 4000;
            for (Calculadora.Expressao f : funcoes) {
                if (f == null) continue;
                // procura em janelas cada vez maiores (±50, ±500, ±5000): uma parábola com o vértice
                // em x = 55 também tem de aparecer (ex.: -0.025x^2+2.75x+7)
                ArrayList<Double> desta = new ArrayList<>();
                boolean muitos = false;
                for (double lim : new double[]{50, 500, 5000}) {
                    final double A = -lim, B = lim;
                    ArrayList<Double> nesta = new ArrayList<>();
                    double antY = Double.NaN, antD = Double.NaN;
                    for (int k = 0; k <= N; k++) {
                        double x = A + (B - A) * k / N;
                        double y = f.valor(x);
                        if (!finito(y)) { antY = Double.NaN; antD = Double.NaN; continue; }
                        boolean interessante = false;
                        if (Math.abs(x) < (B - A) / N / 2) interessante = true;                        // corta o eixo y
                        if (finito(antY) && (y == 0 || Math.signum(y) != Math.signum(antY)) && Math.abs(y - antY) < 1e6 * lim) interessante = true;   // zero
                        double d = finito(antY) ? y - antY : Double.NaN;
                        if (finito(antD) && finito(d) && Math.signum(d) != Math.signum(antD) && d != 0) interessante = true;       // extremo
                        if (interessante) nesta.add(x);
                        antY = y;
                        antD = d;
                    }
                    // funções periódicas (sin, cos...) têm pontos sem fim: fica-se pelos que estão perto da origem
                    if (nesta.size() > 8) {
                        // só conta como periódica se já na primeira janela houver pontos de sobra
                        if (desta.isEmpty()) { desta = nesta; muitos = true; }
                        break;
                    }
                    desta = nesta;                       // a janela maior também tem os pontos da menor
                }
                for (double x : desta) {
                    if (muitos && Math.abs(x) > 7) continue;
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                }
            }
            if (bd != null) { minX = Math.min(minX, bd[0]); maxX = Math.max(maxX, bd[1]); }
            if (minX > maxX) { minX = -10; maxX = 10; }
            double largura = curvas ? Math.max(4, (maxX - minX) * 1.6)
                    : (maxX > minX ? (maxX - minX) * 1.25 : Math.max(2, Math.abs(minX) * 0.5));
            double meioX = (minX + maxX) / 2;
            // y: valores das curvas nessa janela, sem os extremos (assíntotas)
            ArrayList<Double> ys = new ArrayList<>();
            for (Calculadora.Expressao f : funcoes) {
                if (f == null) continue;
                for (int k = 0; k <= 400; k++) {
                    double y = f.valor(meioX - largura / 2 + largura * k / 400);
                    if (finito(y)) ys.add(y);
                }
            }
            if (ys.isEmpty() && bd == null) return;
            double y0 = Double.MAX_VALUE, y1 = -Double.MAX_VALUE;
            if (!ys.isEmpty()) {
                java.util.Collections.sort(ys);
                y0 = ys.get((int) (ys.size() * 0.03));
                y1 = ys.get((int) Math.min(ys.size() - 1, ys.size() * 0.97));
            }
            if (bd != null) { y0 = Math.min(y0, bd[2]); y1 = Math.max(y1, bd[3]); }   // os pontos aparecem todos
            double altura = curvas ? Math.max(2, (y1 - y0) * 1.3)
                    : (y1 > y0 ? (y1 - y0) * 1.3 : Math.max(2, Math.abs(y0) * 0.5));
            double meioY = (y0 + y1) / 2;
            escala = largura / 2;
            cx = meioX;
            cy = meioY;
            // razão para que a altura caiba: unidades y por pixel = razao · unidades x por pixel
            double alturaComRazao1 = 2 * escala * getHeight() / (double) getWidth();
            razao = Math.max(1e-3, Math.min(1e3, altura / alturaComRazao1));
            if (Math.abs(razao - 1) < 0.15) razao = 1;
            etiqueta = null;
            repaint();
        }

        // ---------- cursor ----------
        boolean haCurvas() {
            for (Calculadora.Expressao f : funcoes) if (f != null) return true;
            return false;
        }

        boolean cursorAtivo() { return curva >= 0 && curva < funcoes.size() && funcoes.get(curva) != null; }

        double valorCursor() { return funcoes.get(curva).valor(cursorX); }

        final double H = 1e-5;
        double derivada(Calculadora.Expressao f, double x) {
            double h = H * Math.max(1, Math.abs(x));
            return (f.valor(x + h) - f.valor(x - h)) / (2 * h);
        }

        // passo do cursor: 1/20 da grelha (0.1 com a vista inicial)
        double passoCursor() { return passoGrelha() / 20; }

        // liga o cursor no x dado, na curva que tiver valor ali (a primeira, ou a que já estava)
        void ligarCursor(double x) {
            double p = passoCursor();
            cursorX = Math.rint(x / p) * p;
            if (!cursorAtivo()) {
                curva = -1;
                for (int i = 0; i < funcoes.size() && curva < 0; i++) if (funcoes.get(i) != null && finito(funcoes.get(i).valor(cursorX))) curva = i;
                for (int i = 0; i < funcoes.size() && curva < 0; i++) if (funcoes.get(i) != null) curva = i;
            }
            etiqueta = null;
        }

        // ↑ / ↓: curva imediatamente acima / abaixo no mesmo x; se não houver, a seguinte pela ordem f, g, h
        void trocarCurva(boolean paraCima) {
            double y0 = valorCursor();
            int melhor = -1;
            double melhorDist = Double.MAX_VALUE;
            if (finito(y0)) {
                for (int i = 0; i < funcoes.size(); i++) {
                    if (i == curva || funcoes.get(i) == null) continue;
                    double y = funcoes.get(i).valor(cursorX);
                    if (!finito(y)) continue;
                    double d = paraCima ? y - y0 : y0 - y;
                    if (d >= 0 && d < melhorDist) { melhorDist = d; melhor = i; }
                }
            }
            if (melhor < 0) {
                for (int n = 1; n < funcoes.size(); n++) {
                    int i = Math.floorMod(curva + (paraCima ? -n : n), funcoes.size());
                    if (funcoes.get(i) != null) { melhor = i; break; }
                }
            }
            if (melhor >= 0) { curva = melhor; etiqueta = null; }
        }

        void selecionarComRato(Point p) {
            if (!haCurvas()) return;
            double x = paraX(p.x);
            int melhor = -1;
            double melhorDist = Double.MAX_VALUE;
            for (int i = 0; i < funcoes.size(); i++) {
                if (funcoes.get(i) == null) continue;
                double y = funcoes.get(i).valor(x);
                if (!finito(y)) continue;
                double d = Math.abs(ecraY(y) - p.y);
                if (d < melhorDist) { melhorDist = d; melhor = i; }
            }
            if (melhor < 0) return;
            curva = melhor;
            // perto de uma marca redonda (0.1, 0.2...) fica nela; o cálculo exato é com os botões
            double passo = passoCursor();
            cursorX = Math.abs(ecraX(Math.rint(x / passo) * passo) - p.x) < 6 ? Math.rint(x / passo) * passo : x;
            etiqueta = null;
            repaint();
        }

        void irPara(String texto) {
            if (!haCurvas()) return;
            try {
                double x = motor.compilar(texto).valor(0, 0, 0);
                if (!finito(x)) return;
                if (!cursorAtivo()) ligarCursor(x);
                // vai para o x na função escolhida ao lado do "x =" (não na que o cursor tinha antes)
                if (funcaoY >= 0 && funcaoY < funcoes.size() && funcoes.get(funcaoY) != null) { curva = funcaoY; ultimaCurvaCursor = funcaoY; }
                cursorX = x;
                etiqueta = null;
                manterCursorVisivel();
                grafico.requestFocusInWindow();
                repaint();
            } catch (Calculadora.ErroSintaxe e) {
                Toolkit.getDefaultToolkit().beep();
            }
        }

        void manterCursorVisivel() {
            if (!cursorAtivo() || getWidth() == 0) return;
            double u = unidadePorPixel();
            double margem = 30 * u;
            double esq = paraX(0) + margem, dir = paraX(getWidth()) - margem;
            if (cursorX < esq) cx += cursorX - esq;
            if (cursorX > dir) cx += cursorX - dir;
            double y = valorCursor();
            if (finito(y)) {
                double baixo = paraY(getHeight()) + margem, cima = paraY(0) - margem;
                if (y < baixo) cy += y - baixo;
                if (y > cima) cy += y - cima;
            }
        }

        // ---------- cálculos: procura à direita do cursor, e depois no resto da vista ----------
        // tipo: 0 = zero, 1 = mínimo, 2 = máximo, 3 = interseção
        void calcular(int tipo) {
            requestFocusInWindow();
            mostrarIntegral = false;
            if (!haCurvas()) return;
            if (tipo == 3 && quantasCurvas() < 2) {
                etiqueta = t.getOrDefault("funcNeedTwo", "É preciso pelo menos duas funções");
                etiquetaErro = true;
                repaint();
                return;
            }
            if (!cursorAtivo()) ligarCursor(cx);
            double u = unidadePorPixel();
            double esq = paraX(0), dir = paraX(getWidth());
            double inicio = Math.max(esq, Math.min(dir, cursorX));
            double[] r = procurar(tipo, inicio + u, dir);
            if (r == null) r = procurar(tipo, esq, inicio - u);
            if (r == null) r = procurar(tipo, inicio - 3 * u, inicio + 3 * u);   // o único é onde o cursor já está
            String[] nomes = {t.get("funcZero"), t.get("funcMin"), t.get("funcMax"), t.get("funcInter")};
            if (r == null) {
                etiqueta = t.get("funcNone");
                etiquetaErro = true;
            } else {
                cursorX = r[0];
                etiqueta = nomes[tipo] + (tipo == 3 ? " " + nomeFuncao(curva) + " ∩ " + nomeFuncao((int) r[1]) : "");
                etiquetaErro = false;
                manterCursorVisivel();
            }
            repaint();
        }

        // devolve {x, curva da interseção} do primeiro ponto em [a, b], ou null
        double[] procurar(int tipo, double a, double b) {
            if (!(b > a)) return null;
            Calculadora.Expressao f = funcoes.get(curva);
            if (tipo != 3) {
                double x = tipo == 0 ? primeiroZero(f::valor, a, b)
                                     : primeiroExtremo(tipo == 1 ? f::valor : x2 -> -f.valor(x2), a, b);
                return Double.isNaN(x) ? null : new double[]{x, curva};
            }
            double[] melhor = null;
            for (int j = 0; j < funcoes.size(); j++) {
                if (j == curva || funcoes.get(j) == null) continue;
                Calculadora.Expressao g = funcoes.get(j);
                double x = primeiroZero(x2 -> f.valor(x2) - g.valor(x2), a, b);
                if (!Double.isNaN(x) && (melhor == null || x < melhor[0])) melhor = new double[]{x, j};
            }
            return melhor;
        }

        final int AMOSTRAS = 2000;

        // primeiro zero: mudança de sinal (afinada por bissecção) ou ponto onde toca no eixo (ex.: x²)
        double primeiroZero(java.util.function.DoubleUnaryOperator f, double a, double b) {
            double tol = 1e-9 * Math.max(1, escala);
            double passo = (b - a) / AMOSTRAS;
            double xAnt = a, yAnt = f.applyAsDouble(a), yAntAnt = Double.NaN;
            if (yAnt == 0) return a;
            for (int i = 1; i <= AMOSTRAS; i++) {
                double x = a + i * passo, y = f.applyAsDouble(x);
                if (finito(y) && finito(yAnt)) {
                    if (y == 0) return x;
                    if (yAnt * y < 0) {
                        double r = bisseccao(f, xAnt, x);
                        if (Math.abs(f.applyAsDouble(r)) < 1e-6 * Math.max(1, escala)) return limpar(r);   // não é um salto (1/x)
                    } else if (finito(yAntAnt) && Math.abs(yAnt) <= Math.abs(yAntAnt) && Math.abs(yAnt) <= Math.abs(y)
                               && Math.signum(yAnt) == Math.signum(y)) {
                        // |f| tem um mínimo aqui: se chegar a 0, a curva toca no eixo
                        double r = minimoDourado(z -> Math.abs(f.applyAsDouble(z)), xAnt - passo, x);
                        if (Math.abs(f.applyAsDouble(r)) < tol) return limpar(r);
                    }
                }
                yAntAnt = yAnt;
                xAnt = x;
                yAnt = y;
            }
            return Double.NaN;
        }

        // primeiro mínimo local de f em ]a, b[ (para o máximo usa-se −f)
        double primeiroExtremo(java.util.function.DoubleUnaryOperator f, double a, double b) {
            double passo = (b - a) / AMOSTRAS;
            double y0 = f.applyAsDouble(a), y1 = f.applyAsDouble(a + passo);
            for (int i = 2; i <= AMOSTRAS; i++) {
                double x2 = a + i * passo, y2 = f.applyAsDouble(x2);
                if (finito(y0) && finito(y1) && finito(y2) && y1 <= y0 && y1 <= y2 && (y1 < y0 || y1 < y2)) {
                    double r = refinarExtremo(f, x2 - 2 * passo, x2);
                    double fr = f.applyAsDouble(r);
                    // descarta "mínimos" que são saltos (ex.: tan) ou pontas da janela de procura
                    if (finito(fr) && fr <= y1 + 1e-9 * Math.max(1, Math.abs(y1))) return limpar(arredondarExtremo(f, r));
                }
                y0 = y1;
                y1 = y2;
            }
            return Double.NaN;
        }

        // um extremo só se acha com ~8 algarismos certos (no topo a curva é quase plana):
        // se um número "redondo" mesmo ao lado (ex.: 0 em vez de -3.9E-10) for pelo menos tão bom, fica esse
        double arredondarExtremo(java.util.function.DoubleUnaryOperator f, double r) {
            double fr = f.applyAsDouble(r);
            if (!finito(fr)) return r;
            double perto = 1e-6 * Math.max(1, escala);                  // quanto se pode mexer
            double folga = 1e-12 * Math.max(1, Math.abs(fr));
            for (int p = (int) Math.ceil(Math.log10(perto)); p >= -15; p--) {
                double passo = Math.pow(10, p);
                double c = Math.rint(r / passo) * passo;
                if (Math.abs(c - r) > perto) continue;
                double fc = f.applyAsDouble(c);
                if (finito(fc) && fc <= fr + folga) return c + 0.0;    // o mais redondo que serve (+0.0 tira o "-0")
            }
            return r;
        }

        double bisseccao(java.util.function.DoubleUnaryOperator f, double a, double b) {
            double fa = f.applyAsDouble(a);
            for (int i = 0; i < 100; i++) {
                double m = (a + b) / 2, fm = f.applyAsDouble(m);
                if (fm == 0 || b - a < 1e-15 * Math.max(1, Math.abs(m))) return m;
                if (fa * fm < 0) b = m;
                else { a = m; fa = fm; }
            }
            return (a + b) / 2;
        }

        // afina um mínimo: onde a derivada passa de negativa a positiva (muito preciso);
        // se a função não tiver derivada ali (ex.: |x|), usa a secção dourada
        double refinarExtremo(java.util.function.DoubleUnaryOperator f, double a, double b) {
            java.util.function.DoubleUnaryOperator d = x -> {
                double h = 1e-6 * Math.max(1, Math.abs(x));
                return (f.applyAsDouble(x + h) - f.applyAsDouble(x - h)) / (2 * h);
            };
            double da = d.applyAsDouble(a), db = d.applyAsDouble(b);
            if (finito(da) && finito(db) && da < 0 && db > 0) {
                double r = bisseccao(d, a, b);
                double rd = minimoDourado(f, a, b);
                return f.applyAsDouble(r) <= f.applyAsDouble(rd) + 1e-12 * Math.max(1, Math.abs(f.applyAsDouble(rd))) ? r : rd;
            }
            return minimoDourado(f, a, b);
        }

        double minimoDourado(java.util.function.DoubleUnaryOperator f, double a, double b) {
            final double r = (Math.sqrt(5) - 1) / 2;
            double c = b - r * (b - a), d = a + r * (b - a);
            double fc = f.applyAsDouble(c), fd = f.applyAsDouble(d);
            for (int i = 0; i < 120; i++) {
                if (fc < fd) { b = d; d = c; fd = fc; c = b - r * (b - a); fc = f.applyAsDouble(c); }
                else         { a = c; c = d; fc = fd; d = a + r * (b - a); fd = f.applyAsDouble(d); }
            }
            return (a + b) / 2;
        }

        boolean finito(double v) { return !Double.isNaN(v) && !Double.isInfinite(v); }

        // tira o ruído dos últimos algarismos (1.41421356237 em vez de 1.4142135623730951)
        double limpar(double v) {
            if (v == 0 || !finito(v)) return v;
            double r = new java.math.BigDecimal(v).round(new java.math.MathContext(10)).doubleValue();
            return Math.abs(r) < 1e-12 * Math.max(1, escala) ? 0 : r;
        }

        // a derivada é calculada numericamente (erro ~1E-8): abaixo disso é 0
        double limparDerivada(double d, double y) {
            if (!finito(d)) return d;
            return Math.abs(d) < 1e-7 * Math.max(1, finito(y) ? Math.abs(y) : 1) ? 0 : limpar(d);
        }

        double unidadePorPixel() { return 2 * escala / Math.max(1, getWidth()); }
        double paraX(int px) { return cx + (px - getWidth() / 2.0) * unidadePorPixel(); }
        double paraY(int py) { return cy - (py - getHeight() / 2.0) * unidadePorPixel() * razao; }
        double ecraX(double x) { return getWidth() / 2.0 + (x - cx) / unidadePorPixel(); }
        double ecraY(double y) { return getHeight() / 2.0 - (y - cy) / (unidadePorPixel() * razao); }

        // passo "redondo" para a grelha (1, 2, 5, 10, 20...)
        double passoGrelha() { return passoRedondo(escala / 5); }
        double passoGrelhaY() { return razao == 1 ? passoGrelha() : passoRedondo(escala / 5 * razao); }

        double passoRedondo(double bruto) {
            double p = Math.pow(10, Math.floor(Math.log10(bruto)));
            double n = bruto / p;
            return (n < 1.5 ? 1 : n < 3.5 ? 2 : n < 7.5 ? 5 : 10) * p;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();

            Shape fundo = new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 16, 16);
            g2.setColor(est.cartao);
            g2.fill(fundo);
            g2.clip(fundo);

            // grelha
            double passo = passoGrelha();
            Color grelha = misturar(est.cartao, est.texto, 0.10f);
            Color eixo = misturar(est.cartao, est.texto, 0.55f);
            g2.setFont(new Font(est.fonte, Font.PLAIN, Math.max(11, est.tamanho - 4)));
            FontMetrics fm = g2.getFontMetrics();
            double x0 = Math.ceil(paraX(0) / passo) * passo;
            for (double x = x0; x <= paraX(w); x += passo) {
                int px = (int) Math.round(ecraX(x));
                g2.setColor(grelha);
                g2.drawLine(px, 0, px, h);
            }
            double passoY = passoGrelhaY();
            double y0 = Math.ceil(paraY(h) / passoY) * passoY;
            for (double y = y0; y <= paraY(0); y += passoY) {
                int py = (int) Math.round(ecraY(y));
                g2.setColor(grelha);
                g2.drawLine(0, py, w, py);
            }

            // eixos (presos à borda quando saem da vista) e números
            int ex = (int) Math.round(Math.max(0, Math.min(w - 1, ecraX(0))));
            int ey = (int) Math.round(Math.max(0, Math.min(h - 1, ecraY(0))));
            g2.setColor(eixo);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawLine(0, ey, w, ey);
            g2.drawLine(ex, 0, ex, h);
            g2.setColor(misturar(est.texto, est.cartao, 0.25f));
            for (double x = x0; x <= paraX(w); x += passo) {
                if (Math.abs(x) < passo / 2) continue;
                String s = Calculadora.formatar(Math.rint(x / passo) * passo);
                int px = (int) Math.round(ecraX(x));
                int ty = ey + fm.getAscent() + 3;
                if (ty > h - 2) ty = ey - 4;
                g2.drawString(s, px - fm.stringWidth(s) / 2, ty);
            }
            for (double y = y0; y <= paraY(0); y += passoY) {
                if (Math.abs(y) < passoY / 2) continue;
                String s = Calculadora.formatar(Math.rint(y / passoY) * passoY);
                int py = (int) Math.round(ecraY(y));
                int tx = ex + 5;
                if (tx + fm.stringWidth(s) > w - 2) tx = ex - fm.stringWidth(s) - 5;
                g2.drawString(s, tx, py + fm.getAscent() / 2 - 1);
            }

            // curvas: um ponto por pixel e mais pontos onde a curva é inclinada (para ficar lisa);
            // corta a linha nas descontinuidades (ex.: 1/x em 0)
            g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            ArrayList<double[]> pontos = new ArrayList<>();      // zeros, mínimos, máximos e corte no eixo y
            for (int i = 0; i < funcoes.size(); i++) {
                Calculadora.Expressao f = funcoes.get(i);
                if (f == null) continue;
                g2.setColor(corFuncao(i));
                Path2D caminho = new Path2D.Double();
                boolean aDesenhar = false;
                double ultimoY = 0, ultimoPx = 0, ultimoValor = Double.NaN, ultimaSubida = Double.NaN;
                for (int px = 0; px <= w; px++) {
                    double y = f.valor(paraX(px));
                    if (Double.isNaN(y) || Double.isInfinite(y)) { aDesenhar = false; ultimoValor = Double.NaN; ultimaSubida = Double.NaN; continue; }
                    double py = ecraY(y);
                    if (py < -h * 4 || py > h * 5) { aDesenhar = false; ultimoValor = Double.NaN; ultimaSubida = Double.NaN; continue; }
                    if (aDesenhar && Math.abs(py - ultimoY) > h * 1.5) aDesenhar = false;
                    if (aDesenhar) {
                        // troço inclinado: pontos intermédios para não aparecerem "bicos"
                        int partes = (int) Math.min(24, Math.abs(py - ultimoY) / 2);
                        for (int k = 1; k < partes; k++) {
                            double sx = ultimoPx + (px - ultimoPx) * (double) k / partes;
                            double sy = f.valor(paraX(0) + sx * unidadePorPixel());
                            if (finito(sy)) caminho.lineTo(sx, ecraY(sy));
                        }
                        caminho.lineTo(px, py);
                    } else {
                        caminho.moveTo(px, py);
                    }
                    // pontos especiais, marcados como na NumWorks
                    if (finito(ultimoValor)) {
                        if (y == 0 || (Math.signum(y) != Math.signum(ultimoValor) && Math.abs(py - ultimoY) < h)) {
                            double xz = paraX(px - 1) + unidadePorPixel() * Math.abs(ultimoValor) / Math.max(1e-300, Math.abs(ultimoValor) + Math.abs(y));
                            pontos.add(new double[]{ecraX(xz), ecraY(0), i});
                        }
                        double subida = y - ultimoValor;
                        if (finito(ultimaSubida) && subida != 0 && Math.signum(subida) != Math.signum(ultimaSubida)) {
                            pontos.add(new double[]{px - 1, ultimoY, i});
                        }
                        ultimaSubida = subida;
                    }
                    if (px == (int) Math.round(ecraX(0))) pontos.add(new double[]{px, py, i});
                    aDesenhar = true;
                    ultimoY = py;
                    ultimoPx = px;
                    ultimoValor = y;
                }
                g2.draw(caminho);
            }
            g2.setStroke(new BasicStroke(1.5f));
            // com muitos pontos (ex.: sin(x) com a vista afastada) as bolinhas atrapalham: só se mostram até 12 por curva
            int[] porCurva = new int[funcoes.size()];
            for (double[] pt : pontos) porCurva[(int) pt[2]]++;
            for (double[] pt : pontos) {
                if (porCurva[(int) pt[2]] > 12) continue;
                g2.setColor(est.cartao);
                g2.fill(new Ellipse2D.Double(pt[0] - 4.5, pt[1] - 4.5, 9, 9));
                g2.setColor(misturar(corFuncao((int) pt[2]), est.texto, 0.45f));
                g2.fill(new Ellipse2D.Double(pt[0] - 3.5, pt[1] - 3.5, 7, 7));
            }

            // área do integral: entre a curva e o eixo dos x, de a a b
            if (mostrarIntegral && etiqueta != null && cursorAtivo()) {
                Calculadora.Expressao f = funcoes.get(curva);
                double xa = Math.min(intA, intB), xb = Math.max(intA, intB);
                int pa = (int) Math.floor(ecraX(xa)), pb = (int) Math.ceil(ecraX(xb));
                Path2D area = new Path2D.Double();
                double eixoArea = ecraY(0);
                area.moveTo(ecraX(xa), eixoArea);
                for (int px = Math.max(pa, -2); px <= Math.min(pb, w + 2); px++) {
                    double x = Math.max(xa, Math.min(xb, paraX(px)));
                    double y = f.valor(x);
                    if (finito(y)) area.lineTo(ecraX(x), Math.max(-h * 4, Math.min(h * 5, ecraY(y))));
                }
                area.lineTo(ecraX(xb), eixoArea);
                area.closePath();
                Color cor = corFuncao(curva);
                g2.setColor(new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), 80));
                g2.fill(area);
                g2.setColor(cor);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new Line2D.Double(ecraX(xa), 0, ecraX(xa), h));
                g2.draw(new Line2D.Double(ecraX(xb), 0, ecraX(xb), h));
            }
            // reta tangente no ponto do cursor
            if (tangente && cursorAtivo()) {
                double yt = valorCursor(), m = derivada(funcoes.get(curva), cursorX);
                if (finito(yt) && finito(m)) {
                    Color cor = corFuncao(curva);
                    g2.setColor(misturar(cor, est.texto, 0.35f));
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10, new float[]{9, 6}, 0));
                    double xe = paraX(0), xd = paraX(w);
                    g2.draw(new Line2D.Double(0, ecraY(yt + m * (xe - cursorX)), w, ecraY(yt + m * (xd - cursorX))));
                }
            }

            // curvas de regressão das listas (por baixo dos pontos)
            for (int p = 0; p < N_PLOTS && !listas.isEmpty(); p++) {
                if (!plotLigado[p] || coefReg[p] == null) continue;
                g2.setColor(misturar(corPlot(p), est.cartao, 0.15f));
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10, new float[]{8, 5}, 0));
                Path2D curvaReg = new Path2D.Double();
                boolean dentro = false;
                for (int px = 0; px <= w; px++) {
                    double y = valorRegressao(p, paraX(px));
                    double py = finito(y) ? ecraY(y) : Double.NaN;
                    if (!finito(py) || py < -h * 4 || py > h * 5) { dentro = false; continue; }
                    if (dentro) curvaReg.lineTo(px, py); else curvaReg.moveTo(px, py);
                    dentro = true;
                }
                g2.draw(curvaReg);
            }
            // gráficos de dados das listas (Plot1…Plot3): quadradinhos, ligados por linhas se for o tipo "linha"
            int caixas = 0;
            for (int p = 0; p < N_PLOTS && !listas.isEmpty(); p++) {
                if (!plotLigado[p]) continue;
                if (plotTipo[p] == 2) { desenharHistograma(g2, p); continue; }
                if (plotTipo[p] == 3) { desenharCaixa(g2, p, caixas++); continue; }
                ArrayList<double[]> pts = pontosPlot(p);
                if (pts.isEmpty()) continue;
                Color cor = corPlot(p);
                if (plotTipo[p] == 1 && pts.size() > 1) {
                    g2.setColor(cor);
                    g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    Path2D linha = new Path2D.Double();
                    linha.moveTo(ecraX(pts.get(0)[0]), ecraY(pts.get(0)[1]));
                    for (int k = 1; k < pts.size(); k++) linha.lineTo(ecraX(pts.get(k)[0]), ecraY(pts.get(k)[1]));
                    g2.draw(linha);
                }
                for (double[] pt : pts) {
                    double px = ecraX(pt[0]), py = ecraY(pt[1]);
                    if (px < -10 || px > w + 10 || py < -10 || py > h + 10) continue;
                    g2.setColor(est.cartao);
                    g2.fill(new Rectangle2D.Double(px - 5, py - 5, 10, 10));
                    g2.setColor(cor);
                    g2.fill(new Rectangle2D.Double(px - 3.5, py - 3.5, 7, 7));
                }
            }

            Font fonteInfo = new Font(est.fonte, Font.PLAIN, Math.max(12, est.tamanho - 2));
            g2.setFont(fonteInfo);
            fm = g2.getFontMetrics();

            // equações das regressões no canto de cima
            int ly = 10;
            for (int p = 0; p < N_PLOTS && !listas.isEmpty(); p++) {
                String txt = null;
                if (plotLigado[p] && coefReg[p] != null) txt = "Plot" + (p + 1) + ":" + textoRegressao(p);
                else if (plotLigado[p] && plotTipo[p] == 2 && dadosFreq(p) != null)
                    txt = "Plot" + (p + 1) + ":  " + textoExtra(4) + ",  " + textoExtra(7) + " = " + curto(classesHistograma(dadosFreq(p))[1]);
                if (txt == null) continue;
                int lw = fm.stringWidth(txt) + 20, lh = fm.getHeight() + 8;
                g2.setColor(misturar(est.cartao, est.fundo, 0.35f));
                g2.fillRoundRect(10, ly, lw, lh, 10, 10);
                g2.setColor(corPlot(p));
                g2.drawString(txt, 20, ly + 4 + fm.getAscent());
                ly += lh + 6;
            }

            // rato perto de uma curva: bolinha a mostrar onde o clique põe o cursor
            if (rato != null && arrasto == null) {
                double x = paraX(rato.x);
                for (int i = 0; i < funcoes.size(); i++) {
                    if (funcoes.get(i) == null) continue;
                    double y = funcoes.get(i).valor(x);
                    if (!finito(y) || Math.abs(ecraY(y) - rato.y) > 14) continue;
                    double py = ecraY(y);
                    g2.setStroke(new BasicStroke(2f));
                    g2.setColor(corFuncao(i));
                    g2.draw(new Ellipse2D.Double(rato.x - 5, py - 5, 10, 10));
                    break;
                }
            }

            // cursor na curva: linhas tracejadas até aos eixos e um ponto
            if (cursorAtivo()) {
                double y = valorCursor();
                Color cor = corFuncao(curva);
                double px = ecraX(cursorX);
                if (finito(y)) {
                    double py = ecraY(y);
                    g2.setColor(new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), 150));
                    g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{5, 4}, 0));
                    g2.draw(new Line2D.Double(px, py, px, ey));
                    g2.draw(new Line2D.Double(px, py, ex, py));
                    g2.setColor(est.cartao);
                    g2.fill(new Ellipse2D.Double(px - 7, py - 7, 14, 14));
                    g2.setColor(cor);
                    g2.fill(new Ellipse2D.Double(px - 5, py - 5, 10, 10));
                } else {
                    g2.setColor(new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), 150));
                    g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{5, 4}, 0));
                    g2.draw(new Line2D.Double(px, 0, px, h));
                }

                // caixa em baixo: nome da curva, x, y e o declive (f'(x)) nesse ponto
                String nome = nomeFuncao(curva) + "(x)";
                String yTxt = finito(y) ? Calculadora.formatar(limpar(y)) : "—";
                double dv = derivada(funcoes.get(curva), cursorX);
                String info = "x = " + Calculadora.formatar(limpar(cursorX)) + "    y = " + yTxt
                        + (finito(dv) ? "    " + nomeFuncao(curva) + "′(x) = " + Calculadora.formatar(limparDerivada(dv, y)) : "");
                int largura = fm.stringWidth(nome) + 14 + fm.stringWidth(info) + 24;
                int alto = fm.getHeight() + 10;
                int bx = 8, by = h - alto - 8;
                g2.setColor(misturar(est.cartao, est.fundo, 0.35f));
                g2.fillRoundRect(bx, by, largura, alto, 10, 10);
                g2.setColor(cor);
                g2.setFont(fonteInfo.deriveFont(Font.BOLD));
                g2.drawString(nome, bx + 12, by + 5 + fm.getAscent());
                g2.setFont(fonteInfo);
                g2.setColor(est.texto);
                g2.drawString(info, bx + 12 + fm.stringWidth(nome) + 14, by + 5 + fm.getAscent());
            }

            // com a tangente ligada e sem outro resultado, a equação da tangente aparece nesse lugar
            String rotulo = etiqueta;
            boolean rotuloTangente = false;
            if (rotulo == null && tangente && cursorAtivo()) {
                double yt = valorCursor(), m = derivada(funcoes.get(curva), cursorX);
                if (finito(yt) && finito(m)) {
                    double mm = limparDerivada(m, yt), b = limpar(yt - mm * cursorX);
                    if (Math.abs(b) < 1e-12) b = 0;
                    String mx = mm == 0 ? "" : mm == 1 ? "x" : mm == -1 ? "−x" : Calculadora.formatar(mm) + "x";
                    String bt = mx.isEmpty() ? Calculadora.formatar(b) : b == 0 ? "" : (b < 0 ? " − " : " + ") + Calculadora.formatar(Math.abs(b));
                    rotulo = textoExtra(0) + ":  y = " + mx + bt;
                    rotuloTangente = true;
                }
            }
            if (rotulo != null) {
                String etiqueta = rotulo;
                boolean etiquetaErro = this.etiquetaErro && !rotuloTangente;
                int alto = fm.getHeight() + 8;
                int by = h - (fm.getHeight() + 10) - 8 - alto - 6;
                int largura = fm.stringWidth(etiqueta) + 20;
                g2.setColor(etiquetaErro ? new Color(239, 68, 68) : (cursorAtivo() ? corFuncao(curva) : est.destaque));
                g2.fillRoundRect(8, by, largura, alto, 10, 10);
                g2.setColor(Color.WHITE);
                g2.setFont(fonteInfo.deriveFont(Font.BOLD));
                g2.drawString(etiqueta, 18, by + 4 + fm.getAscent());
                g2.setFont(fonteInfo);
            }

            // coordenadas debaixo do rato (canto de cima)
            if (rato != null) {
                String s = "x = " + Calculadora.formatar(arred(paraX(rato.x))) + "   y = " + Calculadora.formatar(arred(paraY(rato.y)));
                g2.setColor(misturar(est.cartao, est.fundo, 0.3f));
                g2.fillRoundRect(8, 8, fm.stringWidth(s) + 16, fm.getHeight() + 6, 10, 10);
                g2.setColor(misturar(est.texto, est.cartao, 0.2f));
                g2.drawString(s, 16, 11 + fm.getAscent());
            }
            g2.dispose();

            // a curva do cursor pode ter mudado (setas ↑ ↓ ou clique): o "f(x) =" da barra acompanha
            SwingUtilities.invokeLater(UnifildGraph.this::atualizarValorY);

            // contorno (mais forte com o foco do teclado)
            Graphics2D g3 = (Graphics2D) g.create();
            g3.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g3.setColor(isFocusOwner() ? est.destaque : est.borda);
            g3.setStroke(new BasicStroke(isFocusOwner() ? 2f : 1f));
            g3.draw(new RoundRectangle2D.Float(1, 1, w - 3, h - 3, 16, 16));
            g3.dispose();
        }

        // integral de a a b da curva do cursor (Simpson adaptativo); a área fica sombreada no gráfico
        void calcularIntegral(double a, double b) {
            requestFocusInWindow();
            if (!haCurvas()) return;
            if (!cursorAtivo()) ligarCursor(Math.max(Math.min(a, b), Math.min(Math.max(a, b), cx)));
            Calculadora.Expressao f = funcoes.get(curva);
            double v = integrar(f::valor, a, b);
            intA = a;
            intB = b;
            mostrarIntegral = finito(v);
            etiqueta = "∫ [" + Calculadora.formatar(limpar(a)) + " ; " + Calculadora.formatar(limpar(b)) + "]  "
                    + nomeFuncao(curva) + "(x) dx = " + (finito(v) ? Calculadora.formatar(limparIntegral(v)) : "—");
            etiquetaErro = !finito(v);
            repaint();
        }

        double limparIntegral(double v) {
            if (Math.abs(v) < 1e-10) return 0;
            return new java.math.BigDecimal(v).round(new java.math.MathContext(10)).doubleValue();
        }

        void alternarTangente() {
            requestFocusInWindow();
            tangente = !tangente;
            if (tangente && !cursorAtivo() && haCurvas()) ligarCursor(cx);
            marcarTangente();
            repaint();
        }

        // histograma: barras com a altura da frequência de cada classe
        void desenharHistograma(Graphics2D g2, int p) {
            double[][] d = dadosFreq(p);
            if (d == null) return;
            double[] h = classesHistograma(d);
            Color cor = corPlot(p);
            for (int i = 0; i < (int) h[2]; i++) {
                double f = h[3 + i];
                if (f <= 0) continue;
                double x0 = ecraX(h[0] + i * h[1]), x1 = ecraX(h[0] + (i + 1) * h[1]);
                double y0 = ecraY(0), y1 = ecraY(f);
                Rectangle2D.Double r = new Rectangle2D.Double(x0, Math.min(y0, y1), x1 - x0, Math.abs(y0 - y1));
                g2.setColor(new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), 90));
                g2.fill(r);
                g2.setColor(cor);
                g2.setStroke(new BasicStroke(1.6f));
                g2.draw(r);
            }
        }

        // diagrama de extremos e quartis: numa faixa do ecrã (como na TI-84), uma por baixo da outra
        void desenharCaixa(Graphics2D g2, int p, int ordem) {
            double[][] d = dadosFreq(p);
            if (d == null) return;
            double[] e = estatisticas(d[0], d[1]);
            if (!finito(e[7])) return;
            Color cor = corPlot(p);
            double yc = 70 + ordem * 56, meia = 16;
            double xmin = ecraX(e[6]), q1 = ecraX(e[7]), med = ecraX(e[8]), q3 = ecraX(e[9]), xmax = ecraX(e[10]);
            g2.setStroke(new BasicStroke(2f));
            g2.setColor(cor);
            g2.draw(new Line2D.Double(xmin, yc, q1, yc));
            g2.draw(new Line2D.Double(q3, yc, xmax, yc));
            g2.draw(new Line2D.Double(xmin, yc - meia / 2, xmin, yc + meia / 2));
            g2.draw(new Line2D.Double(xmax, yc - meia / 2, xmax, yc + meia / 2));
            Rectangle2D.Double caixa = new Rectangle2D.Double(q1, yc - meia, q3 - q1, 2 * meia);
            g2.setColor(new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), 70));
            g2.fill(caixa);
            g2.setColor(cor);
            g2.draw(caixa);
            g2.setStroke(new BasicStroke(3f));
            g2.draw(new Line2D.Double(med, yc - meia, med, yc + meia));
        }

        // arredonda à precisão do ecrã para não mostrar 0.30000000004
        private double arred(double v) {
            double u = unidadePorPixel();
            double casas = Math.pow(10, Math.floor(Math.log10(u)));
            return Math.rint(v / casas) * casas;
        }
    }

    // ===================== EQUAÇÕES =====================
    private JPanel construirEquacoes() {
        JPanel campos = new JPanel(new GridLayout(3, 1, 0, 6));
        campos.setOpaque(false);
        String[] iniciais = {"", "", ""};
        for (int i = 0; i < 3; i++) {
            camposEquacao[i] = new Campo();
            camposEquacao[i].setText(iniciais[i]);
            final int n = i;
            camposEquacao[i].addActionListener(e -> resolver());
            camposEquacao[i].addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_DOWN && n < 2) { camposEquacao[n + 1].requestFocusInWindow(); e.consume(); }
                    else if (e.getKeyCode() == KeyEvent.VK_UP && n > 0) { camposEquacao[n - 1].requestFocusInWindow(); e.consume(); }
                }
            });
            campos.add(camposEquacao[i]);
        }

        btnResolver = new Botao(false);
        btnResolver.setFocusable(false);
        btnResolver.addActionListener(e -> resolver());

        JPanel topo = new JPanel(new BorderLayout(10, 0));
        topo.setOpaque(false);
        topo.add(campos, BorderLayout.CENTER);
        JPanel b = new JPanel(new BorderLayout());
        b.setOpaque(false);
        b.add(btnResolver, BorderLayout.SOUTH);
        topo.add(b, BorderLayout.EAST);

        painelSolucoes = new JPanel();
        painelSolucoes.setLayout(new BoxLayout(painelSolucoes, BoxLayout.Y_AXIS));
        painelSolucoes.setOpaque(false);
        JPanel envolvente = new JPanel(new BorderLayout());
        envolvente.setOpaque(false);
        envolvente.add(painelSolucoes, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(envolvente);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel centro = new JPanel(new BorderLayout(0, 12));
        centro.setOpaque(false);
        centro.add(topo, BorderLayout.NORTH);
        centro.add(scroll, BorderLayout.CENTER);
        JPanel teclado = criarTeclado(camposEquacao,
                new String[][]{{"◀", "#esq"}, {"▶", "#dir"}, {"x", "x"}, {"y", "y"}, {"z", "z"}, {"=", "="}},
                this::resolver);
        return pagina(centro, dica(), teclado);
    }

    private void resolver() {
        ArrayList<String> linhas = new ArrayList<>();
        try {
            linhas = new SolucionadorEquacoes(motor).resolver(textosEquacoes(), t);
        } catch (Calculadora.ErroSintaxe e) {
            linhas.add("!" + t.get("calcSyntax"));
        }
        painelSolucoes.removeAll();
        for (String l : linhas) {
            boolean erro = l.startsWith("!"), nota = l.startsWith("~");
            JLabel lbl = new JLabel(erro || nota ? l.substring(1) : l);
            lbl.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
            lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            if (erro) {
                lbl.setForeground(new Color(239, 68, 68));
                lbl.setFont(new Font(est.fonte, Font.BOLD, est.tamanho + 1));
            } else if (nota) {
                lbl.setForeground(misturar(est.texto, est.fundo, 0.4f));
                lbl.setFont(new Font(est.fonte, Font.ITALIC, Math.max(12, est.tamanho - 2)));
            } else {
                lbl.setForeground(est.resultado);
                lbl.setFont(new Font(est.fonte, Font.BOLD, est.tamanho + 4));
            }
            painelSolucoes.add(lbl);
        }
        painelSolucoes.revalidate();
        painelSolucoes.repaint();
        guardarEquacoes(linhas);
    }

    private String[] textosEquacoes() {
        String[] r = new String[3];
        for (int i = 0; i < 3; i++) r[i] = camposEquacao[i].getText();
        return r;
    }

    // ===================== TABELA PERIÓDICA =====================
    private JPanel construirTabela() {
        tabela = new TabelaPeriodica();
        return pagina(tabela, dica());
    }

    // a tabela precisa das cores e do tipo de letra atuais
    class TabelaPeriodica extends TabelaPeriodicaBase {
        TabelaPeriodica() { super(); }
        @Override Estilo estilo() { return est; }
    }
}
