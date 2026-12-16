package src;

import java.util.*;

public class AutomatoReconhecedor {

    private static final Set<String> RESERVADAS = Set.of(
            "int", "double", "String", "boolean", "const",
            "if", "else", "while", "for", "do",
            "input", "print"
    );

    private String fonte;
    private int pos, linha, coluna;
    private List<Token> tokens;
    private List<String> transicoes = List.of();

    private char atual() {
        return fonte.charAt(pos);
    }

    private boolean fim() {
        return pos >= fonte.length();
    }

    private boolean comeca(String s) {
        return fonte.startsWith(s, pos);
    }

    private boolean letra(char c) {
        return c >= 'a' && c <= 'z'
                || c >= 'A' && c <= 'Z'
                || c == '_';
    }

    private boolean digito(char c) {
        return c >= '0' && c <= '9';
    }

    private String formatarChar(char c) {
        return switch (c) {
            case '\n' -> "\\n";
            case '\t' -> "\\t";
            case '\r' -> "\\r";
            default -> String.valueOf(c);
        };
    }

    private void avancar() {
        if (atual() == '\n') {
            linha++;
            coluna = 1;
        } else {
            coluna++;
        }
        pos++;
    }

    private void emitir(TipoToken tipo, int inicio,
                        int l, int c, String erro,
                        StringBuilder tr) {
        String lexema = fonte.substring(inicio, pos);
        tokens.add(new Token(
                tipo,
                lexema,
                l,
                c,
                erro
        ));
        if (tipo == TipoToken.ERRO) {
            tr.append(" ==> [REJEITA: ERRO \"")
                    .append(lexema)
                    .append("\" (")
                    .append(erro)
                    .append(")]");
        } else {
            tr.append(" ==> [ACEITA: ")
                    .append(tipo)
                    .append(" \"")
                    .append(lexema)
                    .append("\"]");
        }
        transicoes.add(tr.toString());
    }

    public List<String> getTransicoes() {
        return Collections.unmodifiableList(transicoes);
    }

    public List<Token> analisar(String texto) {
        fonte = texto.replace("\r\n", "\n")
                .replace('\r', '\n');

        pos = 0;
        linha = 1;
        coluna = 1;

        tokens = new ArrayList<>();
        transicoes = new ArrayList<>();

        while (!fim()) {
            char ch = atual();

            if (Character.isWhitespace(ch)) {
                avancar();
                continue;
            }

            int inicio = pos;
            int l = linha;
            int c = coluna;

            StringBuilder tr = new StringBuilder();
            tr.append(String.format("%3d:%-3d | q0", l, c));

            TipoToken tipo;
            String erro = "";

            if (comeca("//")) {
                tr.append(" --'/'--> q_barra --'/'--> q_com_linha");
                while (!fim() && atual() != '\n') {
                    avancar();
                }
                tr.append(" ==> [IGNORADO: COMENTARIO_LINHA]");
                transicoes.add(tr.toString());
                continue;

            } else if (comeca("/*")) {
                tr.append(" --'/'--> q_barra --'*'--> q_com_bloco");
                avancar();
                avancar();

                while (!fim() && !comeca("*/")) {
                    avancar();
                }

                if (fim()) {
                    emitir(
                            TipoToken.ERRO,
                            inicio, l, c,
                            "Comentario nao fechado",
                            tr
                    );
                } else {
                    avancar();
                    avancar();
                    tr.append(" --'*/'--> q_fim ==> [IGNORADO: COMENTARIO_BLOCO]");
                    transicoes.add(tr.toString());
                }

                continue;

            } else if (letra(ch)) {
                while (!fim() &&
                        (letra(atual()) || digito(atual()))) {
                    tr.append(" --'").append(formatarChar(atual())).append("'--> q_id");
                    avancar();
                }

                String palavra = fonte.substring(inicio, pos);

                if (RESERVADAS.contains(palavra)) {
                    tipo = TipoToken.PALAVRA_RESERVADA;
                } else if (palavra.equals("true")
                        || palavra.equals("false")) {
                    tipo = TipoToken.BOOLEANO;
                } else {
                    tipo = TipoToken.IDENTIFICADOR;
                }

            } else if (digito(ch) || ch == '.') {
                int pontos = 0;
                boolean temLetra = false;

                while (!fim() &&
                        (digito(atual())
                                || letra(atual())
                                || atual() == '.')) {
                    char atualChar = atual();
                    if (atualChar == '.') {
                        pontos++;
                    }
                    if (letra(atualChar)) {
                        temLetra = true;
                    }
                    String estado = temLetra || pontos > 1 || ch == '.'
                            ? "q_erro"
                            : (pontos == 1 ? "q_real" : "q_num");
                    tr.append(" --'").append(formatarChar(atualChar)).append("'--> ").append(estado);
                    avancar();
                }

                if (pontos == 0 && temLetra) {
                    tipo = TipoToken.ERRO;
                    erro = "Identificador malformado";
                } else if (temLetra
                        || pontos > 1
                        || ch == '.'
                        || fonte.charAt(pos - 1) == '.') {
                    tipo = TipoToken.ERRO;
                    erro = "Numero malformado";
                } else {
                    tipo = pontos == 0
                            ? TipoToken.NUMERO_INTEIRO
                            : TipoToken.NUMERO_REAL;
                }

            } else if (ch == '"') {
                tr.append(" --'\"'--> q_str");
                avancar();

                boolean fechado = false;

                while (!fim() && atual() != '\n') {
                    if (atual() == '"') {
                        tr.append(" --'\"'--> q_str_fim");
                        avancar();
                        fechado = true;
                        break;
                    }

                    if (atual() == '\\') {
                        tr.append(" --'\\'--> q_escape");
                        avancar();

                        if (fim() || atual() == '\n') {
                            break;
                        }
                        tr.append(" --'").append(formatarChar(atual())).append("'--> q_str");
                    }

                    avancar();
                }

                tipo = fechado
                        ? TipoToken.LITERAL
                        : TipoToken.ERRO;

                if (!fechado) {
                    erro = "Literal nao fechado";
                }

            } else if (comeca("==")
                    || comeca("!=")
                    || comeca("<>")
                    || comeca("<=")
                    || comeca(">=")) {
                tipo = (comeca("!=") || comeca("<>"))
                        ? TipoToken.OPERADOR_DIFERENTE
                        : TipoToken.OPERADOR_RELACIONAL;

                tr.append(" --'").append(atual()).append("'--> q_rel");
                avancar();
                tr.append(" --'").append(atual()).append("'--> q_rel_comp");
                avancar();

            } else if (comeca("&&") || comeca("||")) {
                tipo = TipoToken.OPERADOR_LOGICO;

                tr.append(" --'").append(atual()).append("'--> q_log");
                avancar();
                tr.append(" --'").append(atual()).append("'--> q_log_comp");
                avancar();

            } else {
                tipo = switch (ch) {
                    case '+', '-', '*', '/', '%' ->
                            TipoToken.OPERADOR_MATEMATICO;
                    case '=' ->
                            TipoToken.OPERADOR_ATRIBUICAO;
                    case '<', '>' ->
                            TipoToken.OPERADOR_RELACIONAL;
                    case '!' ->
                            TipoToken.OPERADOR_NEGACAO;
                    case '(', ')', '{', '}', '[', ']', ',', ';' ->
                            TipoToken.DELIMITADOR;
                    default ->
                            TipoToken.ERRO;
                };

                if (tipo == TipoToken.ERRO) {
                    erro = "Caractere invalido";
                }

                tr.append(" --'").append(formatarChar(ch)).append("'--> ")
                        .append(tipo == TipoToken.ERRO ? "q_erro" : "q_simbolo");

                avancar();
            }

            emitir(tipo, inicio, l, c, erro, tr);
        }

        tokens.add(new Token(
                TipoToken.FIM_ARQUIVO,
                "EOF",
                linha,
                coluna
        ));
        transicoes.add(String.format("%3d:%-3d | q0 --[EOF]--> q_eof ==> [FIM_ARQUIVO]", linha, coluna));

        return tokens;
    }
}