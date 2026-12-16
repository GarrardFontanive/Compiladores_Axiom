package testes;

import java.util.List;
import src.AutomatoReconhecedor;
import src.GeradorAssembly;
import src.TipoToken;
import src.Token;

public class TesteCompilador {

    private static String compilarCodigo(String codigo) {
        AutomatoReconhecedor automato = new AutomatoReconhecedor();
        List<Token> tokens = automato.analisar(codigo);
        if (automato.getTransicoes().isEmpty()) {
            throw new AssertionError("Rastreamento de transicoes vazio.");
        }
        return new GeradorAssembly().gerar(tokens);
    }

    private static void exigirErro(String codigo, String trechoEsperado) {
        try {
            compilarCodigo(codigo);
            throw new AssertionError("Era esperado erro contendo: " + trechoEsperado);
        } catch (IllegalArgumentException e) {
            if (!e.getMessage().contains(trechoEsperado)) {
                throw new AssertionError("Mensagem inesperada: " + e.getMessage());
            }
        }
    }

    public static void main(String[] args) {
        AutomatoReconhecedor lex = new AutomatoReconhecedor();
        List<Token> tokensOp = lex.analisar("int a = 10 % 3; boolean d = a <> 0 && a != 5;");
        boolean temModulo = tokensOp.stream().anyMatch(t -> t.tipo == TipoToken.OPERADOR_MATEMATICO && t.valor.equals("%"));
        boolean temDiferente = tokensOp.stream().filter(t -> t.tipo == TipoToken.OPERADOR_DIFERENTE).count() == 2;
        if (!temModulo || !temDiferente) {
            throw new AssertionError("Falha no reconhecimento de '%' ou '<>'.");
        }

        String asmLacos = compilarCodigo("""
                int soma = 0;
                for (int i = 1; i <= 5; i = i + 1)
                {
                    if (i % 2 <> 0)
                    {
                        soma = soma + i;
                    }
                }
                int k = 0;
                do
                {
                    k = k + 1;
                }
                while (k < 3);
                print(soma, k);
                """);
        if (!asmLacos.contains(".Lfor_cond_") || !asmLacos.contains(".Ldo_") || !asmLacos.contains("idiv ecx")) {
            throw new AssertionError("Assembly gerado nao contem estruturas de for, do-while ou modulo.");
        }

        String asmVetores = compilarCodigo("""
                double[] valores = [1.5, 2.5, 4.0];
                int[3] indices;
                indices[0] = 0;
                indices[1] = 1;
                indices[2] = 2;
                double total = valores[indices[0]] + valores[1] + valores[2];
                print(total);
                """);
        if (!asmVetores.contains(".zero 24") || !asmVetores.contains(".zero 12") || !asmVetores.contains(".Lfalha_execucao")) {
            throw new AssertionError("Assembly gerado nao alocou vetores ou verificacao de limites corretamente.");
        }

        exigirErro("int x = 10; x = \"texto\";", "esperado int, recebido String");
        exigirErro("const int MAX = 10; MAX = 20;", "alteracao de constante");
        exigirErro("int[2] v = [1, 2, 3];", "esperado 2 elementos, recebido 3");
        exigirErro("double[] v = [1.0, 2.0]; print(v[1.5]);", "indice do vetor deve ser int");
        exigirErro("int x = naoDeclarada + 1;", "variavel nao declarada");

        String asmMatriz = compilarCodigo("""
                int[2][3] m = [[10, 20, 30], [40, 50, 60]];
                m[0][1] = 100;
                print(m[1][2]);
                """);
        if (!asmMatriz.contains(".zero 24") || !asmMatriz.contains("imul rcx, rcx, 3")) {
            throw new AssertionError("Assembly gerado nao alocou ou indexou matriz 2x3 em row-major.");
        }

        exigirErro("int[2][2] m = [[1, 2], [3]];", "mesma quantidade de colunas");
        exigirErro("int[2][2] m = [[1, 2]];", "esperado 2 linhas, recebido 1");
        exigirErro("int[2][2] m; print(m[0]);", "exige dois indices");
        exigirErro("int[2][2] m; print(m[0][1.5]);", "indice da matriz deve ser int");
        exigirErro("const int[2][2] m = [[1, 2], [3, 4]]; m[0][0] = 9;", "alteracao de constante");
        exigirErro("int[2][2][2] m;", "mais de duas dimensoes nao sao suportadas");

        System.out.println("Todos os testes automatizados do compilador Axiom passaram.");
    }
}