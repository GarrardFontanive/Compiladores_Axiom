# Análise Sintática e AST

A análise sintática é realizada por [AnalisadorSintatico.java](../src/AnalisadorSintatico.java) usando um **parser descendente recursivo** que transforma a lista de tokens em uma Árvore Sintática Abstrata (AST).

## Árvore Sintática Abstrata (`src/ast/`)

- [Programa.java](../src/ast/Programa.java): contém a lista ordenada de comandos de alto nível.
- [Comando.java](../src/ast/Comando.java): `sealed interface` com registros imutáveis para:
  - Declarações (`DeclaracaoEscalar`, `DeclaracaoVetor`, `DeclaracaoMatriz`)
  - Atribuições (`AtribuicaoEscalar`, `AtribuicaoVetor`, `AtribuicaoMatriz`)
  - Entrada e saída (`Print`, `InputEscalar`, `InputVetor`, `InputMatriz`)
  - Controle de fluxo (`If`, `While`, `DoWhile`, `For`, `Bloco`)
- [Expressao.java](../src/ast/Expressao.java): `sealed interface` para literais, variáveis, acessos `1D`/`2D`, operações unárias (`!`, `-`), binárias (aritméticas, relacionais e lógicas) e conversões explícitas (`int(...)`, `double(...)`).

## Precedência e Associatividade

O encadeamento de métodos (`expressao` → `logico(false)` → `logico(true)` → `relacao` → `soma` → `aritmetica(true)` → `fator`) garante:
- Precedência decrescente: unários/primários → `* / %` → `+ -` → relacionais → `&&` → `||`.
- Associatividade à esquerda para todos os operadores binários.

## Recuperação de Erros Sintáticos

Em caso de erro durante o parsing de um comando, o analisador registra um `Diagnostico` de categoria `SINTATICO` e executa `sincronizar()`, avançando até `;`, `}` ou início de novo comando em linha subsequente, permitindo detectar múltiplos erros no mesmo arquivo sem travamentos.
