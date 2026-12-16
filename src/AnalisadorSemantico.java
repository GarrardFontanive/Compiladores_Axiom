package src;

import java.util.*;
import src.TabelaSimbolos.Simbolo;
import src.ast.Comando;
import src.ast.Expressao;
import src.ast.Programa;

public class AnalisadorSemantico {

    public record ProgramaValidado(
            Programa programa,
            TabelaSimbolos tabela,
            Map<Expressao, Tipo> tiposExpressoes,
            Map<Token, Simbolo> simbolosComandos
    ) {}

    public record ResultadoSemantico(ProgramaValidado validado, List<Diagnostico> erros) {}

    private TabelaSimbolos tabela;
    private Map<Expressao, Tipo> tiposExpressoes;
    private Map<Token, Simbolo> simbolosComandos;
    private List<Diagnostico> erros;

    public ResultadoSemantico analisar(Programa programa) {
        this.tabela = new TabelaSimbolos();
        this.tiposExpressoes = new IdentityHashMap<>();
        this.simbolosComandos = new IdentityHashMap<>();
        this.erros = new ArrayList<>();

        for (Comando cmd : programa.comandos()) {
            validarComando(cmd);
        }

        ProgramaValidado validado = new ProgramaValidado(
                programa,
                tabela,
                Collections.unmodifiableMap(tiposExpressoes),
                Collections.unmodifiableMap(simbolosComandos)
        );
        return new ResultadoSemantico(validado, List.copyOf(erros));
    }

    private void registrarErro(Token t, String mensagem) {
        erros.add(Diagnostico.deToken(Diagnostico.Categoria.SEMANTICO, t, mensagem));
    }

    private void registrarErro(Token t, String mensagem, String sugestao) {
        erros.add(Diagnostico.deToken(Diagnostico.Categoria.SEMANTICO, t, mensagem, sugestao));
    }

    private boolean compativelAtribuicao(Tipo destino, Tipo origem, Token tok) {
        if (origem == null || destino == origem) {
            return true;
        }
        if (destino == Tipo.DOUBLE && origem == Tipo.INT) {
            return true;
        }
        registrarErro(tok, "Erro semantico: esperado " + destino.nomeAxiom()
                + ", recebido " + origem.nomeAxiom());
        return false;
    }

    private Simbolo buscarObrigatorio(Token nome) {
        Simbolo s = tabela.buscar(nome);
        if (s == null) {
            registrarErro(nome, "Erro semantico: variavel nao declarada: " + nome.valor,
                    "Declare '" + nome.valor + "' antes de utiliza-la.");
            return null;
        }
        simbolosComandos.put(nome, s);
        return s;
    }

    private Simbolo declararNaTabela(Token nome, Tipo tipo, boolean constante, int dimensoes, int lin, int col) {
        if (tabela.existeNoEscopoAtual(nome.valor)) {
            registrarErro(nome, "Erro semantico: declaracao duplicada");
            return null;
        }
        Simbolo s = tabela.declarar(nome, tipo, constante, dimensoes, lin, col);
        simbolosComandos.put(nome, s);
        return s;
    }

    private void validarComando(Comando cmd) {
        switch (cmd) {
            case Comando.DeclaracaoEscalar d -> validarDeclaracaoEscalar(d);
            case Comando.DeclaracaoVetor d -> validarDeclaracaoVetor(d);
            case Comando.DeclaracaoMatriz d -> validarDeclaracaoMatriz(d);
            case Comando.AtribuicaoEscalar a -> validarAtribuicaoEscalar(a);
            case Comando.AtribuicaoVetor a -> validarAtribuicaoVetor(a);
            case Comando.AtribuicaoMatriz a -> validarAtribuicaoMatriz(a);
            case Comando.Print p -> {
                for (Expressao arg : p.argumentos()) {
                    validarExpressao(arg);
                }
            }
            case Comando.InputEscalar inp -> {
                Simbolo s = buscarObrigatorio(inp.nome());
                if (s != null) {
                    if (s.constante) {
                        registrarErro(inp.nome(), "Erro semantico: input em constante");
                    } else if (s.dimensoes == 1) {
                        registrarErro(inp.nome(), "Erro semantico: vetor '" + inp.nome().valor + "' exige indice");
                    } else if (s.dimensoes == 2) {
                        registrarErro(inp.nome(), "Erro semantico: matriz '" + inp.nome().valor + "' exige dois indices");
                    }
                }
            }
            case Comando.InputVetor inp -> {
                Simbolo s = buscarObrigatorio(inp.nome());
                Tipo idxTipo = validarExpressao(inp.indice());
                if (s != null) {
                    if (s.constante) {
                        registrarErro(inp.nome(), "Erro semantico: input em constante");
                    } else if (s.dimensoes == 0) {
                        registrarErro(inp.nome(), "Erro semantico: variavel escalar nao pode ser indexada");
                    } else if (s.dimensoes == 2) {
                        registrarErro(inp.nome(), "Erro semantico: matriz '" + inp.nome().valor + "' exige dois indices");
                    }
                }
                if (idxTipo != null && idxTipo != Tipo.INT) {
                    registrarErro(inp.indice().token(), "Erro semantico: indice do vetor deve ser int");
                }
            }
            case Comando.InputMatriz inp -> {
                Simbolo s = buscarObrigatorio(inp.nome());
                Tipo tLin = validarExpressao(inp.linha());
                Tipo tCol = validarExpressao(inp.coluna());
                if (s != null) {
                    if (s.constante) {
                        registrarErro(inp.nome(), "Erro semantico: input em constante");
                    } else if (s.dimensoes == 0) {
                        registrarErro(inp.nome(), "Erro semantico: variavel escalar nao pode ser indexada");
                    } else if (s.dimensoes == 1) {
                        registrarErro(inp.nome(), "Erro semantico: vetor unidimensional nao suporta multiplos indices");
                    }
                }
                if (tLin != null && tLin != Tipo.INT) {
                    registrarErro(inp.linha().token(), "Erro semantico: indice da matriz deve ser int");
                }
                if (tCol != null && tCol != Tipo.INT) {
                    registrarErro(inp.coluna().token(), "Erro semantico: indice da matriz deve ser int");
                }
            }
            case Comando.If i -> {
                validarCondicao(i.condicao());
                validarBloco(i.entao());
                if (i.senao() != null) {
                    validarBloco(i.senao());
                }
            }
            case Comando.While w -> {
                validarCondicao(w.condicao());
                validarBloco(w.corpo());
            }
            case Comando.DoWhile d -> {
                validarBloco(d.corpo());
                validarCondicao(d.condicao());
            }
            case Comando.For f -> {
                tabela.entrarEscopo();
                try {
                    if (f.inicializacao() != null) {
                        validarComando(f.inicializacao());
                    }
                    if (f.condicao() != null) {
                        validarCondicao(f.condicao());
                    }
                    if (f.passo() != null) {
                        validarComando(f.passo());
                    }
                    validarBloco(f.corpo());
                } finally {
                    tabela.sairEscopo();
                }
            }
            case Comando.Bloco b -> validarBloco(b);
        }
    }

    private void validarBloco(Comando.Bloco b) {
        tabela.entrarEscopo();
        try {
            for (Comando c : b.comandos()) {
                validarComando(c);
            }
        } finally {
            tabela.sairEscopo();
        }
    }

    private void validarCondicao(Expressao cond) {
        Tipo t = validarExpressao(cond);
        if (t != null && t != Tipo.BOOLEAN && t != Tipo.INT) {
            registrarErro(cond.token(), "Erro semantico: condicao deve ser boolean ou int");
        }
    }

    private void validarDeclaracaoEscalar(Comando.DeclaracaoEscalar d) {
        if (d.inicializador() != null) {
            Tipo tInit = validarExpressao(d.inicializador());
            compativelAtribuicao(d.tipo(), tInit, d.inicializador().token());
        } else if (d.constante()) {
            registrarErro(d.nome(), "Erro semantico: constante precisa de valor inicial");
        }
        declararNaTabela(d.nome(), d.tipo(), d.constante(), 0, 0, 0);
    }

    private void validarDeclaracaoVetor(Comando.DeclaracaoVetor d) {
        int tamanho = d.tamanhoDeclarado();
        if (d.tamanhoToken() != null) {
            if (tamanho <= 0) {
                registrarErro(d.tamanhoToken(), "Erro semantico: tamanho do vetor deve ser positivo");
            } else if ((long) tamanho * d.tipo().tamanhoBytes() > Integer.MAX_VALUE) {
                registrarErro(d.tamanhoToken(), "Erro semantico: tamanho do vetor excede o limite de memoria");
            }
        }

        if (d.inicializadores() != null) {
            for (Expressao elem : d.inicializadores()) {
                Tipo te = validarExpressao(elem);
                compativelAtribuicao(d.tipo(), te, elem.token());
            }
            int cont = d.inicializadores().size();
            if (cont == 0) {
                registrarErro(d.nome(), "Erro semantico: vetor nao pode ser vazio");
            } else if (tamanho > 0 && cont != tamanho) {
                registrarErro(d.nome(), "Erro semantico: esperado " + tamanho + " elementos, recebido " + cont);
            } else if (tamanho == 0) {
                tamanho = cont;
            }
        } else {
            if (d.constante()) {
                registrarErro(d.nome(), "Erro semantico: constante precisa de valor inicial");
            }
            if (tamanho == 0) {
                registrarErro(d.nome(), "Erro semantico: vetor sem inicializacao exige tamanho");
            }
        }

        declararNaTabela(d.nome(), d.tipo(), d.constante(), 1, Math.max(1, tamanho), 1);
    }

    private void validarDeclaracaoMatriz(Comando.DeclaracaoMatriz d) {
        int linhas = d.linhasDeclaradas();
        int colunas = d.colunasDeclaradas();

        if (d.linhasToken() != null && linhas <= 0) {
            registrarErro(d.linhasToken(), "Erro semantico: tamanho da matriz deve ser positivo");
        }
        if (d.colunasToken() != null && colunas <= 0) {
            registrarErro(d.colunasToken(), "Erro semantico: tamanho da matriz deve ser positivo");
        }

        if (d.inicializadores() != null) {
            int contLinhas = d.inicializadores().size();
            int colunasEsperadas = colunas;

            for (int r = 0; r < contLinhas; r++) {
                List<Expressao> linha = d.inicializadores().get(r);
                Token linhaTok = d.tokensLinhas().get(r);
                for (Expressao elem : linha) {
                    Tipo te = validarExpressao(elem);
                    compativelAtribuicao(d.tipo(), te, elem.token());
                }
                int contCols = linha.size();
                if (contCols == 0) {
                    registrarErro(linhaTok, "Erro semantico: linha da matriz nao pode ser vazia");
                } else if (colunasEsperadas == 0) {
                    colunasEsperadas = contCols;
                } else if (contCols != colunasEsperadas) {
                    if (colunas > 0 && r == 0) {
                        registrarErro(linhaTok, "Erro semantico: esperado " + colunas + " colunas na linha, recebido " + contCols);
                    } else {
                        registrarErro(linhaTok, "Erro semantico: linhas da matriz devem possuir a mesma quantidade de colunas");
                    }
                }
            }

            if (contLinhas == 0) {
                registrarErro(d.nome(), "Erro semantico: matriz nao pode ser vazia");
            } else if (linhas > 0 && contLinhas != linhas) {
                registrarErro(d.nome(), "Erro semantico: esperado " + linhas + " linhas, recebido " + contLinhas);
            } else if (linhas == 0) {
                linhas = contLinhas;
            }
            if (colunas == 0) {
                colunas = colunasEsperadas;
            }
        } else {
            if (d.constante()) {
                registrarErro(d.nome(), "Erro semantico: constante precisa de valor inicial");
            }
            if (linhas == 0 || colunas == 0) {
                registrarErro(d.nome(), "Erro semantico: matriz sem inicializacao exige ambas as dimensoes");
            }
        }

        if (linhas > 0 && colunas > 0
                && ((long) linhas * colunas > Integer.MAX_VALUE
                        || (long) linhas * colunas * d.tipo().tamanhoBytes() > Integer.MAX_VALUE)) {
            registrarErro(d.nome(), "Erro semantico: tamanho da matriz excede o limite de memoria");
        }

        declararNaTabela(d.nome(), d.tipo(), d.constante(), 2, Math.max(1, linhas), Math.max(1, colunas));
    }

    private void validarAtribuicaoEscalar(Comando.AtribuicaoEscalar a) {
        Simbolo s = buscarObrigatorio(a.nome());
        Tipo tVal = validarExpressao(a.valor());
        if (s != null) {
            if (s.constante) {
                registrarErro(a.nome(), "Erro semantico: alteracao de constante");
            } else if (s.dimensoes == 1) {
                registrarErro(a.nome(), "Erro semantico: vetor '" + a.nome().valor + "' exige indice");
            } else if (s.dimensoes == 2) {
                registrarErro(a.nome(), "Erro semantico: matriz '" + a.nome().valor + "' exige dois indices");
            } else {
                compativelAtribuicao(s.tipo, tVal, a.valor().token());
            }
        }
    }

    private void validarAtribuicaoVetor(Comando.AtribuicaoVetor a) {
        Simbolo s = buscarObrigatorio(a.nome());
        Tipo tIdx = validarExpressao(a.indice());
        Tipo tVal = validarExpressao(a.valor());
        if (tIdx != null && tIdx != Tipo.INT) {
            registrarErro(a.indice().token(), "Erro semantico: indice do vetor deve ser int");
        }
        if (s != null) {
            if (s.constante) {
                registrarErro(a.nome(), "Erro semantico: alteracao de constante");
            } else if (s.dimensoes == 0) {
                registrarErro(a.nome(), "Erro semantico: variavel escalar nao pode ser indexada");
            } else if (s.dimensoes == 2) {
                registrarErro(a.nome(), "Erro semantico: matriz '" + a.nome().valor + "' exige dois indices");
            } else {
                compativelAtribuicao(s.tipo, tVal, a.valor().token());
            }
        }
    }

    private void validarAtribuicaoMatriz(Comando.AtribuicaoMatriz a) {
        Simbolo s = buscarObrigatorio(a.nome());
        Tipo tLin = validarExpressao(a.linha());
        Tipo tCol = validarExpressao(a.coluna());
        Tipo tVal = validarExpressao(a.valor());
        if (tLin != null && tLin != Tipo.INT) {
            registrarErro(a.linha().token(), "Erro semantico: indice da matriz deve ser int");
        }
        if (tCol != null && tCol != Tipo.INT) {
            registrarErro(a.coluna().token(), "Erro semantico: indice da matriz deve ser int");
        }
        if (s != null) {
            if (s.constante) {
                registrarErro(a.nome(), "Erro semantico: alteracao de constante");
            } else if (s.dimensoes == 0) {
                registrarErro(a.nome(), "Erro semantico: variavel escalar nao pode ser indexada");
            } else if (s.dimensoes == 1) {
                registrarErro(a.nome(), "Erro semantico: vetor unidimensional nao suporta multiplos indices");
            } else {
                compativelAtribuicao(s.tipo, tVal, a.valor().token());
            }
        }
    }

    private Tipo validarExpressao(Expressao expr) {
        Tipo resultado = switch (expr) {
            case Expressao.LiteralInteiro lit -> {
                try {
                    Integer.parseInt(lit.token().valor);
                    yield Tipo.INT;
                } catch (NumberFormatException ex) {
                    registrarErro(lit.token(), "Inteiro fora de 32 bits");
                    yield null;
                }
            }
            case Expressao.LiteralReal lit -> {
                try {
                    double d = Double.parseDouble(lit.token().valor);
                    if (!Double.isFinite(d)) {
                        registrarErro(lit.token(), "Numero real fora do intervalo");
                        yield null;
                    }
                    yield Tipo.DOUBLE;
                } catch (NumberFormatException ex) {
                    registrarErro(lit.token(), "Numero real invalido");
                    yield null;
                }
            }
            case Expressao.LiteralString lit -> validarStringLiteral(lit.token()) ? Tipo.STRING : null;
            case Expressao.LiteralBooleano _ -> Tipo.BOOLEAN;
            case Expressao.Variavel v -> {
                Simbolo s = buscarObrigatorio(v.token());
                if (s == null) yield null;
                if (s.dimensoes == 1) {
                    registrarErro(v.token(), "Erro semantico: vetor '" + v.token().valor + "' exige indice");
                    yield null;
                }
                if (s.dimensoes == 2) {
                    registrarErro(v.token(), "Erro semantico: matriz '" + v.token().valor + "' exige dois indices");
                    yield null;
                }
                yield s.tipo;
            }
            case Expressao.AcessoVetor av -> {
                Simbolo s = buscarObrigatorio(av.token());
                Tipo tIdx = validarExpressao(av.indice());
                if (tIdx != null && tIdx != Tipo.INT) {
                    registrarErro(av.indice().token(), "Erro semantico: indice do vetor deve ser int");
                }
                if (s == null) yield null;
                if (s.dimensoes == 0) {
                    registrarErro(av.token(), "Erro semantico: variavel escalar nao pode ser indexada");
                    yield null;
                }
                if (s.dimensoes == 2) {
                    registrarErro(av.token(), "Erro semantico: matriz '" + av.token().valor + "' exige dois indices");
                    yield null;
                }
                yield s.tipo;
            }
            case Expressao.AcessoMatriz am -> {
                Simbolo s = buscarObrigatorio(am.token());
                Tipo tLin = validarExpressao(am.linha());
                Tipo tCol = validarExpressao(am.coluna());
                if (tLin != null && tLin != Tipo.INT) {
                    registrarErro(am.linha().token(), "Erro semantico: indice da matriz deve ser int");
                }
                if (tCol != null && tCol != Tipo.INT) {
                    registrarErro(am.coluna().token(), "Erro semantico: indice da matriz deve ser int");
                }
                if (s == null) yield null;
                if (s.dimensoes == 0) {
                    registrarErro(am.token(), "Erro semantico: variavel escalar nao pode ser indexada");
                    yield null;
                }
                if (s.dimensoes == 1) {
                    registrarErro(am.token(), "Erro semantico: vetor unidimensional nao suporta multiplos indices");
                    yield null;
                }
                yield s.tipo;
            }
            case Expressao.Unaria u -> {
                Tipo opTipo = validarExpressao(u.operando());
                if (opTipo == null) yield null;
                if (u.token().valor.equals("!")) {
                    if (opTipo != Tipo.BOOLEAN) {
                        registrarErro(u.token(), "Erro semantico: operador logico exige boolean");
                        yield null;
                    }
                    yield Tipo.BOOLEAN;
                }
                if (!opTipo.ehNumerico()) {
                    registrarErro(u.token(), "Erro semantico: sinal exige numero");
                    yield null;
                }
                yield opTipo;
            }
            case Expressao.Conversao c -> {
                Tipo argTipo = validarExpressao(c.argumento());
                if (argTipo == null) yield null;
                if (c.destino() == Tipo.INT && argTipo == Tipo.DOUBLE) {
                    yield Tipo.INT;
                }
                if (!compativelAtribuicao(c.destino(), argTipo, c.token())) {
                    yield null;
                }
                yield c.destino();
            }
            case Expressao.Binaria b -> validarBinaria(b);
        };

        if (resultado != null) {
            tiposExpressoes.put(expr, resultado);
        }
        return resultado;
    }

    private Tipo validarBinaria(Expressao.Binaria b) {
        Tipo a = validarExpressao(b.esquerda());
        Tipo c = validarExpressao(b.direita());
        if (a == null || c == null) {
            return null;
        }
        String op = b.token().valor;

        if (op.equals("&&") || op.equals("||")) {
            if (a != Tipo.BOOLEAN || c != Tipo.BOOLEAN) {
                registrarErro(b.token(), "Erro semantico: operador logico exige boolean");
                return null;
            }
            return Tipo.BOOLEAN;
        }

        if (Set.of("==", "!=", "<>", "<", "<=", ">", ">=").contains(op)) {
            boolean igualdade = op.equals("==") || op.equals("!=") || op.equals("<>");
            boolean valido = (a.ehNumerico() && c.ehNumerico())
                    || (a == Tipo.STRING && c == Tipo.STRING && igualdade)
                    || (a == Tipo.BOOLEAN && c == Tipo.BOOLEAN && igualdade);
            if (!valido) {
                registrarErro(b.token(), "Erro semantico: comparacao incompativel entre "
                        + a.nomeAxiom() + " e " + c.nomeAxiom());
                return null;
            }
            return Tipo.BOOLEAN;
        }

        if (!a.ehNumerico() || !c.ehNumerico()) {
            registrarErro(b.token(), "Erro semantico: operador aritmetico exige numeros, recebeu "
                    + a.nomeAxiom() + " e " + c.nomeAxiom());
            return null;
        }

        if (op.equals("%")) {
            if (a != Tipo.INT || c != Tipo.INT) {
                registrarErro(b.token(), "Erro semantico: operador '%' exige inteiros");
                return null;
            }
            return Tipo.INT;
        }

        return (a == Tipo.DOUBLE || c == Tipo.DOUBLE) ? Tipo.DOUBLE : Tipo.INT;
    }

    private boolean validarStringLiteral(Token t) {
        for (int i = 1; i < t.valor.length() - 1; i++) {
            if (t.valor.charAt(i) == '\\') {
                if (++i >= t.valor.length() - 1) {
                    registrarErro(t, "Escape incompleto");
                    return false;
                }
                char esc = t.valor.charAt(i);
                if (esc != 'n' && esc != 't' && esc != 'r' && esc != '"' && esc != '\\') {
                    registrarErro(t, "Escape nao suportado");
                    return false;
                }
            }
        }
        return true;
    }
}
