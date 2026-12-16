package src;

import java.nio.charset.StandardCharsets;
import java.util.*;
import src.AnalisadorSemantico.ProgramaValidado;
import src.TabelaSimbolos.Simbolo;
import src.ast.Comando;
import src.ast.Expressao;

public class GeradorAssembly {

    private final StringBuilder dados = new StringBuilder();
    private final StringBuilder bss = new StringBuilder();
    private final StringBuilder codigo = new StringBuilder();

    private Map<Expressao, Tipo> tiposExpressoes;
    private Map<Token, Simbolo> simbolosComandos;
    private int contador;
    private int pilha;
    private int profundidadeBloco;

    // Fachada de compatibilidade para chamadas diretas com lista de tokens
    public String gerar(List<Token> entrada) {
        List<String> erros = new ArrayList<>();
        for (Token t : entrada) {
            if (t.tipo == TipoToken.ERRO) {
                throw new IllegalArgumentException(
                        Diagnostico.deToken(Diagnostico.Categoria.LEXICO, t, "Erro lexico: " + t.mensagem).toString()
                );
            }
        }

        AnalisadorSintatico.ResultadoSintatico sintatico = new AnalisadorSintatico().analisar(entrada);
        for (Diagnostico d : sintatico.erros()) {
            erros.add(d.toString());
        }

        AnalisadorSemantico.ResultadoSemantico semantico = new AnalisadorSemantico().analisar(sintatico.programa());
        for (Diagnostico d : semantico.erros()) {
            erros.add(d.toString());
        }

        if (!erros.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", erros));
        }

        return gerar(semantico.validado());
    }

    public String gerar(ProgramaValidado validado) {
        this.tiposExpressoes = validado.tiposExpressoes();
        this.simbolosComandos = validado.simbolosComandos();
        this.contador = 0;
        this.pilha = 0;
        this.profundidadeBloco = 0;
        this.dados.setLength(0);
        this.bss.setLength(0);
        this.codigo.setLength(0);

        for (Comando cmd : validado.programa().comandos()) {
            gerarComando(cmd);
        }

        return """
                .intel_syntax noprefix
                .section .rodata
                fmt_int: .asciz "%d"
                fmt_double: .asciz "%.15g"
                scan_double: .asciz "%lf"
                fmt_str: .asciz "%s"
                scan_str: .asciz "%255s"
                verdadeiro: .asciz "true"
                falso: .asciz "false"
                vazio: .byte 0
                """ + dados + ".bss\n" + bss + """
                .text
                .globl main
                main:
                    push rbp
                    mov rbp, rsp
                """ + codigo + """
                    xor eax, eax
                    leave
                    ret
                .Lfalha_execucao:
                    mov eax, 1
                    leave
                    ret
                .section .note.GNU-stack,"",@progbits
                """;
    }

    private void emit(String s) {
        codigo.append("    ").append(s).append('\n');
    }

    private String novo(String prefixo) {
        return prefixo + (++contador);
    }

    private void marca(String rotulo) {
        codigo.append(rotulo).append(":\n");
    }

    private void push() {
        emit("push rax");
        pilha++;
    }

    private void pop() {
        emit("pop r10");
        pilha--;
    }

    private void call(String funcao) {
        if (pilha % 2 != 0) emit("sub rsp, 8");
        emit("call " + funcao + "@PLT");
        if (pilha % 2 != 0) emit("add rsp, 8");
    }

    private Tipo tipoDe(Expressao expr) {
        return tiposExpressoes.get(expr);
    }

    private Simbolo simboloDe(Token nomeToken) {
        return simbolosComandos.get(nomeToken);
    }

    private String mem(Simbolo s) {
        return "[rip + " + s.rotuloAssembly + "]";
    }

    private void converterSeNecessario(Tipo destino, Tipo origem) {
        if (destino == Tipo.DOUBLE && origem == Tipo.INT) {
            emit("cvtsi2sd xmm0, eax");
            emit("movq rax, xmm0");
        }
    }

    private void gravarEscalar(Simbolo s) {
        emit("mov " + (s.tipo.ehLargo() ? "QWORD PTR " + mem(s) + ", rax" : "DWORD PTR " + mem(s) + ", eax"));
    }

    private void carregarEscalar(Simbolo s) {
        emit("mov " + (s.tipo.ehLargo() ? "rax, QWORD PTR " : "eax, DWORD PTR ") + mem(s));
    }

    private void verificarIndiceVetor(Simbolo s, String reg32) {
        emit("cmp " + reg32 + ", 0");
        emit("jl .Lfalha_execucao");
        emit("cmp " + reg32 + ", " + s.linhas);
        emit("jge .Lfalha_execucao");
        emit("movsxd rcx, " + reg32);
        emit("lea rdx, [rip + " + s.rotuloAssembly + "]");
    }

    private void calcularEnderecoMatriz(Simbolo s, String regCol32, String regCol64) {
        emit("cmp r10d, 0");
        emit("jl .Lfalha_execucao");
        emit("cmp r10d, " + s.linhas);
        emit("jge .Lfalha_execucao");
        emit("cmp " + regCol32 + ", 0");
        emit("jl .Lfalha_execucao");
        emit("cmp " + regCol32 + ", " + s.colunas);
        emit("jge .Lfalha_execucao");
        emit("movsxd rcx, r10d");
        emit("imul rcx, rcx, " + s.colunas);
        emit("movsxd " + regCol64 + ", " + regCol32);
        emit("add rcx, " + regCol64);
        emit("lea rdx, [rip + " + s.rotuloAssembly + "]");
    }

    private void gravarElementoVetor(Simbolo s) {
        verificarIndiceVetor(s, "r10d");
        emit((s.tipo.ehLargo() ? "mov QWORD PTR [rdx + rcx*8], rax" : "mov DWORD PTR [rdx + rcx*4], eax"));
    }

    private void carregarElementoVetor(Simbolo s) {
        verificarIndiceVetor(s, "eax");
        emit((s.tipo.ehLargo() ? "mov rax, QWORD PTR [rdx + rcx*8]" : "mov eax, DWORD PTR [rdx + rcx*4]"));
    }

    private void gravarElementoMatriz(Simbolo s) {
        calcularEnderecoMatriz(s, "r11d", "r11");
        emit((s.tipo.ehLargo() ? "mov QWORD PTR [rdx + rcx*8], rax" : "mov DWORD PTR [rdx + rcx*4], eax"));
    }

    private void carregarElementoMatriz(Simbolo s) {
        calcularEnderecoMatriz(s, "eax", "rax");
        emit((s.tipo.ehLargo() ? "mov rax, QWORD PTR [rdx + rcx*8]" : "mov eax, DWORD PTR [rdx + rcx*4]"));
    }

    private void alocarBss(Simbolo s) {
        int bytes = s.tipo.tamanhoBytes();
        long totalBytes = (long) s.totalElementos() * bytes;
        bss.append(".balign ").append(bytes).append('\n')
                .append(s.rotuloAssembly).append(": .zero ").append(totalBytes).append('\n');
    }

    private void inicializarColecaoVazia(Simbolo s) {
        int total = s.totalElementos();
        if (s.tipo == Tipo.STRING) {
            String lInit = novo(".Linit_vec_");
            emit("xor ecx, ecx");
            emit("lea rax, [rip + vazio]");
            emit("lea rdx, [rip + " + s.rotuloAssembly + "]");
            marca(lInit);
            emit("mov QWORD PTR [rdx + rcx*8], rax");
            emit("inc rcx");
            emit("cmp rcx, " + total);
            emit("jl " + lInit);
        } else if (profundidadeBloco > 0) {
            String lInit = novo(".Linit_vec_");
            emit("xor ecx, ecx");
            emit("lea rdx, [rip + " + s.rotuloAssembly + "]");
            marca(lInit);
            emit((s.tipo.ehLargo() ? "mov QWORD PTR [rdx + rcx*8], 0" : "mov DWORD PTR [rdx + rcx*4], 0"));
            emit("inc rcx");
            emit("cmp rcx, " + total);
            emit("jl " + lInit);
        }
    }

    private void emitirElementoLiteral(Simbolo s, int indiceLinear) {
        long deslocamento = (long) indiceLinear * s.tipo.tamanhoBytes();
        if (s.tipo.ehLargo()) {
            emit("mov QWORD PTR [rip + " + s.rotuloAssembly + " + " + deslocamento + "], rax");
        } else {
            emit("mov DWORD PTR [rip + " + s.rotuloAssembly + " + " + deslocamento + "], eax");
        }
    }

    private void gerarComando(Comando cmd) {
        switch (cmd) {
            case Comando.DeclaracaoEscalar d -> {
                Simbolo s = simboloDe(d.nome());
                alocarBss(s);
                if (d.inicializador() != null) {
                    Tipo tInit = gerarExpressao(d.inicializador());
                    converterSeNecessario(s.tipo, tInit);
                } else {
                    if (s.tipo == Tipo.STRING) emit("lea rax, [rip + vazio]");
                    else emit("xor eax, eax");
                }
                gravarEscalar(s);
            }
            case Comando.DeclaracaoVetor d -> {
                Simbolo s = simboloDe(d.nome());
                alocarBss(s);
                if (d.inicializadores() != null) {
                    for (int i = 0; i < d.inicializadores().size(); i++) {
                        Expressao elem = d.inicializadores().get(i);
                        Tipo tElem = gerarExpressao(elem);
                        converterSeNecessario(s.tipo, tElem);
                        emitirElementoLiteral(s, i);
                    }
                } else {
                    inicializarColecaoVazia(s);
                }
            }
            case Comando.DeclaracaoMatriz d -> {
                Simbolo s = simboloDe(d.nome());
                alocarBss(s);
                if (d.inicializadores() != null) {
                    for (int r = 0; r < d.inicializadores().size(); r++) {
                        List<Expressao> linha = d.inicializadores().get(r);
                        for (int c = 0; c < linha.size(); c++) {
                            Expressao elem = linha.get(c);
                            Tipo tElem = gerarExpressao(elem);
                            converterSeNecessario(s.tipo, tElem);
                            emitirElementoLiteral(s, r * s.colunas + c);
                        }
                    }
                } else {
                    inicializarColecaoVazia(s);
                }
            }
            case Comando.AtribuicaoEscalar a -> {
                Simbolo s = simboloDe(a.nome());
                Tipo tVal = gerarExpressao(a.valor());
                converterSeNecessario(s.tipo, tVal);
                gravarEscalar(s);
            }
            case Comando.AtribuicaoVetor a -> {
                Simbolo s = simboloDe(a.nome());
                gerarExpressao(a.indice());
                push();
                Tipo tVal = gerarExpressao(a.valor());
                converterSeNecessario(s.tipo, tVal);
                pop();
                gravarElementoVetor(s);
            }
            case Comando.AtribuicaoMatriz a -> {
                Simbolo s = simboloDe(a.nome());
                gerarExpressao(a.linha());
                push();
                gerarExpressao(a.coluna());
                push();
                Tipo tVal = gerarExpressao(a.valor());
                converterSeNecessario(s.tipo, tVal);
                emit("pop r11");
                pilha--;
                pop();
                gravarElementoMatriz(s);
            }
            case Comando.Print p -> {
                for (Expressao arg : p.argumentos()) {
                    Tipo t = gerarExpressao(arg);
                    imprimir(t);
                }
                emit("mov edi, 10");
                call("putchar");
            }
            case Comando.InputEscalar inp -> entradaEscalar(simboloDe(inp.nome()));
            case Comando.InputVetor inp -> {
                Simbolo s = simboloDe(inp.nome());
                gerarExpressao(inp.indice());
                verificarIndiceVetor(s, "eax");
                emit("mov rax, rcx");
                entradaElementoIndiceValidado(s);
            }
            case Comando.InputMatriz inp -> {
                Simbolo s = simboloDe(inp.nome());
                gerarExpressao(inp.linha());
                push();
                gerarExpressao(inp.coluna());
                pop();
                calcularEnderecoMatriz(s, "eax", "rax");
                emit("mov rax, rcx");
                entradaElementoIndiceValidado(s);
            }
            case Comando.If i -> {
                String lElse = novo(".Lelse_");
                String lFim = novo(".Lfim_");
                gerarExpressao(i.condicao());
                emit("test eax, eax");
                emit("jz " + lElse);
                gerarBloco(i.entao());
                emit("jmp " + lFim);
                marca(lElse);
                if (i.senao() != null) {
                    gerarBloco(i.senao());
                }
                marca(lFim);
            }
            case Comando.While w -> {
                String lInicio = novo(".Lwhile_");
                String lFim = novo(".Lfim_");
                marca(lInicio);
                gerarExpressao(w.condicao());
                emit("test eax, eax");
                emit("jz " + lFim);
                gerarBloco(w.corpo());
                emit("jmp " + lInicio);
                marca(lFim);
            }
            case Comando.DoWhile d -> {
                String lInicio = novo(".Ldo_");
                marca(lInicio);
                gerarBloco(d.corpo());
                gerarExpressao(d.condicao());
                emit("test eax, eax");
                emit("jnz " + lInicio);
            }
            case Comando.For f -> {
                String lCond = novo(".Lfor_cond_");
                String lPasso = novo(".Lfor_passo_");
                String lCorpo = novo(".Lfor_corpo_");
                String lFim = novo(".Lfor_fim_");
                profundidadeBloco++;
                try {
                    if (f.inicializacao() != null) {
                        gerarComando(f.inicializacao());
                    }
                    marca(lCond);
                    if (f.condicao() != null) {
                        gerarExpressao(f.condicao());
                        emit("test eax, eax");
                        emit("jz " + lFim);
                    }
                    emit("jmp " + lCorpo);
                    marca(lPasso);
                    if (f.passo() != null) {
                        gerarComando(f.passo());
                    }
                    emit("jmp " + lCond);
                    marca(lCorpo);
                    gerarBloco(f.corpo());
                    emit("jmp " + lPasso);
                    marca(lFim);
                } finally {
                    profundidadeBloco--;
                }
            }
            case Comando.Bloco b -> gerarBloco(b);
        }
    }

    private void gerarBloco(Comando.Bloco b) {
        profundidadeBloco++;
        try {
            for (Comando c : b.comandos()) {
                gerarComando(c);
            }
        } finally {
            profundidadeBloco--;
        }
    }

    private Tipo gerarExpressao(Expressao expr) {
        return switch (expr) {
            case Expressao.LiteralInteiro lit -> {
                emit("mov eax, " + Integer.parseInt(lit.token().valor));
                yield Tipo.INT;
            }
            case Expressao.LiteralReal lit -> {
                double d = Double.parseDouble(lit.token().valor);
                emit("movabs rax, 0x" + Long.toHexString(Double.doubleToRawLongBits(d)));
                yield Tipo.DOUBLE;
            }
            case Expressao.LiteralString lit -> {
                String rot = literal(lit.token());
                emit("lea rax, [rip + " + rot + "]");
                yield Tipo.STRING;
            }
            case Expressao.LiteralBooleano lit -> {
                emit("mov eax, " + (lit.valor() ? 1 : 0));
                yield Tipo.BOOLEAN;
            }
            case Expressao.Variavel v -> {
                Simbolo s = simboloDe(v.token());
                carregarEscalar(s);
                yield s.tipo;
            }
            case Expressao.AcessoVetor av -> {
                Simbolo s = simboloDe(av.token());
                gerarExpressao(av.indice());
                carregarElementoVetor(s);
                yield s.tipo;
            }
            case Expressao.AcessoMatriz am -> {
                Simbolo s = simboloDe(am.token());
                gerarExpressao(am.linha());
                push();
                gerarExpressao(am.coluna());
                pop();
                carregarElementoMatriz(s);
                yield s.tipo;
            }
            case Expressao.Unaria u -> {
                Tipo opTipo = gerarExpressao(u.operando());
                if (u.token().valor.equals("!")) {
                    emit("xor eax, 1");
                } else if (opTipo == Tipo.INT) {
                    emit("neg eax");
                } else {
                    emit("movabs r10, 0x8000000000000000");
                    emit("xor rax, r10");
                }
                yield opTipo;
            }
            case Expressao.Conversao c -> {
                Tipo origem = gerarExpressao(c.argumento());
                if (c.destino() == Tipo.INT && origem == Tipo.DOUBLE) {
                    emit("movq xmm0, rax");
                    emit("cvttsd2si eax, xmm0");
                } else {
                    converterSeNecessario(c.destino(), origem);
                }
                yield c.destino();
            }
            case Expressao.Binaria b -> gerarBinaria(b);
        };
    }

    private Tipo gerarBinaria(Expressao.Binaria b) {
        String op = b.token().valor;
        if (op.equals("&&") || op.equals("||")) {
            gerarExpressao(b.esquerda());
            String fim = novo(".Llogic_");
            emit("test eax, eax");
            emit((op.equals("&&") ? "jz " : "jnz ") + fim);
            gerarExpressao(b.direita());
            marca(fim);
            return Tipo.BOOLEAN;
        }

        Tipo a = tipoDe(b.esquerda());
        Tipo c = tipoDe(b.direita());

        gerarExpressao(b.esquerda());
        push();
        gerarExpressao(b.direita());
        pop();

        if (Set.of("==", "!=", "<>", "<", "<=", ">", ">=").contains(op)) {
            comparar(a, c, op);
            return Tipo.BOOLEAN;
        }
        return calcular(a, c, op);
    }

    private void carregarDoubles(Tipo a, Tipo b) {
        emit(a == Tipo.DOUBLE ? "movq xmm0, r10" : "cvtsi2sd xmm0, r10d");
        emit(b == Tipo.DOUBLE ? "movq xmm1, rax" : "cvtsi2sd xmm1, eax");
    }

    private Tipo calcular(Tipo a, Tipo b, String op) {
        if (op.equals("%")) {
            emit("mov ecx, eax");
            emit("mov eax, r10d");
            emit("test ecx, ecx");
            emit("jz .Lfalha_execucao");
            emit("cdq");
            emit("idiv ecx");
            emit("mov eax, edx");
            return Tipo.INT;
        }
        if (a == Tipo.DOUBLE || b == Tipo.DOUBLE) {
            carregarDoubles(a, b);
            switch (op) {
                case "+" -> emit("addsd xmm0, xmm1");
                case "-" -> emit("subsd xmm0, xmm1");
                case "*" -> emit("mulsd xmm0, xmm1");
                default -> {
                    String divOk = novo(".Ldiv_ok_");
                    emit("pxor xmm2, xmm2");
                    emit("ucomisd xmm1, xmm2");
                    emit("jp " + divOk);
                    emit("je .Lfalha_execucao");
                    marca(divOk);
                    emit("divsd xmm0, xmm1");
                }
            }
            emit("movq rax, xmm0");
            return Tipo.DOUBLE;
        }
        emit("mov ecx, eax");
        emit("mov eax, r10d");
        switch (op) {
            case "+" -> emit("add eax, ecx");
            case "-" -> emit("sub eax, ecx");
            case "*" -> emit("imul eax, ecx");
            default -> {
                emit("test ecx, ecx");
                emit("jz .Lfalha_execucao");
                emit("cdq");
                emit("idiv ecx");
            }
        }
        return Tipo.INT;
    }

    private void comparar(Tipo a, Tipo b, String op) {
        boolean diferente = op.equals("!=") || op.equals("<>");
        if (a.ehNumerico() && b.ehNumerico() && (a == Tipo.DOUBLE || b == Tipo.DOUBLE)) {
            carregarDoubles(a, b);
            emit("ucomisd xmm0, xmm1");
            emit(switch (op) {
                case "==" -> "sete al";
                case "!=", "<>" -> "setne al";
                case "<" -> "setb al";
                case "<=" -> "setbe al";
                case ">" -> "seta al";
                default -> "setae al";
            });
            if (diferente) {
                emit("setp dl");
                emit("or al, dl");
            } else {
                emit("setnp dl");
                emit("and al, dl");
            }
        } else {
            if (a == Tipo.STRING && b == Tipo.STRING) {
                emit("mov rdi, r10");
                emit("mov rsi, rax");
                call("strcmp");
                emit("cmp eax, 0");
            } else {
                emit("cmp r10d, eax");
            }
            emit(switch (op) {
                case "==" -> "sete al";
                case "!=", "<>" -> "setne al";
                case "<" -> "setl al";
                case "<=" -> "setle al";
                case ">" -> "setg al";
                default -> "setge al";
            });
        }
        emit("movzx eax, al");
    }

    private String literal(Token t) {
        String n = novo("str_");
        StringBuilder s = new StringBuilder();
        for (int i = 1; i < t.valor.length() - 1; i++) {
            char c = t.valor.charAt(i);
            if (c == '\\') {
                c = switch (t.valor.charAt(++i)) {
                    case 'n' -> '\n';
                    case 't' -> '\t';
                    case 'r' -> '\r';
                    case '"' -> '"';
                    case '\\' -> '\\';
                    default -> throw new IllegalArgumentException("Escape nao suportado");
                };
            }
            s.append(c);
        }
        dados.append(n).append(": .byte ");
        for (byte b : s.toString().getBytes(StandardCharsets.UTF_8)) {
            dados.append(b & 255).append(',');
        }
        dados.append("0\n");
        return n;
    }

    private void imprimir(Tipo t) {
        switch (t) {
            case INT -> {
                emit("mov esi, eax");
                emit("lea rdi, [rip + fmt_int]");
                emit("xor eax, eax");
            }
            case DOUBLE -> {
                emit("movq xmm0, rax");
                emit("lea rdi, [rip + fmt_double]");
                emit("mov eax, 1");
            }
            case STRING -> {
                emit("mov rsi, rax");
                emit("lea rdi, [rip + fmt_str]");
                emit("xor eax, eax");
            }
            case BOOLEAN -> {
                emit("test eax, eax");
                emit("lea rsi, [rip + falso]");
                emit("lea rdx, [rip + verdadeiro]");
                emit("cmovne rsi, rdx");
                emit("lea rdi, [rip + fmt_str]");
                emit("xor eax, eax");
            }
        }
        call("printf");
    }

    private void entradaEscalar(Simbolo s) {
        emit("xor edi, edi");
        call("fflush");
        if (s.tipo == Tipo.STRING) {
            emit("mov edi, 256");
            call("malloc");
            emit("test rax, rax");
            emit("jz .Lfalha_execucao");
            gravarEscalar(s);
            emit("mov rsi, rax");
            emit("lea rdi, [rip + scan_str]");
        } else {
            emit("lea rsi, " + mem(s));
            emit("lea rdi, [rip + " + (s.tipo == Tipo.DOUBLE ? "scan_double" : "fmt_int") + "]");
        }
        emit("xor eax, eax");
        call("scanf");
        emit("cmp eax, 1");
        emit("jne .Lfalha_execucao");
        if (s.tipo == Tipo.BOOLEAN) {
            carregarEscalar(s);
            emit("cmp eax, 1");
            emit("ja .Lfalha_execucao");
        }
    }

    private void entradaElementoIndiceValidado(Simbolo s) {
        push();
        emit("xor edi, edi");
        call("fflush");
        if (s.tipo == Tipo.STRING) {
            emit("mov edi, 256");
            call("malloc");
            emit("test rax, rax");
            emit("jz .Lfalha_execucao");
            pop();
            emit("movsxd rcx, r10d");
            emit("lea rdx, [rip + " + s.rotuloAssembly + "]");
            emit("mov QWORD PTR [rdx + rcx*8], rax");
            emit("mov rsi, rax");
            emit("lea rdi, [rip + scan_str]");
            emit("xor eax, eax");
            call("scanf");
            emit("cmp eax, 1");
            emit("jne .Lfalha_execucao");
        } else {
            pop();
            emit("movsxd rcx, r10d");
            emit("lea rdx, [rip + " + s.rotuloAssembly + "]");
            emit("lea rsi, [rdx + rcx*" + s.tipo.tamanhoBytes() + "]");
            emit("lea rdi, [rip + " + (s.tipo == Tipo.DOUBLE ? "scan_double" : "fmt_int") + "]");
            if (s.tipo == Tipo.BOOLEAN) {
                emit("mov rax, rsi");
                push();
            }
            emit("xor eax, eax");
            call("scanf");
            emit("cmp eax, 1");
            emit("jne .Lfalha_execucao");
            if (s.tipo == Tipo.BOOLEAN) {
                pop();
                emit("mov eax, DWORD PTR [r10]");
                emit("cmp eax, 1");
                emit("ja .Lfalha_execucao");
            }
        }
    }
}
