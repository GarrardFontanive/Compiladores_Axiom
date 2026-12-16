package src;

import java.util.*;

public class TabelaSimbolos {

    public static final class Simbolo {
        public final int id;
        public final int escopo;
        public final String nome;
        public final Tipo tipo;
        public final boolean constante;
        public final int dimensoes;
        public int linhas;
        public int colunas;
        public final int linhaDeclaracao;
        public final String rotuloAssembly;
        public final Set<Integer> usos = new LinkedHashSet<>();

        public Simbolo(
                int id,
                int escopo,
                String nome,
                Tipo tipo,
                boolean constante,
                int dimensoes,
                int linhas,
                int colunas,
                int linhaDeclaracao,
                String rotuloAssembly
        ) {
            this.id = id;
            this.escopo = escopo;
            this.nome = nome;
            this.tipo = tipo;
            this.constante = constante;
            this.dimensoes = dimensoes;
            this.linhas = linhas;
            this.colunas = colunas;
            this.linhaDeclaracao = linhaDeclaracao;
            this.rotuloAssembly = rotuloAssembly;
        }

        public String tipoFormatado() {
            return tipo.nomeAxiom() + "[]".repeat(dimensoes);
        }

        public String categoriaFormatada() {
            String base = constante
                    ? "Constante"
                    : dimensoes == 0 ? "Variavel" : dimensoes == 1 ? "Vetor" : "Matriz";
            if (dimensoes == 1) {
                return base + " " + (linhas > 0 ? linhas : "?");
            }
            if (dimensoes == 2) {
                return base + " " + (linhas > 0 ? linhas : "?") + "x" + (colunas > 0 ? colunas : "?");
            }
            return base;
        }

        public int totalElementos() {
            return switch (dimensoes) {
                case 0 -> 1;
                case 1 -> linhas;
                default -> linhas * colunas;
            };
        }
    }

    private static final class Escopo {
        final int id;
        final Map<String, Simbolo> mapa = new HashMap<>();

        Escopo(int id) {
            this.id = id;
        }
    }

    private final Deque<Escopo> pilhaEscopos = new ArrayDeque<>();
    private final List<Simbolo> todosSimbolos = new ArrayList<>();
    private final Map<Token, Simbolo> vinculos = new IdentityHashMap<>();
    private int proximoEscopoId = 0;
    private int contadorRotulos = 0;

    public TabelaSimbolos() {
        entrarEscopo();
    }

    public int entrarEscopo() {
        int id = proximoEscopoId++;
        pilhaEscopos.push(new Escopo(id));
        return id;
    }

    public void sairEscopo() {
        if (pilhaEscopos.size() > 1) {
            pilhaEscopos.pop();
        }
    }

    public int profundidadeEscopo() {
        return pilhaEscopos.size();
    }

    public boolean existeNoEscopoAtual(String nome) {
        return pilhaEscopos.peek().mapa.containsKey(nome);
    }

    public Simbolo declarar(
            Token nomeToken,
            Tipo tipo,
            boolean constante,
            int dimensoes,
            int linhas,
            int colunas
    ) {
        Escopo atual = pilhaEscopos.peek();
        String rotulo = "var_" + (++contadorRotulos);
        Simbolo simbolo = new Simbolo(
                todosSimbolos.size() + 1,
                atual.id,
                nomeToken.valor,
                tipo,
                constante,
                dimensoes,
                linhas,
                colunas,
                nomeToken.linha,
                rotulo
        );
        atual.mapa.put(nomeToken.valor, simbolo);
        todosSimbolos.add(simbolo);
        vinculos.put(nomeToken, simbolo);
        return simbolo;
    }

    public Simbolo buscar(Token nomeToken) {
        for (Escopo escopo : pilhaEscopos) {
            Simbolo s = escopo.mapa.get(nomeToken.valor);
            if (s != null) {
                s.usos.add(nomeToken.linha);
                vinculos.put(nomeToken, s);
                return s;
            }
        }
        return null;
    }

    public List<Simbolo> getSimbolos() {
        return Collections.unmodifiableList(todosSimbolos);
    }

    public Map<Token, Simbolo> getVinculos() {
        return Collections.unmodifiableMap(vinculos);
    }
}
