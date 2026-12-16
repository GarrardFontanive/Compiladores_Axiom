# Análise Léxica

A análise léxica é implementada em [AutomatoReconhecedor.java](../src/AutomatoReconhecedor.java) com base em autômatos finitos determinísticos (AFDs) para reconhecimento de linguagens regulares.

## Fundamentação Teórica

- **Linguagem Regular → AFD:** cada categoria de lexema (identificadores, números inteiros, números reais, literais, operadores, delimitadores e comentários) corresponde a um padrão regular reconhecido deterministicamente caractere a caractere a partir do estado inicial `q0`.
- **Rastreamento real das transições:** a cada token analisado, o autômato registra em `getTransicoes()` a sequência efetiva de estados percorridos (`q0 --'c'--> q_id ==> [ACEITA: ...]` ou `==> [REJEITA: ERRO ...]`), exibida em `--tabelas` e no comando `:automato`.
- **Posição exata:** o analisador acompanha `linha` e `coluna` em cada avanço de caractere (normalizando `\r\n` e `\r` para `\n`), viabilizando diagnósticos precisos.

## Categorias de Tokens ([TipoToken.java](../src/TipoToken.java))

- `PALAVRA_RESERVADA`: `int`, `double`, `String`, `boolean`, `const`, `if`, `else`, `while`, `for`, `do`, `input`, `print`
- `BOOLEANO`: `true`, `false`
- `IDENTIFICADOR`: `[A-Za-z_][A-Za-z0-9_]*`
- `NUMERO_INTEIRO`: `[0-9]+`
- `NUMERO_REAL`: `[0-9]+\.[0-9]+`
- `LITERAL`: string entre aspas duplas com escapes `\n`, `\t`, `\r`, `\"`, `\\`
- `OPERADOR_MATEMATICO`: `+`, `-`, `*`, `/`, `%`
- `OPERADOR_ATRIBUICAO`: `=`
- `OPERADOR_RELACIONAL`: `<`, `>`, `<=`, `>=`, `==`
- `OPERADOR_DIFERENTE`: `!=`, `<>`
- `OPERADOR_LOGICO`: `&&`, `||`
- `OPERADOR_NEGACAO`: `!`
- `DELIMITADOR`: `(`, `)`, `{`, `}`, `[`, `]`, `,`, `;`
- `ERRO` e `FIM_ARQUIVO`

## Recuperação de Erros Léxicos

Quando encontra cadeias malformadas (`1nteiro`, `3.14.15`, `12.5abc`, `10.`), literais não fechados, comentários de bloco não fechados ou símbolos inválidos (`@`, `$`), o autômato emite um token `TipoToken.ERRO` com a mensagem específica e continua o processamento dos caracteres subsequentes.
