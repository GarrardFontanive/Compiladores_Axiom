package src.ast;

import java.util.List;
import src.Tipo;
import src.Token;

public sealed interface Comando permits
        Comando.DeclaracaoEscalar,
        Comando.DeclaracaoVetor,
        Comando.DeclaracaoMatriz,
        Comando.AtribuicaoEscalar,
        Comando.AtribuicaoVetor,
        Comando.AtribuicaoMatriz,
        Comando.Print,
        Comando.InputEscalar,
        Comando.InputVetor,
        Comando.InputMatriz,
        Comando.If,
        Comando.While,
        Comando.DoWhile,
        Comando.For,
        Comando.Bloco {

    record DeclaracaoEscalar(
            Token inicioToken,
            boolean constante,
            Tipo tipo,
            Token nome,
            Expressao inicializador
    ) implements Comando {}

    record DeclaracaoVetor(
            Token inicioToken,
            boolean constante,
            Tipo tipo,
            int tamanhoDeclarado,
            Token tamanhoToken,
            Token nome,
            List<Expressao> inicializadores
    ) implements Comando {}

    record DeclaracaoMatriz(
            Token inicioToken,
            boolean constante,
            Tipo tipo,
            int linhasDeclaradas,
            Token linhasToken,
            int colunasDeclaradas,
            Token colunasToken,
            Token nome,
            List<List<Expressao>> inicializadores,
            List<Token> tokensLinhas
    ) implements Comando {}

    record AtribuicaoEscalar(Token nome, Expressao valor) implements Comando {}

    record AtribuicaoVetor(Token nome, Expressao indice, Expressao valor) implements Comando {}

    record AtribuicaoMatriz(Token nome, Expressao linha, Expressao coluna, Expressao valor) implements Comando {}

    record Print(Token token, List<Expressao> argumentos) implements Comando {}

    record InputEscalar(Token token, Token nome) implements Comando {}

    record InputVetor(Token token, Token nome, Expressao indice) implements Comando {}

    record InputMatriz(Token token, Token nome, Expressao linha, Expressao coluna) implements Comando {}

    record If(Token token, Expressao condicao, Bloco entao, Bloco senao) implements Comando {}

    record While(Token token, Expressao condicao, Bloco corpo) implements Comando {}

    record DoWhile(Token token, Bloco corpo, Expressao condicao) implements Comando {}

    record For(Token token, Comando inicializacao, Expressao condicao, Comando passo, Bloco corpo) implements Comando {}

    record Bloco(Token abreChave, Token fechaChave, List<Comando> comandos) implements Comando {}
}
