package src;

public record Diagnostico(
        Categoria categoria,
        int linha,
        int coluna,
        int comprimento,
        String mensagem,
        String lexema,
        String sugestao
) {
    public enum Categoria {
        LEXICO("ERRO LÉXICO"),
        SINTATICO("ERRO SINTÁTICO"),
        SEMANTICO("ERRO SEMÂNTICO"),
        GERACAO("ERRO DE GERAÇÃO DE CÓDIGO"),
        LIGACAO("ERRO DE MONTAGEM/LIGAÇÃO"),
        EXECUCAO("ERRO DE EXECUÇÃO");

        private final String rotulo;

        Categoria(String rotulo) {
            this.rotulo = rotulo;
        }

        public String rotulo() {
            return rotulo;
        }
    }

    public static Diagnostico deToken(Categoria categoria, Token token, String mensagem, String sugestao) {
        int comp = token.valor != null && !token.valor.isEmpty() && token.tipo != TipoToken.FIM_ARQUIVO
                ? token.valor.length()
                : 1;
        return new Diagnostico(categoria, token.linha, token.coluna, comp, mensagem, token.valor, sugestao);
    }

    public static Diagnostico deToken(Categoria categoria, Token token, String mensagem) {
        return deToken(categoria, token, mensagem, null);
    }

    public String formatar(String codigoFonte) {
        StringBuilder sb = new StringBuilder();
        sb.append('[').append(categoria.rotulo()).append(']');
        if (linha > 0 && coluna > 0) {
            sb.append(" Linha ").append(linha).append(", coluna ").append(coluna);
        }
        sb.append('\n').append(mensagem);
        if (lexema != null && !lexema.isEmpty() && !mensagem.contains(lexema)) {
            sb.append(" (").append(lexema).append(')');
        }
        sb.append('\n');

        if (codigoFonte != null && linha > 0) {
            String[] linhas = codigoFonte.split("\\R", -1);
            if (linha <= linhas.length) {
                String trecho = linhas[linha - 1];
                int colIdx = Math.max(0, coluna - 1);
                int tamMarcador = Math.max(1, Math.min(comprimento, Math.max(1, trecho.length() - colIdx)));
                sb.append("\n    ").append(trecho).append('\n');
                sb.append("    ").append(" ".repeat(colIdx)).append("^".repeat(tamMarcador)).append('\n');
            }
        }

        if (sugestao != null && !sugestao.isBlank()) {
            sb.append("Sugestão: ").append(sugestao).append('\n');
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        String sufixo = (lexema != null && !lexema.isEmpty()) ? " (" + lexema + ")" : "";
        return linha + ":" + coluna + " - " + mensagem + sufixo;
    }
}
