package src;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import src.ast.Comando;
import src.ast.Expressao;
import src.ast.Programa;

public class AnalisadorSintatico {

    public record ResultadoSintatico(Programa programa, List<Diagnostico> erros) {}

    private static final Set<String> INICIO_COMANDO = Set.of(
            "int", "double", "String", "boolean", "const",
            "if", "while", "for", "do", "print", "input"
    );

    private static final Set<String> OPS_RELACIONAIS = Set.of(
            "==", "!=", "<>", "<", "<=", ">", ">="
    );

    private List<Token> tokens;
    private int pos;
    private final List<Diagnostico> erros = new ArrayList<>();

    private static final class ErroSintaticoLocal extends RuntimeException {
        final Diagnostico diagnostico;

        ErroSintaticoLocal(Diagnostico diagnostico) {
            super(diagnostico.toString());
            this.diagnostico = diagnostico;
        }
    }

    public ResultadoSintatico analisar(List<Token> entrada) {
        this.tokens = entrada;
        this.pos = 0;
        this.erros.clear();

        List<Comando> comandos = new ArrayList<>();
        while (atual().tipo != TipoToken.FIM_ARQUIVO) {
            Comando cmd = analisarComandoSeguro(false);
            if (cmd != null) {
                comandos.add(cmd);
            }
        }
        return new ResultadoSintatico(new Programa(List.copyOf(comandos)), List.copyOf(erros));
    }

    private Token atual() {
        return tokens.get(pos);
    }

    private boolean eh(String s) {
        return atual().tipo != TipoToken.LITERAL
                && atual().tipo != TipoToken.FIM_ARQUIVO
                && atual().valor.equals(s);
    }

    private boolean aceitar(String s) {
        if (!eh(s)) {
            return false;
        }
        pos++;
        return true;
    }

    private Token exigir(String s) {
        if (!eh(s)) {
            throw erroSintatico(atual(), "Erro sintatico: esperado '" + s + "'");
        }
        return tokens.get(pos++);
    }

    private Token exigirIdentificador() {
        if (atual().tipo != TipoToken.IDENTIFICADOR) {
            throw erroSintatico(atual(), "Erro sintatico: esperado identificador");
        }
        return tokens.get(pos++);
    }

    private ErroSintaticoLocal erroSintatico(Token t, String msg) {
        return new ErroSintaticoLocal(Diagnostico.deToken(Diagnostico.Categoria.SINTATICO, t, msg));
    }

    private Comando analisarComandoSeguro(boolean emBloco) {
        int inicio = pos;
        try {
            return comando();
        } catch (ErroSintaticoLocal e) {
            erros.add(e.diagnostico);
            sincronizar(inicio, emBloco);
            return null;
        }
    }

    private Comando comando() {
        if (eh("const") || (atual().tipo == TipoToken.PALAVRA_RESERVADA && Tipo.deLexema(atual().valor) != null)) {
            return declaracao();
        }
        if (eh("print")) {
            return comandoPrint();
        }
        if (eh("input")) {
            return comandoInput();
        }
        if (eh("if")) {
            return comandoIf();
        }
        if (eh("while")) {
            return comandoWhile();
        }
        if (eh("do")) {
            return comandoDoWhile();
        }
        if (eh("for")) {
            return comandoFor();
        }
        if (eh("{")) {
            return bloco();
        }
        if (atual().tipo == TipoToken.IDENTIFICADOR) {
            Comando atr = atribuicao();
            exigir(";");
            return atr;
        }
        throw erroSintatico(atual(), "Erro sintatico: instrucao invalida");
    }

    private Comando comandoPrint() {
        Token tok = tokens.get(pos++);
        exigir("(");
        List<Expressao> args = new ArrayList<>();
        if (!eh(")")) {
            do {
                args.add(expressao());
            } while (aceitar(","));
        }
        exigir(")");
        exigir(";");
        return new Comando.Print(tok, List.copyOf(args));
    }

    private Comando comandoInput() {
        Token tok = tokens.get(pos++);
        exigir("(");
        Token nome = exigirIdentificador();
        if (aceitar("[")) {
            Expressao idx1 = expressao();
            exigir("]");
            if (aceitar("[")) {
                Expressao idx2 = expressao();
                exigir("]");
                if (eh("[")) {
                    throw erroSintatico(atual(), "Erro semantico: matriz bidimensional nao suporta mais de dois indices");
                }
                exigir(")");
                exigir(";");
                return new Comando.InputMatriz(tok, nome, idx1, idx2);
            }
            exigir(")");
            exigir(";");
            return new Comando.InputVetor(tok, nome, idx1);
        }
        exigir(")");
        exigir(";");
        return new Comando.InputEscalar(tok, nome);
    }

    private Comando comandoIf() {
        Token tok = tokens.get(pos++);
        exigir("(");
        Expressao cond = expressao();
        exigir(")");
        Comando.Bloco entao = bloco();
        Comando.Bloco senao = aceitar("else") ? bloco() : null;
        return new Comando.If(tok, cond, entao, senao);
    }

    private Comando comandoWhile() {
        Token tok = tokens.get(pos++);
        exigir("(");
        Expressao cond = expressao();
        exigir(")");
        Comando.Bloco corpo = bloco();
        return new Comando.While(tok, cond, corpo);
    }

    private Comando comandoDoWhile() {
        Token tok = tokens.get(pos++);
        Comando.Bloco corpo = bloco();
        exigir("while");
        exigir("(");
        Expressao cond = expressao();
        exigir(")");
        exigir(";");
        return new Comando.DoWhile(tok, corpo, cond);
    }

    private Comando comandoFor() {
        Token tok = tokens.get(pos++);
        exigir("(");

        Comando init = null;
        if (!aceitar(";")) {
            if (eh("const") || (atual().tipo == TipoToken.PALAVRA_RESERVADA && Tipo.deLexema(atual().valor) != null)) {
                init = declaracao();
            } else {
                init = atribuicao();
                exigir(";");
            }
        }

        Expressao cond = eh(";") ? null : expressao();
        exigir(";");

        Comando passo = eh(")") ? null : atribuicao();
        exigir(")");

        Comando.Bloco corpo = bloco();
        return new Comando.For(tok, init, cond, passo, corpo);
    }

    private Comando.Bloco bloco() {
        Token abre = exigir("{");
        List<Comando> cmds = new ArrayList<>();
        while (!eh("}")) {
            if (atual().tipo == TipoToken.FIM_ARQUIVO) {
                throw erroSintatico(atual(), "Erro sintatico: bloco nao fechado");
            }
            Comando cmd = analisarComandoSeguro(true);
            if (cmd != null) {
                cmds.add(cmd);
            }
        }
        Token fecha = exigir("}");
        return new Comando.Bloco(abre, fecha, List.copyOf(cmds));
    }

    private Comando atribuicao() {
        Token nome = exigirIdentificador();
        if (aceitar("[")) {
            Expressao idx1 = expressao();
            exigir("]");
            if (aceitar("[")) {
                Expressao idx2 = expressao();
                exigir("]");
                if (eh("[")) {
                    throw erroSintatico(atual(), "Erro semantico: matriz bidimensional nao suporta mais de dois indices");
                }
                exigir("=");
                Expressao valor = expressao();
                return new Comando.AtribuicaoMatriz(nome, idx1, idx2, valor);
            }
            exigir("=");
            Expressao valor = expressao();
            return new Comando.AtribuicaoVetor(nome, idx1, valor);
        }
        exigir("=");
        Expressao valor = expressao();
        return new Comando.AtribuicaoEscalar(nome, valor);
    }

    private record DimensaoLida(int valor, Token token) {}

    private DimensaoLida lerDimensao(String estrutura) {
        if (eh("]")) {
            return new DimensaoLida(0, null);
        }
        Token tamTok = atual();
        if (tamTok.tipo != TipoToken.NUMERO_INTEIRO) {
            throw erroSintatico(tamTok, "Erro sintatico: esperado tamanho inteiro da " + estrutura);
        }
        int valor;
        try {
            valor = Integer.parseInt(tamTok.valor);
        } catch (NumberFormatException ex) {
            throw new ErroSintaticoLocal(Diagnostico.deToken(
                    Diagnostico.Categoria.SEMANTICO, tamTok, "Tamanho da " + estrutura + " fora de 32 bits"));
        }
        pos++;
        return new DimensaoLida(valor, tamTok);
    }

    private Comando declaracao() {
        Token inicioToken = atual();
        boolean constante = aceitar("const");
        Token tipoTok = atual();
        Tipo t = Tipo.deLexema(tipoTok.valor);
        if (t == null) {
            throw erroSintatico(tipoTok, "Erro sintatico: esperado tipo");
        }
        pos++;

        int dimensoes = 0;
        DimensaoLida d1 = null;
        DimensaoLida d2 = null;

        if (aceitar("[")) {
            dimensoes = 1;
            d1 = lerDimensao("vetor");
            exigir("]");
            if (aceitar("[")) {
                dimensoes = 2;
                d2 = lerDimensao("matriz");
                exigir("]");
                if (eh("[")) {
                    throw new ErroSintaticoLocal(Diagnostico.deToken(
                            Diagnostico.Categoria.SEMANTICO,
                            atual(),
                            "Erro semantico: matrizes com mais de duas dimensoes nao sao suportadas"
                    ));
                }
            }
        }

        Token nome = exigirIdentificador();

        if (dimensoes == 0) {
            Expressao init = aceitar("=") ? expressao() : null;
            exigir(";");
            return new Comando.DeclaracaoEscalar(inicioToken, constante, t, nome, init);
        }

        if (dimensoes == 1) {
            List<Expressao> inits = null;
            if (aceitar("=")) {
                inits = new ArrayList<>();
                exigir("[");
                if (!eh("]")) {
                    do {
                        inits.add(expressao());
                    } while (aceitar(","));
                }
                exigir("]");
                inits = List.copyOf(inits);
            }
            exigir(";");
            return new Comando.DeclaracaoVetor(inicioToken, constante, t, d1.valor(), d1.token(), nome, inits);
        }

        List<List<Expressao>> linhasInit = null;
        List<Token> tokensLinhas = new ArrayList<>();
        if (aceitar("=")) {
            linhasInit = new ArrayList<>();
            exigir("[");
            if (!eh("]")) {
                do {
                    tokensLinhas.add(atual());
                    exigir("[");
                    List<Expressao> linha = new ArrayList<>();
                    if (!eh("]")) {
                        do {
                            linha.add(expressao());
                        } while (aceitar(","));
                    }
                    exigir("]");
                    linhasInit.add(List.copyOf(linha));
                } while (aceitar(","));
            }
            exigir("]");
            linhasInit = List.copyOf(linhasInit);
        }
        exigir(";");
        return new Comando.DeclaracaoMatriz(
                inicioToken,
                constante,
                t,
                d1.valor(),
                d1.token(),
                d2.valor(),
                d2.token(),
                nome,
                linhasInit,
                List.copyOf(tokensLinhas)
        );
    }

    private Expressao expressao() {
        return logico(false);
    }

    private Expressao logico(boolean e) {
        Expressao esquerda = e ? relacao() : logico(true);
        String operador = e ? "&&" : "||";
        while (eh(operador)) {
            Token op = tokens.get(pos++);
            Expressao direita = e ? relacao() : logico(true);
            esquerda = new Expressao.Binaria(esquerda, op, direita);
        }
        return esquerda;
    }

    private Expressao relacao() {
        Expressao esquerda = soma();
        while (atual().tipo != TipoToken.LITERAL && OPS_RELACIONAIS.contains(atual().valor)) {
            Token op = tokens.get(pos++);
            Expressao direita = soma();
            esquerda = new Expressao.Binaria(esquerda, op, direita);
        }
        return esquerda;
    }

    private Expressao soma() {
        return aritmetica(false);
    }

    private Expressao aritmetica(boolean mult) {
        Expressao esquerda = mult ? fator() : aritmetica(true);
        while (mult ? (eh("*") || eh("/") || eh("%")) : (eh("+") || eh("-"))) {
            Token op = tokens.get(pos++);
            Expressao direita = mult ? fator() : aritmetica(true);
            esquerda = new Expressao.Binaria(esquerda, op, direita);
        }
        return esquerda;
    }

    private Expressao fator() {
        Token t = atual();
        if (aceitar("!") || aceitar("-")) {
            return new Expressao.Unaria(t, fator());
        }
        if (aceitar("(")) {
            Expressao e = expressao();
            exigir(")");
            return e;
        }
        if (eh("int") || eh("double")) {
            Tipo destino = Tipo.deLexema(t.valor);
            pos++;
            exigir("(");
            Expressao arg = expressao();
            exigir(")");
            return new Expressao.Conversao(t, destino, arg);
        }
        return switch (t.tipo) {
            case NUMERO_INTEIRO -> {
                pos++;
                yield new Expressao.LiteralInteiro(t);
            }
            case NUMERO_REAL -> {
                pos++;
                yield new Expressao.LiteralReal(t);
            }
            case LITERAL -> {
                pos++;
                yield new Expressao.LiteralString(t);
            }
            case BOOLEANO -> {
                pos++;
                yield new Expressao.LiteralBooleano(t, t.valor.equals("true"));
            }
            case IDENTIFICADOR -> {
                Token nome = exigirIdentificador();
                if (aceitar("[")) {
                    Expressao idx1 = expressao();
                    exigir("]");
                    if (aceitar("[")) {
                        Expressao idx2 = expressao();
                        exigir("]");
                        if (eh("[")) {
                            throw erroSintatico(atual(), "Erro semantico: matriz bidimensional nao suporta mais de dois indices");
                        }
                        yield new Expressao.AcessoMatriz(nome, idx1, idx2);
                    }
                    yield new Expressao.AcessoVetor(nome, idx1);
                }
                yield new Expressao.Variavel(nome);
            }
            default -> throw erroSintatico(t, "Erro sintatico: esperada expressao");
        };
    }

    private boolean inicioComando(int i) {
        Token t = tokens.get(i);
        return (t.tipo == TipoToken.PALAVRA_RESERVADA && INICIO_COMANDO.contains(t.valor))
                || (t.tipo == TipoToken.IDENTIFICADOR && i + 1 < tokens.size()
                        && (tokens.get(i + 1).valor.equals("=") || tokens.get(i + 1).valor.equals("[")));
    }

    private void sincronizar(int inicio, boolean emBloco) {
        boolean estrutura = Set.of("if", "while", "for", "do", "{").contains(tokens.get(inicio).valor);
        if (!estrutura && pos > inicio && atual().linha > tokens.get(inicio).linha && inicioComando(pos)) {
            return;
        }
        int chaves = 0;
        int parenteses = 0;
        for (int i = inicio; i < tokens.size(); i++) {
            Token t = tokens.get(i);
            if (t.tipo == TipoToken.FIM_ARQUIVO) {
                pos = i;
                return;
            }
            if (t.tipo != TipoToken.DELIMITADOR) {
                continue;
            }
            switch (t.valor) {
                case "(" -> parenteses++;
                case ")" -> parenteses--;
                case "{" -> chaves++;
                case "}" -> {
                    if (chaves == 0) {
                        pos = Math.max(pos, emBloco ? i : i + 1);
                        return;
                    }
                    chaves--;
                    if (chaves == 0 && !(i + 1 < tokens.size() && tokens.get(i + 1).valor.equals("else"))) {
                        pos = Math.max(pos, i + 1);
                        return;
                    }
                }
                case ";" -> {
                    if (chaves == 0 && (!estrutura || parenteses <= 0)) {
                        pos = Math.max(pos, i + 1);
                        return;
                    }
                }
            }
        }
        pos = tokens.size() - 1;
    }
}
