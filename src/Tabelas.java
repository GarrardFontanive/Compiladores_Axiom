
package src;

import java.util.*;

public class Tabelas {

    private static final Set<String> TIPOS = Set.of(
            "int", "double", "String", "boolean"
    );

    private static class Simbolo {

        int id, escopo, linha;
        String nome, tipo, categoria;

        Set<Integer> usos = new LinkedHashSet<>();

        Simbolo(int id, int escopo, Token t,
                String tipo, String categoria) {

            this.id = id;
            this.escopo = escopo;
            this.linha = t.linha;
            this.nome = t.valor;
            this.tipo = tipo;
            this.categoria = categoria;
        }
    }

    private static class EntradaLexica {

        Token token;
        String gerado, ref;

        Set<Integer> linhas = new LinkedHashSet<>();

        EntradaLexica(Token t, String gerado, String ref) {
            token = t;
            this.gerado = gerado;
            this.ref = ref;
        }
    }

    private static boolean eh(Token t, String valor) {

        return (t.tipo == TipoToken.PALAVRA_RESERVADA
                || t.tipo == TipoToken.DELIMITADOR
                || t.tipo == TipoToken.OPERADOR_ATRIBUICAO)
                && t.valor.equals(valor);
    }

    // Localiza o fechamento de um bloco
    private static int fechar(List<Token> ts, int inicio,
                              String abre, String fecha) {

        int nivel = 0;

        for (int i = inicio; i < ts.size(); i++) {

            if (eh(ts.get(i), abre)) nivel++;

            if (eh(ts.get(i), fecha) && --nivel == 0) {
                return i;
            }
        }

        return -1;
    }

    private static int contarElementosLista(List<Token> ts, int abreIdx, int fechaIdx) {
        if (fechaIdx <= abreIdx + 1) {
            return 0;
        }
        int quantidade = 1;
        int nivel = 0;
        for (int k = abreIdx + 1; k < fechaIdx; k++) {
            if (eh(ts.get(k), "[") || eh(ts.get(k), "(")) {
                nivel++;
            } else if (eh(ts.get(k), "]") || eh(ts.get(k), ")")) {
                nivel--;
            } else if (nivel == 0 && eh(ts.get(k), ",")) {
                quantidade++;
            }
        }
        return quantidade;
    }

    private static String linhas(Set<Integer> ns) {
        return ns.isEmpty() ? "-" : ns.toString();
    }

    public static void mostrar(List<Token> ts, int totalLinhas) {
        mostrar(ts, totalLinhas, null, true, true, true);
    }

    public static void mostrar(List<Token> ts, int totalLinhas, TabelaSimbolos tabela) {
        mostrar(ts, totalLinhas, tabela, true, true, true);
    }

    public static void mostrarSimbolos(List<Token> ts, int totalLinhas) {
        mostrar(ts, totalLinhas, null, true, false, false);
    }

    public static void mostrarSimbolos(List<Token> ts, int totalLinhas, TabelaSimbolos tabela) {
        mostrar(ts, totalLinhas, tabela, true, false, false);
    }

    public static void mostrarLexica(List<Token> ts, int totalLinhas) {
        mostrar(ts, totalLinhas, null, false, true, false);
    }

    public static void mostrarBlocos(List<Token> ts, int totalLinhas) {
        mostrar(ts, totalLinhas, null, false, false, true);
    }

    public static void mostrarBlocos(List<Token> ts, int totalLinhas, TabelaSimbolos tabela) {
        mostrar(ts, totalLinhas, tabela, false, false, true);
    }

    private static void mostrar(List<Token> ts, int totalLinhas,
                                TabelaSimbolos tabelaSemantica,
                                boolean exibirSimbolos,
                                boolean exibirLexica,
                                boolean exibirBlocos) {

        List<Simbolo> simbolos = new ArrayList<>();

        Map<Token, Simbolo> vinculos =
                new IdentityHashMap<>();

        Map<Integer, Simbolo> declaracoes =
                new HashMap<>();

        Deque<Map<String, Simbolo>> pilha =
                new ArrayDeque<>();

        Deque<Integer> escopos = new ArrayDeque<>();

        pilha.push(new HashMap<>());
        escopos.push(0);

        int ultimoEscopo = 0;
        int inicioDecl = -1;
        int fimDecl = -1;
        int fimDeclIndice = -1;

        // Reconhecimento dos simbolos e escopos
        for (int i = 0; i < ts.size(); i++) {

            Token t = ts.get(i);

            if (eh(t, "{")) {

                pilha.push(new HashMap<>());
                escopos.push(++ultimoEscopo);
            }

            if (eh(t, "}") && pilha.size() > 1) {

                pilha.pop();
                escopos.pop();
            }

            // Reconhecimento de declaracoes
            if (t.tipo == TipoToken.PALAVRA_RESERVADA
                    && TIPOS.contains(t.valor)) {

                int j = i + 1;

                List<String> dimensoes = new ArrayList<>();

                // Vetores e matrizes
                while (j < ts.size() && eh(ts.get(j), "[")) {

                    int fim = fechar(ts, j, "[", "]");

                    if (fim < 0) break;

                    StringBuilder tamanho = new StringBuilder();

                    for (int k = j + 1; k < fim; k++) {
                        tamanho.append(ts.get(k).valor);
                    }

                    dimensoes.add(tamanho.toString());

                    j = fim + 1;
                }

                if (j < ts.size()
                        && ts.get(j).tipo == TipoToken.IDENTIFICADOR) {

                    boolean constante =
                            i > 0 && eh(ts.get(i - 1), "const");

                    // Determina dimensoes de vetores e matrizes inicializados
                    if ((dimensoes.size() == 1 || dimensoes.size() == 2)
                            && j + 2 < ts.size()
                            && eh(ts.get(j + 1), "=")
                            && eh(ts.get(j + 2), "[")) {

                        int fe = fechar(ts, j + 2, "[", "]");

                        if (fe >= 0) {
                            if (dimensoes.get(0).isEmpty()) {
                                dimensoes.set(0, Integer.toString(contarElementosLista(ts, j + 2, fe)));
                            }
                            if (dimensoes.size() == 2 && dimensoes.get(1).isEmpty()
                                    && j + 3 < fe && eh(ts.get(j + 3), "[")) {
                                int feLinha = fechar(ts, j + 3, "[", "]");
                                if (feLinha >= 0) {
                                    dimensoes.set(1, Integer.toString(contarElementosLista(ts, j + 3, feLinha)));
                                }
                            }
                        }
                    }

                    String categoria = constante
                            ? "Constante"
                            : dimensoes.isEmpty()
                            ? "Variavel"
                            : dimensoes.size() == 1
                            ? "Vetor"
                            : "Matriz";

                    if (!dimensoes.isEmpty()) {

                        categoria += " " + String.join(
                                "x",
                                dimensoes.stream()
                                        .map(d -> d.isEmpty() ? "?" : d)
                                        .toList()
                        );
                    }

                    Simbolo s = new Simbolo(
                            simbolos.size() + 1,
                            escopos.peek(),
                            ts.get(j),
                            t.valor + "[]".repeat(dimensoes.size()),
                            categoria
                    );

                    simbolos.add(s);
                    declaracoes.put(j, s);

                    // Identifica o bloco inicial de declaracoes
                    if (s.escopo == 0
                            && i - (constante ? 1 : 0)
                            == fimDeclIndice + 1) {

                        if (inicioDecl < 0) {
                            inicioDecl = t.linha;
                        }

                        fimDecl = t.linha;

                        int k = j + 1;

                        while (k < ts.size()
                                && !eh(ts.get(k), ";")
                                && !eh(ts.get(k), "{")
                                && !eh(ts.get(k), "}")
                                && ts.get(k).tipo != TipoToken.FIM_ARQUIVO) {

                            k++;
                        }

                        if (k < ts.size() && eh(ts.get(k), ";")) {

                            fimDecl = ts.get(k).linha;
                            fimDeclIndice = k;
                        }
                    }
                }
            }

            // Vincula identificadores aos simbolos
            if (t.tipo == TipoToken.IDENTIFICADOR) {

                Simbolo s = declaracoes.get(i);

                if (s != null) {

                    pilha.peek().put(t.valor, s);

                } else {

                    for (Map<String, Simbolo> escopo : pilha) {

                        s = escopo.get(t.valor);

                        if (s != null) {

                            s.usos.add(t.linha);
                            break;
                        }
                    }
                }

                if (s != null) {
                    vinculos.put(t, s);
                }
            }
        }

        if (tabelaSemantica != null) {
            simbolos.clear();
            vinculos.clear();
            Map<TabelaSimbolos.Simbolo, Simbolo> mapaConversao = new IdentityHashMap<>();
            for (TabelaSimbolos.Simbolo sem : tabelaSemantica.getSimbolos()) {
                Simbolo s = new Simbolo(
                        sem.id,
                        sem.escopo,
                        new Token(TipoToken.IDENTIFICADOR, sem.nome, sem.linhaDeclaracao, 1),
                        sem.tipoFormatado(),
                        sem.categoriaFormatada()
                );
                s.usos.addAll(sem.usos);
                simbolos.add(s);
                mapaConversao.put(sem, s);
            }
            for (var entry : tabelaSemantica.getVinculos().entrySet()) {
                Simbolo s = mapaConversao.get(entry.getValue());
                if (s != null) {
                    vinculos.put(entry.getKey(), s);
                }
            }
        }

        // =====================================
        // TABELA DE SIMBOLOS
        // =====================================

        if (exibirSimbolos) {
            System.out.println("\nTABELA DE SIMBOLOS");

            System.out.printf(
                    "%-4s %-18s %-7s %-12s %-14s %-6s %s%n",
                    "ID", "Nome", "Escopo", "Tipo",
                    "Categoria", "Decl.", "Usos/fim"
            );

            System.out.printf(
                    "%-4s %-18s %-7d %-12s %-14s %-6d %d%n",
                    "-", "AutoMain", 0, "Programa",
                    "Implicito", 1, totalLinhas
            );

            for (Simbolo s : simbolos) {

                System.out.printf(
                        "%-4d %-18s %-7d %-12s %-14s %-6d %s%n",
                        s.id, s.nome, s.escopo,
                        s.tipo, s.categoria, s.linha,
                        linhas(s.usos)
                );
            }
        }

        // =====================================
        // TABELA LEXICA
        // =====================================

        if (exibirLexica) {
            Map<List<String>, EntradaLexica> lexico =
                    new LinkedHashMap<>();

            for (Token t : ts) {

                if (t.tipo == TipoToken.FIM_ARQUIVO) {
                    continue;
                }

                Simbolo s = vinculos.get(t);

                String ref = s == null ? "-" : "id" + s.id;

                String gerado = switch (t.tipo) {

                    case IDENTIFICADOR ->
                            s == null
                                    ? "<id, ?>"
                                    : "<id, " + s.id + ">";

                    case NUMERO_INTEIRO, NUMERO_REAL ->
                            "<num, " + t.valor + ">";

                    case LITERAL ->
                            "<literal, " + t.valor + ">";

                    case OPERADOR_RELACIONAL, OPERADOR_DIFERENTE ->
                            "<op_relacional, " + t.valor + ">";

                    case OPERADOR_ATRIBUICAO ->
                            "<assign, =>";

                    case OPERADOR_MATEMATICO ->
                            "<op, " + t.valor + ">";

                    case ERRO ->
                            "<erro>";

                    default ->
                            "<" + t.valor + ">";
                };

                List<String> chave = List.of(
                        t.tipo.name(), t.valor, ref
                );

                EntradaLexica e = lexico.computeIfAbsent(
                        chave,
                        k -> new EntradaLexica(t, gerado, ref)
                );

                e.linhas.add(t.linha);
            }

            System.out.println("\nTABELA LEXICA");

            System.out.printf(
                    "%-22s | %-25s | %-30s | %-6s | %s%n",
                    "Categoria", "Lexema", "Token gerado",
                    "Ref.", "Linhas"
            );

            for (EntradaLexica e : lexico.values()) {

                System.out.printf(
                        "%-22s | %-25s | %-30s | %-6s | %s%n",
                        e.token.tipo,
                        e.token.valor,
                        e.gerado,
                        e.ref,
                        linhas(e.linhas)
                );
            }
        }

        // =====================================
        // TABELA DE CODIGOS
        // =====================================

        if (exibirBlocos) {
            System.out.println("\nTABELA DE CODIGOS");

            System.out.printf(
                    "%-18s | %-8s | %-8s | %-8s | %-8s%n",
                    "Comando", "Inicio 1", "Fim 1",
                    "Inicio 2", "Fim 2"
            );

            if (inicioDecl >= 0) {

                linhaCodigo(
                        "Declaracoes",
                        inicioDecl, fimDecl, -1, -1
                );
            }

            int exec = fimDeclIndice + 1;

            boolean temExec = exec < ts.size()
                    && ts.get(exec).tipo != TipoToken.FIM_ARQUIVO;

            linhaCodigo(
                    "AutoMain",
                    1,
                    totalLinhas,
                    temExec ? ts.get(exec).linha : -1,
                    temExec ? totalLinhas : -1
            );

            Map<String, Integer> contadores = new HashMap<>();

            for (int i = 0; i < ts.size(); i++) {

                Token t = ts.get(i);

                if (t.tipo != TipoToken.PALAVRA_RESERVADA
                        || !Set.of("if", "while", "for", "do")
                        .contains(t.valor)) {

                    continue;
                }

                int j = i + 1;

                if (!t.valor.equals("do")) {

                    if (j >= ts.size() || !eh(ts.get(j), "(")) {
                        continue;
                    }

                    j = fechar(ts, j, "(", ")") + 1;

                    if (j == 0) continue;
                }

                if (j >= ts.size() || !eh(ts.get(j), "{")) {
                    continue;
                }

                int fim = fechar(ts, j, "{", "}");

                if (fim < 0) continue;

                int n = contadores.merge(
                        t.valor, 1, Integer::sum
                );

                String nome = t.valor.toUpperCase(Locale.ROOT) + n;

                int e1 = -1;
                int e2 = -1;

                // Associa o IF ao respectivo ELSE
                if (t.valor.equals("if")
                        && fim + 2 < ts.size()
                        && eh(ts.get(fim + 1), "else")
                        && eh(ts.get(fim + 2), "{")) {

                    int fe = fechar(ts, fim + 2, "{", "}");

                    if (fe >= 0) {

                        nome += " - ELSE" + n;

                        e1 = ts.get(fim + 2).linha;
                        e2 = ts.get(fe).linha;
                    }
                }

                linhaCodigo(
                        nome,
                        ts.get(j).linha,
                        ts.get(fim).linha,
                        e1, e2
                );
            }
        }
    }

    private static void linhaCodigo(
            String nome, int a, int b, int c, int d) {

        System.out.printf(
                "%-18s | %-8s | %-8s | %-8s | %-8s%n",
                nome, fmt(a), fmt(b), fmt(c), fmt(d)
        );
    }

    private static String fmt(int x) {
        return x < 0 ? "-" : Integer.toString(x);
    }
}
