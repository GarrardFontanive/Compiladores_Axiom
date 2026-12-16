package src.ast;

import src.Tipo;
import src.Token;

public sealed interface Expressao permits
        Expressao.LiteralInteiro,
        Expressao.LiteralReal,
        Expressao.LiteralString,
        Expressao.LiteralBooleano,
        Expressao.Variavel,
        Expressao.AcessoVetor,
        Expressao.AcessoMatriz,
        Expressao.Unaria,
        Expressao.Binaria,
        Expressao.Conversao {

    Token token();

    record LiteralInteiro(Token token) implements Expressao {}

    record LiteralReal(Token token) implements Expressao {}

    record LiteralString(Token token) implements Expressao {}

    record LiteralBooleano(Token token, boolean valor) implements Expressao {}

    record Variavel(Token token) implements Expressao {}

    record AcessoVetor(Token token, Expressao indice) implements Expressao {}

    record AcessoMatriz(Token token, Expressao linha, Expressao coluna) implements Expressao {}

    record Unaria(Token token, Expressao operando) implements Expressao {}

    record Binaria(Expressao esquerda, Token token, Expressao direita) implements Expressao {}

    record Conversao(Token token, Tipo destino, Expressao argumento) implements Expressao {}
}
