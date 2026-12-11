package testes;

import java.util.List;
import src.AutomatoReconhecedor;
import src.TipoToken;
import src.Token;

public class TesteLexico {
    private static void verificar(String entrada, TipoToken tipo, String mensagem) {
        List<Token> tokens = new AutomatoReconhecedor().analisar(entrada);

        if (tokens.size() == 2) {
            Token token = tokens.get(0);
            boolean correto = token.tipo == tipo
                    && entrada.equals(token.valor)
                    && mensagem.equals(token.mensagem)
                    && tokens.get(1).tipo == TipoToken.FIM_ARQUIVO;

            if (correto) {
                return;
            }
        }

        throw new AssertionError("Falha para '" + entrada + "'. Obtido: " + tokens);
    }

    public static void main(String[] args) {
        verificar("inteiro", TipoToken.IDENTIFICADOR, "");
        verificar("inteiro1", TipoToken.IDENTIFICADOR, "");
        verificar("_contador", TipoToken.IDENTIFICADOR, "");
        verificar("1nteiro", TipoToken.ERRO, "Identificador malformado");
        verificar("12sobre10", TipoToken.ERRO, "Identificador malformado");
        verificar("1_inteiro", TipoToken.ERRO, "Identificador malformado");
        verificar("123", TipoToken.NUMERO_INTEIRO, "");
        verificar("3.14", TipoToken.NUMERO_REAL, "");
        verificar("1.2abc", TipoToken.ERRO, "Numero malformado");
        verificar("@", TipoToken.ERRO, "Caractere invalido");

        System.out.println("Os 10 casos de teste do README passaram.");
    }
}
