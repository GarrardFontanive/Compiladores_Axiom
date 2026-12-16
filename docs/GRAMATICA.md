# Gramática Formal da Linguagem AXIOM (EBNF)

Esta especificação descreve a gramática livre de contexto efetivamente reconhecida por [AnalisadorSintatico.java](../src/AnalisadorSintatico.java) e os padrões léxicos reconhecidos por [AutomatoReconhecedor.java](../src/AutomatoReconhecedor.java).

## 1. Estrutura do Programa e Comandos

```ebnf
programa         ::= { comando } EOF ;

comando          ::= declaracao
                   | atribuicao ";"
                   | cmd_print
                   | cmd_input
                   | cmd_if
                   | cmd_while
                   | cmd_do_while
                   | cmd_for
                   | bloco ;

bloco            ::= "{" { comando } "}" ;
```

## 2. Declarações e Atribuições

```ebnf
declaracao       ::= [ "const" ] tipo [ dimensoes ] IDENTIFICADOR [ "=" inicializador ] ";" ;

tipo             ::= "int" | "double" | "String" | "boolean" ;

dimensoes        ::= "[" [ NUMERO_INTEIRO ] "]" [ "[" [ NUMERO_INTEIRO ] "]" ] ;

inicializador    ::= expressao
                   | lista_vetor
                   | lista_matriz ;

lista_vetor      ::= "[" [ expressao { "," expressao } ] "]" ;

lista_matriz     ::= "[" [ lista_vetor { "," lista_vetor } ] "]" ;

atribuicao       ::= IDENTIFICADOR [ "[" expressao "]" [ "[" expressao "]" ] ] "=" expressao ;
```

> **Notas semânticas aplicadas pelo [AnalisadorSemantico.java](../src/AnalisadorSemantico.java):**
> - Declarações `const` exigem inicializador.
> - Vetores e matrizes sem inicializador exigem todas as dimensões declaradas explicitamente com inteiros positivos.
> - Matrizes devem ser retangulares (todas as linhas com a mesma quantidade de colunas).
> - Vetores e matrizes não podem ser vazios na inicialização.

## 3. Entrada, Saída e Controle de Fluxo

```ebnf
cmd_print        ::= "print" "(" [ expressao { "," expressao } ] ")" ";" ;

cmd_input        ::= "input" "(" IDENTIFICADOR [ "[" expressao "]" [ "[" expressao "]" ] ] ")" ";" ;

cmd_if           ::= "if" "(" expressao ")" bloco [ "else" bloco ] ;

cmd_while        ::= "while" "(" expressao ")" bloco ;

cmd_do_while     ::= "do" bloco "while" "(" expressao ")" ";" ;

cmd_for          ::= "for" "(" for_init ";" [ expressao ] ";" [ atribuicao ] ")" bloco ;

for_init         ::= declaracao_sem_pv | atribuicao | /* vazio */ ;
```

*(Na implementação concreta, quando `for` inicia com declaração, o `;` final faz parte da própria `declaracao`; quando inicia com atribuição ou vazio, o `;` é consumido explicitamente.)*

## 4. Expressões e Precedência

Da menor para a maior precedência:

```ebnf
expressao        ::= ou_logico ;

ou_logico        ::= e_logico { "||" e_logico } ;

e_logico         ::= relacao { "&&" relacao } ;

relacao          ::= soma { ( "==" | "!=" | "<>" | "<" | "<=" | ">" | ">=" ) soma } ;

soma             ::= termo { ( "+" | "-" ) termo } ;

termo            ::= fator { ( "*" | "/" | "%" ) fator } ;

fator            ::= ( "!" | "-" ) fator
                   | "(" expressao ")"
                   | ( "int" | "double" ) "(" expressao ")"
                   | NUMERO_INTEIRO
                   | NUMERO_REAL
                   | LITERAL
                   | BOOLEANO
                   | IDENTIFICADOR [ "[" expressao "]" [ "[" expressao "]" ] ] ;
```

## 5. Definições Léxicas

```ebnf
IDENTIFICADOR    ::= ( LETRA | "_" ) { LETRA | DIGITO | "_" } ;
NUMERO_INTEIRO   ::= DIGITO { DIGITO } ;
NUMERO_REAL      ::= DIGITO { DIGITO } "." DIGITO { DIGITO } ;
LITERAL          ::= '"' { CARACTERE_LITERAL | ESCAPE } '"' ;
BOOLEANO         ::= "true" | "false" ;
ESCAPE           ::= "\" ( "n" | "t" | "r" | '"' | "\" ) ;
LETRA            ::= "a".."z" | "A".."Z" ;
DIGITO           ::= "0".."9" ;
```

Comentários ignorados pelo analisador léxico:
- Linha: `//` até `\n` ou fim de arquivo.
- Bloco: `/*` até `*/` (gera erro léxico se não fechado antes de EOF).
