package src;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public class InterfaceCLI {

    private final Compilador compilador;

    public InterfaceCLI(Compilador compilador) {
        this.compilador = compilador;
    }

    public int executar(String[] args) {
        boolean modoAsm = false;
        boolean modoTabelas = false;
        boolean modoBuild = false;
        String caminhoArquivo = null;
        String caminhoSaida = "programa";

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "--help", "-h" -> {
                    uso();
                    return 0;
                }
                case "--asm" -> modoAsm = true;
                case "--tabelas" -> modoTabelas = true;
                case "--build" -> modoBuild = true;
                case "-o" -> {
                    if (i + 1 >= args.length) {
                        System.err.println("Erro: a opcao '-o' exige um caminho de saida.");
                        uso();
                        return 1;
                    }
                    caminhoSaida = args[++i];
                }
                default -> {
                    if (arg.startsWith("-")) {
                        System.err.println("Opcao desconhecida: " + arg);
                        uso();
                        return 1;
                    }
                    if (caminhoArquivo != null) {
                        System.err.println("Erro: multiplos arquivos informados (" + caminhoArquivo + " e " + arg + ").");
                        uso();
                        return 1;
                    }
                    caminhoArquivo = arg;
                }
            }
        }

        if (caminhoArquivo == null) {
            System.err.println("Erro: nenhum arquivo .ax informado.");
            uso();
            return 1;
        }

        return executarPipeline(caminhoArquivo, caminhoSaida, modoAsm, modoTabelas, modoBuild);
    }

    private int executarPipeline(
            String caminho,
            String saidaBinario,
            boolean exibirAsm,
            boolean exibirTabelas,
            boolean manterBinario
    ) {
        String codigo;
        try {
            codigo = Files.readString(Path.of(caminho));
        } catch (IOException | InvalidPathException e) {
            System.err.println("Erro ao ler arquivo: " + e.getMessage());
            return 1;
        }

        Compilador.ResultadoAnalise resultado = compilador.compilar(codigo);

        if (exibirTabelas) {
            System.out.println("=== TOKENS ===");
            resultado.tokens().forEach(System.out::println);
            System.out.println("\n=== TRANSICOES DO AUTOMATO ===");
            resultado.transicoes().forEach(System.out::println);
        }

        if (!resultado.sucesso()) {
            compilador.exibirDiagnosticos(System.err, resultado);
            return 1;
        }

        if (exibirTabelas) {
            TabelaSimbolos tabela = resultado.programaValidado() != null
                    ? resultado.programaValidado().tabela()
                    : null;
            Tabelas.mostrar(resultado.tokens(), compilador.contarLinhas(codigo), tabela);
        }

        if (exibirAsm) {
            try {
                Files.writeString(Path.of("saida.s"), resultado.assembly());
                System.out.println(resultado.assembly());
            } catch (IOException e) {
                System.err.println("Erro ao salvar saida.s: " + e.getMessage());
                return 1;
            }
        }

        if ((exibirTabelas || exibirAsm) && !manterBinario) {
            return 0;
        }

        try {
            Path tempAsm = Files.createTempFile("axiom_", ".s");
            Path binPath = manterBinario ? Path.of(saidaBinario) : Files.createTempFile("axiom_", ".bin");

            Files.writeString(tempAsm, resultado.assembly());
            boolean montado = compilador.montarComGcc(tempAsm, binPath, System.err);
            Files.deleteIfExists(tempAsm);

            if (!montado) {
                if (!manterBinario) {
                    Files.deleteIfExists(binPath);
                }
                return 1;
            }

            if (manterBinario) {
                System.out.println("Compilado com sucesso: " + binPath.toAbsolutePath());
                return 0;
            }

            int exitCode = compilador.executarBinario(binPath);
            Files.deleteIfExists(binPath);
            return exitCode;

        } catch (IOException e) {
            System.err.println("Falha na execucao: " + e.getMessage());
            return 1;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Execucao interrompida.");
            return 1;
        }
    }

    private void uso() {
        System.out.println("""
                Uso:
                  axiom                           Inicia o terminal interativo
                  axiom <arquivo.ax>              Valida, compila e executa direto
                  axiom --build <arquivo.ax>      Gera executavel nativo (-o <saida>)
                  axiom --asm <arquivo.ax>        Exibe e gera saida.s
                  axiom --tabelas <arquivo.ax>    Exibe tokens, automato e tabelas
                  axiom --help                    Exibe esta ajuda
                """);
    }
}
