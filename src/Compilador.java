package src;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import src.AnalisadorSemantico.ProgramaValidado;

public class Compilador {

    public record ResultadoAnalise(
            String codigoFonte,
            List<Token> tokens,
            List<String> transicoes,
            ProgramaValidado programaValidado,
            String assembly,
            List<Diagnostico> diagnosticos
    ) {
        public boolean sucesso() {
            return diagnosticos.isEmpty() && assembly != null;
        }

        public long quantidadeErrosLexicos() {
            return tokens.stream().filter(t -> t.tipo == TipoToken.ERRO).count();
        }
    }

    private final AutomatoReconhecedor automato = new AutomatoReconhecedor();
    private final AnalisadorSintatico sintatico = new AnalisadorSintatico();
    private final AnalisadorSemantico semantico = new AnalisadorSemantico();
    private final GeradorAssembly gerador = new GeradorAssembly();

    public ResultadoAnalise analisarLexico(String codigo) {
        List<Token> tokens = automato.analisar(codigo);
        List<String> transicoes = automato.getTransicoes();
        List<Diagnostico> diagnosticos = new ArrayList<>();
        for (Token t : tokens) {
            if (t.tipo == TipoToken.ERRO) {
                diagnosticos.add(Diagnostico.deToken(
                        Diagnostico.Categoria.LEXICO,
                        t,
                        "Erro lexico: " + t.mensagem
                ));
            }
        }
        return new ResultadoAnalise(codigo, tokens, transicoes, null, null, List.copyOf(diagnosticos));
    }

    public ResultadoAnalise compilar(String codigo) {
        ResultadoAnalise lexico = analisarLexico(codigo);
        if (!lexico.diagnosticos().isEmpty()) {
            return lexico;
        }

        List<Diagnostico> todosErros = new ArrayList<>();
        AnalisadorSintatico.ResultadoSintatico resSintatico = sintatico.analisar(lexico.tokens());
        todosErros.addAll(resSintatico.erros());

        AnalisadorSemantico.ResultadoSemantico resSemantico = semantico.analisar(resSintatico.programa());
        todosErros.addAll(resSemantico.erros());

        if (!todosErros.isEmpty()) {
            return new ResultadoAnalise(
                    codigo,
                    lexico.tokens(),
                    lexico.transicoes(),
                    resSemantico.validado(),
                    null,
                    List.copyOf(todosErros)
            );
        }

        try {
            String assembly = gerador.gerar(resSemantico.validado());
            return new ResultadoAnalise(
                    codigo,
                    lexico.tokens(),
                    lexico.transicoes(),
                    resSemantico.validado(),
                    assembly,
                    List.of()
            );
        } catch (RuntimeException e) {
            Diagnostico erroGeracao = new Diagnostico(
                    Diagnostico.Categoria.GERACAO,
                    0,
                    0,
                    1,
                    "Falha na geracao de codigo Assembly: " + e.getMessage(),
                    null,
                    null
            );
            return new ResultadoAnalise(
                    codigo,
                    lexico.tokens(),
                    lexico.transicoes(),
                    resSemantico.validado(),
                    null,
                    List.of(erroGeracao)
            );
        }
    }

    public boolean montarComGcc(Path asmPath, Path binPath, PrintStream errOut)
            throws IOException, InterruptedException {
        Process gcc = new ProcessBuilder("gcc", asmPath.toString(), "-o", binPath.toString())
                .inheritIO()
                .start();
        int status = gcc.waitFor();
        if (status != 0) {
            Diagnostico diag = new Diagnostico(
                    Diagnostico.Categoria.LIGACAO,
                    0,
                    0,
                    1,
                    "Falha na montagem ou ligacao com GCC (codigo " + status + ").",
                    null,
                    null
            );
            errOut.println(diag.formatar(null));
            return false;
        }
        return true;
    }

    public int executarBinario(Path binPath) throws IOException, InterruptedException {
        System.out.flush();
        System.err.flush();
        Process exec = new ProcessBuilder(binPath.toAbsolutePath().toString())
                .inheritIO()
                .start();
        return exec.waitFor();
    }

    public void exibirDiagnosticos(PrintStream out, ResultadoAnalise resultado) {
        for (Diagnostico d : resultado.diagnosticos()) {
            out.println();
            out.print(d.formatar(resultado.codigoFonte()));
        }
    }

    public int contarLinhas(String codigo) {
        return Math.max(1, (int) codigo.lines().count());
    }
}
