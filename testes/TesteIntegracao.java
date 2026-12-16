package testes;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import src.AutomatoReconhecedor;
import src.GeradorAssembly;
import src.Token;

public class TesteIntegracao {

    private record ResultadoExecucao(int codigoSaida, String stdout, String stderr) {}

    private static ResultadoExecucao executarAxiom(String codigoFonte, String stdin)
            throws IOException, InterruptedException {
        AutomatoReconhecedor automato = new AutomatoReconhecedor();
        List<Token> tokens = automato.analisar(codigoFonte);
        String assembly = new GeradorAssembly().gerar(tokens);

        Path tempDir = Files.createTempDirectory("axiom_int_");
        try {
            Path asm = tempDir.resolve("teste.s");
            Path bin = tempDir.resolve("teste_bin");
            Files.writeString(asm, assembly, StandardCharsets.UTF_8);

            ResultadoExecucao gcc = rodarProcesso(
                    List.of("gcc", asm.toString(), "-o", bin.toString()),
                    tempDir,
                    null,
                    10
            );
            if (gcc.codigoSaida() != 0) {
                throw new AssertionError("GCC falhou: " + gcc.stderr());
            }

            return rodarProcesso(List.of(bin.toString()), tempDir, stdin, 5);
        } finally {
            apagarDiretorio(tempDir);
        }
    }

    private static ResultadoExecucao rodarProcesso(
            List<String> comando,
            Path diretorio,
            String stdin,
            int timeoutSegundos
    ) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(comando);
        pb.directory(diretorio.toFile());
        Process proc = pb.start();

        if (stdin != null) {
            try (var out = proc.getOutputStream()) {
                out.write(stdin.getBytes(StandardCharsets.UTF_8));
                out.flush();
            }
        } else {
            proc.getOutputStream().close();
        }

        boolean terminou = proc.waitFor(timeoutSegundos, TimeUnit.SECONDS);
        if (!terminou) {
            proc.destroyForcibly();
            throw new AssertionError("Timeout ao executar: " + String.join(" ", comando));
        }

        String stdout = new String(proc.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        String stderr = new String(proc.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
        return new ResultadoExecucao(proc.exitValue(), stdout, stderr);
    }

    private static void apagarDiretorio(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (var stream = Files.walk(dir)) {
            stream.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                }
            });
        }
    }

    private static void exigirSaida(String nomeTeste, String codigo, String stdin, String esperado)
            throws IOException, InterruptedException {
        ResultadoExecucao res = executarAxiom(codigo, stdin);
        if (res.codigoSaida() != 0) {
            throw new AssertionError("[" + nomeTeste + "] Codigo de saida inesperado: "
                    + res.codigoSaida() + " | stderr: " + res.stderr());
        }
        String obtido = res.stdout().replace("\r\n", "\n");
        if (!obtido.equals(esperado)) {
            throw new AssertionError("[" + nomeTeste + "] Saida incorreta.\nEsperado:\n"
                    + esperado + "\nObtido:\n" + obtido);
        }
    }

    private static void exigirFalhaExecucao(String nomeTeste, String codigo)
            throws IOException, InterruptedException {
        ResultadoExecucao res = executarAxiom(codigo, null);
        if (res.codigoSaida() == 0) {
            throw new AssertionError("[" + nomeTeste + "] Era esperada falha em tempo de execucao.");
        }
    }

    private static void exigirMultiplosErros(String nomeTeste, String codigo, List<String> trechosEsperados) {
        AutomatoReconhecedor lex = new AutomatoReconhecedor();
        List<Token> tokens = lex.analisar(codigo);
        try {
            new GeradorAssembly().gerar(tokens);
            throw new AssertionError("[" + nomeTeste + "] Era esperado erro de compilacao.");
        } catch (IllegalArgumentException e) {
            String msg = e.getMessage();
            for (String trecho : trechosEsperados) {
                if (!msg.contains(trecho)) {
                    throw new AssertionError("[" + nomeTeste + "] Erro nao contem '" + trecho + "'. Obtido:\n" + msg);
                }
            }
        }
    }

    private static void testarAritmeticaEConversoes() throws IOException, InterruptedException {
        exigirSaida("aritmetica_precedencia", """
                int a = 2 + 3 * 4;
                int b = (2 + 3) * 4;
                int c = 20 - 5 - 3;
                int d = 20 / 3 / 2;
                int e = - -5;
                int f = -(2 + 3) * 2;
                int g = 17 % 5;
                print(a, " ", b, " ", c, " ", d, " ", e, " ", f, " ", g);
                """, null, "14 20 12 3 5 -10 2\n");

        exigirSaida("divisao_e_conversoes", """
                int a = 5;
                int b = 2;
                double divInt = a / b;
                double divReal = double(a) / b;
                int truncado = int(3.9);
                double misto = 2 + 1.5;
                print(divInt, "|", divReal, "|", truncado, "|", misto);
                """, null, "2|2.5|3|3.5\n");
    }

    private static void testarComparacoesLogicaEStrings() throws IOException, InterruptedException {
        exigirSaida("comparacoes_e_strings", """
                String s1 = "Axiom";
                String s2 = "Axiom";
                String s3 = "Java";
                print(s1 == s2, "|", s1 != s3, "|", s1 <> s3);
                print(1.5 < 2, "|", 2.0 == 2, "|", 3 >= 3.0);
                print("linha1\\n\\t\\"ok\\"");
                """, null, """
                true|true|true
                true|true|true
                linha1
                \t"ok"
                """);

        exigirSaida("curto_circuito_logico", """
                boolean c1 = false && (10 / 0 == 1);
                boolean c2 = true || (10 / 0 == 1);
                boolean c3 = !(1 > 2) && (3 == 3 || false);
                print(c1, "|", c2, "|", c3);
                """, null, "false|true|true\n");
    }

    private static void testarLacosEscoposEVetores() throws IOException, InterruptedException {
        exigirSaida("lacos_aninhados_e_escopos", """
                int soma = 0;
                for (int i = 1; i <= 3; i = i + 1)
                {
                    int j = 1;
                    while (j <= 2)
                    {
                        int local;
                        local = local + i * j;
                        soma = soma + local;
                        j = j + 1;
                    }
                }
                int k = 10;
                do
                {
                    k = k + 1;
                }
                while (k < 5);
                {
                    int soma = 999;
                    print(soma);
                }
                print(soma, "|", k);
                """, null, "999\n18|11\n");

        exigirSaida("vetores_todos_os_tipos", """
                int[3] vi = [10, 20, 30];
                double[] vd = [1.5, 2.5];
                String[2] vs;
                boolean[] vb = [true, false];

                for (int i = 0; i < 2; i = i + 1)
                {
                    int[2] localVec;
                    localVec[0] = localVec[0] + 1;
                    print(localVec[0]);
                }

                vs[1] = "compilador";
                int idx = 1;
                print(vi[idx + 1], "|", vd[0] + vd[1], "|", vs[0], "|", vs[1], "|", vb[0] && !vb[1]);
                """, null, "1\n1\n30|4||compilador|true\n");

        exigirSaida("input_escalar_e_vetor", """
                int n;
                double d;
                String nome;
                boolean ok;
                int[2] v;
                String[2] sv;
                boolean[2] bv;

                input(n);
                input(d);
                input(nome);
                input(ok);
                input(v[1]);
                input(sv[0]);
                input(bv[1]);

                print(n, "|", d, "|", nome, "|", ok, "|", v[1], "|", sv[0], "|", bv[1]);
                """, "42\n3.5\nAxiom\n1\n99\nOla\n0\n", "42|3.5|Axiom|true|99|Ola|false\n");
    }

    private static void testarFalhasTempoExecucao() throws IOException, InterruptedException {
        exigirFalhaExecucao("indice_negativo", """
                int[3] v = [1, 2, 3];
                int i = -1;
                print(v[i]);
                """);

        exigirFalhaExecucao("indice_acima_limite", """
                int[3] v = [1, 2, 3];
                print(v[3]);
                """);

        exigirFalhaExecucao("divisao_zero_int", """
                int a = 10;
                int b = 0;
                print(a / b);
                """);

        exigirFalhaExecucao("modulo_zero", """
                int a = 10;
                int b = 0;
                print(a % b);
                """);

        exigirFalhaExecucao("divisao_zero_double", """
                double a = 10.0;
                double b = 0.0;
                print(a / b);
                """);
    }

    private static void testarRecuperacaoMultiplosErros() {
        exigirMultiplosErros("multiplos_erros", """
                int x = "texto";
                int y = ;
                print(naoDeclarada);
                const int MAX = 10;
                MAX = 20;
                """, List.of(
                "esperado int, recebido String",
                "esperada expressao",
                "variavel nao declarada: naoDeclarada",
                "alteracao de constante"
        ));
    }

    private static void testarMatrizes() throws IOException, InterruptedException {
        exigirSaida("matrizes_tipos_e_inferencia", """
                int[2][3] m = [
                    [10, 20, 30],
                    [40, 50, 60]
                ];
                double[][] md = [
                    [1.5, 2],
                    [3, 4.5]
                ];
                String[2][2] ms;
                boolean[2][2] mb = [
                    [true, false],
                    [false, true]
                ];

                m[0][1] = m[1][0] + m[0][2];
                ms[1][0] = "ok";

                int[] idx = [1, 2];
                print(m[0][1], "|", m[idx[0]][idx[1]], "|", md[0][1] + md[1][1], "|", ms[0][0], "|", ms[1][0], "|", mb[0][0] && !mb[0][1]);
                """, null, "70|60|6.5||ok|true\n");

        exigirSaida("matriz_input_e_laco", """
                int[2][2] a;
                double[2][2] d;
                String[2][2] s;
                boolean[2][2] b;

                input(a[1][0]);
                input(d[0][1]);
                input(s[1][1]);
                input(b[0][0]);

                for (int r = 0; r < 2; r = r + 1)
                {
                    int[2][2] localMat;
                    localMat[0][0] = localMat[0][0] + 1;
                    print(localMat[0][0]);
                }

                print(a[1][0], "|", d[0][1], "|", s[1][1], "|", b[0][0]);
                """, "77\n2.25\nAxiom2D\n1\n", "1\n1\n77|2.25|Axiom2D|true\n");

        exigirFalhaExecucao("matriz_linha_negativa", """
                int[2][3] m;
                int i = -1;
                print(m[i][0]);
                """);

        exigirFalhaExecucao("matriz_coluna_fora_limite_independente", """
                int[2][3] m;
                print(m[0][3]);
                """);

        exigirFalhaExecucao("matriz_linha_fora_limite", """
                int[2][3] m;
                print(m[2][0]);
                """);

        exigirFalhaExecucao("matriz_coluna_negativa", """
                int[2][3] m;
                int j = -1;
                print(m[1][j]);
                """);

        exigirMultiplosErros("matriz_erros_compilacao", """
                int[2][2] irreg = [[1, 2], [3]];
                const int[2][2] C = [[1, 2], [3, 4]];
                C[0][1] = 5;
                input(C[0][0]);
                int[2][2] falta;
                print(falta[0]);
                print(falta[0][1.5]);
                """, List.of(
                "mesma quantidade de colunas",
                "alteracao de constante",
                "input em constante",
                "exige dois indices",
                "indice da matriz deve ser int"
        ));
    }

    private static void testarExemplosReais() throws IOException, InterruptedException {
        String matematica = Files.readString(Path.of("exemplos/matematica.ax"));
        exigirSaida("exemplo_matematica", matematica, null, """
                x = 0 | f(x) = 1
                x = 0.5 | f(x) = 2.25
                x = 1 | f(x) = 4
                x = 1.5 | f(x) = 6.25
                x = 2 | f(x) = 9
                Total de pares entre 1 e 10: 5
                """);

        String ex = Files.readString(Path.of("exemplos/ex.ax"));
        exigirSaida("exemplo_ex", ex, "8\n6\n", """
                Digite a primeira nota:
                Digite a segunda nota:
                Media final: 7
                Aluno aprovado!
                """);

        String pares = Files.readString(Path.of("exemplos/pares.ax"));
        exigirSaida("exemplo_pares_intervalo", pares, "1\n5\n", """
                valor de A e Impar: 1
                valor de A e Par: 2
                valor de A e Impar: 3
                valor de A e Par: 4
                Resumo - Pares: 2 | Impares: 2
                """);
        exigirSaida("exemplo_pares_igual", pares, "5\n5\n", "A e Igual a B: 5 e 5\n");

        String matrizes = Files.readString(Path.of("exemplos/matrizes.ax"));
        exigirSaida("exemplo_matrizes", matrizes, null, """
                matriz[0][0] = 10
                matriz[0][1] = 100
                matriz[0][2] = 30
                matriz[1][0] = 40
                matriz[1][1] = 50
                matriz[1][2] = 60
                Soma total: 290
                IDENTIDADE[1][1] = 1
                """);
    }

    private static void testarModosCliEInterativo() throws IOException, InterruptedException {
        Path buildAbs = Path.of("build").toAbsolutePath();
        Path matAbs = Path.of("exemplos/matematica.ax").toAbsolutePath();
        Path exAbs = Path.of("exemplos/ex.ax").toAbsolutePath();
        Path errosAbs = Path.of("exemplos/erros.ax").toAbsolutePath();

        Path tempDir = Files.createTempDirectory("axiom_cli_");
        try {
            ResultadoExecucao help = rodarProcesso(
                    List.of("java", "-cp", buildAbs.toString(), "src.Main", "--help"),
                    tempDir, null, 10);
            if (help.codigoSaida() != 0 || !help.stdout().contains("terminal interativo")) {
                throw new AssertionError("CLI --help falhou: " + help.stdout());
            }

            ResultadoExecucao cliMat = rodarProcesso(
                    List.of("java", "-cp", buildAbs.toString(), "src.Main", matAbs.toString()),
                    tempDir, null, 10);
            if (cliMat.codigoSaida() != 0 || !cliMat.stdout().contains("Total de pares entre 1 e 10: 5")) {
                throw new AssertionError("CLI execucao direta falhou: " + cliMat.stderr());
            }

            ResultadoExecucao cliErro = rodarProcesso(
                    List.of("java", "-cp", buildAbs.toString(), "src.Main", errosAbs.toString()),
                    tempDir, null, 10);
            if (cliErro.codigoSaida() == 0) {
                throw new AssertionError("CLI deveria falhar para erros.ax");
            }

            ResultadoExecucao cliAsm = rodarProcesso(
                    List.of("java", "-cp", buildAbs.toString(), "src.Main", "--asm", matAbs.toString()),
                    tempDir, null, 10);
            if (cliAsm.codigoSaida() != 0 || !Files.exists(tempDir.resolve("saida.s"))) {
                throw new AssertionError("CLI --asm nao gerou saida.s");
            }

            ResultadoExecucao cliBuild = rodarProcesso(
                    List.of("java", "-cp", buildAbs.toString(), "src.Main", "--build", matAbs.toString(), "-o", "meu_prog"),
                    tempDir, null, 10);
            if (cliBuild.codigoSaida() != 0 || !Files.exists(tempDir.resolve("meu_prog"))) {
                throw new AssertionError("CLI --build falhou");
            }

            ResultadoExecucao cliTabelas = rodarProcesso(
                    List.of("java", "-cp", buildAbs.toString(), "src.Main", "--tabelas",
                            Path.of("exemplos/matrizes.ax").toAbsolutePath().toString()),
                    tempDir, null, 10);
            if (cliTabelas.codigoSaida() != 0 || !cliTabelas.stdout().contains("Matriz 2x3")
                    || !cliTabelas.stdout().contains("int[][]")) {
                throw new AssertionError("CLI --tabelas para matrizes falhou:\n" + cliTabelas.stdout());
            }

            String interativoDireto = "int x = 15;\nint y = 27;\nprint(x + y);\n:fim\n:executar\n:sair\n";
            ResultadoExecucao repl1 = rodarProcesso(
                    List.of("java", "-cp", buildAbs.toString(), "src.Main"),
                    tempDir, interativoDireto, 10);
            if (repl1.codigoSaida() != 0 || !repl1.stdout().contains("\n42\n")) {
                throw new AssertionError("Modo interativo entrada direta falhou:\n" + repl1.stdout());
            }

            String interativoInput = ":arquivo " + exAbs + "\n:executar\n8\n6\n:sair\n";
            ResultadoExecucao repl2 = rodarProcesso(
                    List.of("java", "-cp", buildAbs.toString(), "src.Main"),
                    tempDir, interativoInput, 10);
            if (repl2.codigoSaida() != 0 || !repl2.stdout().contains("Media final: 7")
                    || !repl2.stdout().contains("Aluno aprovado!")) {
                throw new AssertionError("Modo interativo com input() falhou:\n" + repl2.stdout());
            }
        } finally {
            apagarDiretorio(tempDir);
        }
    }

    public static void main(String[] args) throws Exception {
        testarAritmeticaEConversoes();
        testarComparacoesLogicaEStrings();
        testarLacosEscoposEVetores();
        testarMatrizes();
        testarFalhasTempoExecucao();
        testarRecuperacaoMultiplosErros();
        testarExemplosReais();
        testarModosCliEInterativo();
        System.out.println("Todos os testes de integracao nativa (execucao x86-64, CLI e interativo) passaram.");
    }
}
