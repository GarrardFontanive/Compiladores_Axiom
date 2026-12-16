package src;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public class TerminalInterativo {

    private static final Path ASSEMBLY_PADRAO = Path.of("saida.s").toAbsolutePath();
    private static final Path EXECUTAVEL_PADRAO = Path.of("programa").toAbsolutePath();
    private static final InputStream STDIN_SEM_BUFFER = new FileInputStream(FileDescriptor.in);

    private final Compilador compilador;
    private final StringBuilder bufferCodigo = new StringBuilder();

    private String ultimaEntrada = "";
    private Compilador.ResultadoAnalise ultimoResultado = null;
    private boolean entradaPendente = false;

    public TerminalInterativo(Compilador compilador) {
        this.compilador = compilador;
    }

    public void iniciar() {
        bannerInicial();
        InputStream entradaPadrao = (System.in instanceof BufferedInputStream) ? STDIN_SEM_BUFFER : System.in;

        while (true) {
            System.out.print("\naxiom > ");
            System.out.flush();

            String entrada;
            try {
                entrada = lerLinhaSemBuffer(entradaPadrao);
            } catch (IOException e) {
                System.err.println("Erro de leitura na entrada padrao: " + e.getMessage());
                break;
            }

            if (entrada == null) {
                break;
            }

            String cmd = entrada.trim();
            if (cmd.equalsIgnoreCase("sair") || cmd.equalsIgnoreCase(":sair")) {
                break;
            }

            if (cmd.isBlank()) {
                if (entradaPendente) {
                    bufferCodigo.append('\n');
                }
                continue;
            }

            if (cmd.startsWith(":")) {
                processarComando(cmd, entradaPadrao);
            } else {
                if (!entradaPendente) {
                    bufferCodigo.setLength(0);
                    entradaPendente = true;
                }
                bufferCodigo.append(entrada).append('\n');
            }
        }
    }

    private void processarComando(String cmd, InputStream entradaPadrao) {
        if (cmd.equals(":ajuda")) {
            ajuda();
        } else if (cmd.equals(":arquivo") || cmd.startsWith(":arquivo ")) {
            String caminho = cmd.length() > 8 ? limparAspas(cmd.substring(8).trim()) : "";
            if (caminho.isEmpty()) {
                System.out.println("Uso: :arquivo <caminho>");
            } else {
                carregarArquivo(caminho);
            }
        } else if (cmd.equals(":bloco")) {
            lerBloco(entradaPadrao);
        } else if (cmd.equals(":fim")) {
            finalizarBuffer();
        } else if (cmd.equals(":codigo")) {
            exibirCodigoAtual();
        } else if (cmd.equals(":analisar")) {
            if (entradaPendente) {
                finalizarBuffer();
            } else if (ultimaEntrada.isEmpty()) {
                System.out.println("Nenhum codigo carregado ou digitado.");
            } else {
                analisarComRelatorio(ultimaEntrada, false);
            }
        } else if (cmd.equals(":tokens")) {
            exibirTokens();
        } else if (cmd.equals(":automato")) {
            exibirAutomato();
        } else if (cmd.equals(":tabelas")) {
            exibirTabelas(true, true, true);
        } else if (cmd.equals(":simbolos")) {
            exibirTabelas(true, false, false);
        } else if (cmd.equals(":blocos")) {
            exibirTabelas(false, false, true);
        } else if (cmd.equals(":asm")) {
            exibirAssembly();
        } else if (cmd.equals(":compilar")) {
            compilar();
        } else if (cmd.equals(":executar")) {
            executar();
        } else if (cmd.equals(":limpar")) {
            limparEstado();
        } else {
            System.out.println("Comando desconhecido: " + cmd + ". Digite :ajuda para consultar os comandos.");
        }
    }

    // Leitura byte a byte evita bufferizacao antecipada de bytes destinados a processos filhos com input()
    private String lerLinhaSemBuffer(InputStream in) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1) {
            if (b == '\n') {
                break;
            }
            baos.write(b);
        }
        if (b == -1 && baos.size() == 0) {
            return null;
        }
        String linha = baos.toString(StandardCharsets.UTF_8);
        if (linha.endsWith("\r")) {
            linha = linha.substring(0, linha.length() - 1);
        }
        return linha;
    }

    private String limparAspas(String s) {
        if (s.length() >= 2 && ((s.startsWith("\"") && s.endsWith("\"")) || (s.startsWith("'") && s.endsWith("'")))) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }

    private void lerBloco(InputStream entradaPadrao) {
        System.out.println("Cole o programa. Digite :fim para analisar.");
        StringBuilder bloco = new StringBuilder();

        try {
            while (true) {
                String linha = lerLinhaSemBuffer(entradaPadrao);
                if (linha == null || linha.trim().equals(":fim")) {
                    break;
                }
                bloco.append(linha).append('\n');
            }
        } catch (IOException e) {
            System.err.println("Erro ao ler bloco: " + e.getMessage());
            return;
        }

        bufferCodigo.setLength(0);
        entradaPendente = false;
        analisarComRelatorio(bloco.toString(), true);
    }

    private void finalizarBuffer() {
        if (entradaPendente) {
            String codigo = bufferCodigo.toString();
            bufferCodigo.setLength(0);
            entradaPendente = false;
            analisarComRelatorio(codigo, false);
        } else if (!ultimaEntrada.isEmpty()) {
            analisarComRelatorio(ultimaEntrada, false);
        } else {
            System.out.println("Nenhum codigo no buffer. Digite linhas de codigo ou use :bloco / :arquivo.");
        }
    }

    private void carregarArquivo(String caminho) {
        try {
            String codigo = Files.readString(Path.of(caminho));
            bufferCodigo.setLength(0);
            entradaPendente = false;
            analisarComRelatorio(codigo, true);
        } catch (IOException | InvalidPathException e) {
            System.out.println("Erro ao ler arquivo: " + e.getMessage());
        }
    }

    private boolean analisarComRelatorio(String codigo, boolean exibirTabelas) {
        ultimaEntrada = codigo;

        System.out.println("\n[1/3] ANALISE LEXICA");
        Compilador.ResultadoAnalise resultado = compilador.compilar(codigo);
        ultimoResultado = resultado;

        System.out.println("LIN:COL | TIPO                  | LEXEMA");
        for (Token t : resultado.tokens()) {
            System.out.println(t);
        }

        long errosLexicos = resultado.quantidadeErrosLexicos();
        System.out.println("Erros lexicos: " + errosLexicos);

        if (errosLexicos > 0) {
            compilador.exibirDiagnosticos(System.out, resultado);
            System.out.println("\nCompilacao cancelada: erros lexicos.");
            return false;
        }

        System.out.println("\n[2/3] ANALISE SINTATICA E SEMANTICA");
        if (!resultado.sucesso()) {
            System.out.println("\nERROS DE COMPILACAO");
            compilador.exibirDiagnosticos(System.out, resultado);
            System.out.println("\n" + resultado.diagnosticos().size() + " erro(s) encontrado(s).");
            System.out.println("Nenhum novo Assembly gerado.");
            System.out.println("\n[3/3] GERACAO DE ASSEMBLY CANCELADA");
            return false;
        }

        try {
            Files.writeString(ASSEMBLY_PADRAO, resultado.assembly());
            System.out.println("Assembly gerado com sucesso!");
            System.out.println("Arquivo: " + ASSEMBLY_PADRAO);
            System.out.println("\n[3/3] GERACAO DE ASSEMBLY CONCLUIDA");

            if (exibirTabelas) {
                TabelaSimbolos tabela = resultado.programaValidado() != null
                        ? resultado.programaValidado().tabela()
                        : null;
                Tabelas.mostrar(resultado.tokens(), compilador.contarLinhas(codigo), tabela);
            }
            return true;
        } catch (IOException e) {
            System.out.println("Erro ao salvar Assembly: " + e.getMessage());
            System.out.println("\n[3/3] GERACAO DE ASSEMBLY CANCELADA");
            return false;
        }
    }

    private boolean garantirCompilacaoDisponivel() {
        if (entradaPendente) {
            String codigo = bufferCodigo.toString();
            bufferCodigo.setLength(0);
            entradaPendente = false;
            ultimaEntrada = codigo;
            ultimoResultado = compilador.compilar(codigo);
            if (!ultimoResultado.sucesso()) {
                compilador.exibirDiagnosticos(System.out, ultimoResultado);
            }
            return ultimoResultado.sucesso();
        }
        if (ultimaEntrada.isEmpty() || ultimoResultado == null) {
            System.out.println("Analise um codigo primeiro (digite linhas e :fim, ou use :arquivo <caminho>).");
            return false;
        }
        if (!ultimoResultado.sucesso()) {
            compilador.exibirDiagnosticos(System.out, ultimoResultado);
            return false;
        }
        return true;
    }

    private boolean garantirTokensDisponiveis() {
        if (entradaPendente) {
            ultimaEntrada = bufferCodigo.toString();
            bufferCodigo.setLength(0);
            entradaPendente = false;
            ultimoResultado = compilador.compilar(ultimaEntrada);
        }
        if (ultimoResultado == null || ultimoResultado.tokens().isEmpty()) {
            System.out.println("Analise um codigo primeiro.");
            return false;
        }
        return true;
    }

    private void exibirCodigoAtual() {
        String codigo = entradaPendente ? bufferCodigo.toString() : ultimaEntrada;
        if (codigo.isEmpty()) {
            System.out.println("Nenhum codigo armazenado no momento.");
            return;
        }
        System.out.println("=== CODIGO ATUAL ===");
        String[] linhas = codigo.split("\\R", -1);
        int limite = linhas.length;
        if (limite > 1 && linhas[limite - 1].isEmpty()) {
            limite--;
        }
        for (int i = 0; i < limite; i++) {
            System.out.printf("%3d | %s%n", i + 1, linhas[i]);
        }
    }

    private void exibirTokens() {
        if (!garantirTokensDisponiveis()) {
            return;
        }
        System.out.println("=== TOKENS ===");
        ultimoResultado.tokens().forEach(System.out::println);
        System.out.println("Erros lexicos: " + ultimoResultado.quantidadeErrosLexicos());
    }

    private void exibirAutomato() {
        if (!garantirTokensDisponiveis()) {
            return;
        }
        System.out.println("=== TRANSICOES DO AUTOMATO ===");
        ultimoResultado.transicoes().forEach(System.out::println);
    }

    private void exibirTabelas(boolean simbolos, boolean lexica, boolean blocos) {
        if (!garantirTokensDisponiveis()) {
            return;
        }
        if (ultimoResultado.quantidadeErrosLexicos() > 0) {
            System.out.println("Corrija os erros lexicos antes de gerar as tabelas.");
            return;
        }
        int total = compilador.contarLinhas(ultimaEntrada);
        TabelaSimbolos tabela = ultimoResultado.programaValidado() != null
                ? ultimoResultado.programaValidado().tabela()
                : null;
        if (simbolos && lexica && blocos) {
            Tabelas.mostrar(ultimoResultado.tokens(), total, tabela);
        } else if (simbolos) {
            Tabelas.mostrarSimbolos(ultimoResultado.tokens(), total, tabela);
        } else if (blocos) {
            Tabelas.mostrarBlocos(ultimoResultado.tokens(), total, tabela);
        }
    }

    private boolean exibirAssembly() {
        if (!garantirCompilacaoDisponivel()) {
            return false;
        }
        try {
            Files.writeString(ASSEMBLY_PADRAO, ultimoResultado.assembly());
            System.out.println("\n===== ASSEMBLY GERADO =====");
            System.out.println(ultimoResultado.assembly());
            System.out.println("===========================");
            System.out.println("Arquivo: " + ASSEMBLY_PADRAO);
            return true;
        } catch (IOException e) {
            System.out.println("Erro ao salvar Assembly: " + e.getMessage());
            return false;
        }
    }

    private boolean compilar() {
        System.out.println("\n[COMPILADOR] Validando e gerando Assembly...");
        if (!garantirCompilacaoDisponivel()) {
            return false;
        }
        try {
            Files.writeString(ASSEMBLY_PADRAO, ultimoResultado.assembly());
            System.out.println("[COMPILADOR] Montando e ligando com GCC...");
            if (!compilador.montarComGcc(ASSEMBLY_PADRAO, EXECUTAVEL_PADRAO, System.out)) {
                return false;
            }
            System.out.println("[COMPILADOR] Executavel gerado com sucesso: " + EXECUTAVEL_PADRAO);
            return true;
        } catch (IOException e) {
            System.out.println("Erro ao compilar: " + e.getMessage());
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Compilacao interrompida.");
            return false;
        }
    }

    private void executar() {
        if (!compilar()) {
            System.out.println("Execucao cancelada devido a erros.");
            return;
        }

        System.out.println("\n==========================================");
        System.out.println("          EXECUCAO DO PROGRAMA");
        System.out.println("==========================================\n");

        try {
            int resultado = compilador.executarBinario(EXECUTAVEL_PADRAO);
            System.out.println("\n==========================================");
            System.out.println("Programa encerrado.");
            System.out.println("Codigo de saida: " + resultado);
            System.out.println("==========================================");
        } catch (IOException e) {
            System.out.println("Erro ao executar: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Execucao interrompida.");
        }
    }

    private void limparEstado() {
        bufferCodigo.setLength(0);
        entradaPendente = false;
        ultimaEntrada = "";
        ultimoResultado = null;
        System.out.println("Estado e buffer de codigo limpos.");
    }

    private void bannerInicial() {
        System.out.println("""
                ========================================
                             AXIOM COMPILER
                          From source to machine.
                ========================================

                Digite :ajuda para consultar os comandos.""");
    }

    private void ajuda() {
        System.out.println("""

                ================================================
                           A X I O M   C O M P I L E R

                             From source to machine.

                        Version 0.1.0 | Java | x86-64
                ================================================

                  CODIGO-FONTE
                  <linhas> + :fim    Digitar codigo direto e analisar
                  :bloco             Inserir bloco ate :fim
                  :arquivo <caminho> Carregar e analisar arquivo .ax
                  :codigo            Exibir codigo armazenado
                  :limpar            Limpar codigo e analise atual

                  ANALISE E TABELAS
                  :analisar          Analisar codigo atual
                  :tokens            Exibir lista de tokens
                  :automato          Exibir transicoes do automato
                  :tabelas           Exibir todas as tabelas
                  :simbolos          Exibir tabela de simbolos
                  :blocos            Exibir tabela de blocos/codigos

                  COMPILACAO E EXECUCAO
                  :asm               Gerar e exibir Assembly x86-64
                  :compilar          Gerar executavel nativo
                  :executar          Compilar e executar programa

                  SISTEMA
                  :ajuda             Exibir comandos
                  :sair / sair       Encerrar Axiom

                ================================================""");
    }
}
