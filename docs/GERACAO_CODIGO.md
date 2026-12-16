# Geração de Código Assembly x86-64

O módulo [GeradorAssembly.java](../src/GeradorAssembly.java) percorre `ProgramaValidado` e emite código Assembly x86-64 em sintaxe Intel (`.intel_syntax noprefix`) compatível com montagem e ligação via GCC no Linux.

## Convenções e Estrutura do Assembly

- **ABI:** System V AMD64 ABI (`rdi`, `rsi`, `rdx`, `rcx` para argumentos inteiros/ponteiros; `xmm0`/`xmm1` para ponto flutuante; `al` com contagem de registradores vetoriais para chamadas variádicas como `printf` e `scanf`).
- **Alinhamento de pilha:** o contador `pilha` rastreia empilhamentos temporários de expressões; antes de qualquer `call ...@PLT`, ajusta `rsp` em 8 bytes caso `pilha % 2 != 0`, garantindo alinhamento de 16 bytes.
- **Segmentos:**
  - `.rodata`: formatos de E/S (`%d`, `%.15g`, `%lf`, `%s`, `%255s`), constantes `"true"`, `"false"`, string vazia e literais UTF-8 do programa.
  - `.bss`: variáveis escalares, vetores e matrizes alinhados com `.balign 4` (`int`/`boolean`) ou `.balign 8` (`double`/`String`).
  - `.text`: função `main` e rótulo `.Lfalha_execucao` (retorna código de saída `1`).

## Recursos Gerados

- **Curto-circuito lógico (`&&`, `||`):** desvio condicional (`jz`/`jnz`) antes de avaliar o operando direito.
- **Divisão e módulo seguros:** verificação de divisor zero em `int` (`/` e `%`) e `double` (`ucomisd` contra `0.0`), desviando para `.Lfalha_execucao`.
- **Matrizes 2D em row-major:** alocação contígua de `linhas * colunas * tamanhoElemento` bytes; verificação independente de `0 <= linha < linhas` e `0 <= coluna < colunas`; cálculo do índice linear `linha * colunas + coluna`.
- **Escopos em laços:** vetores e matrizes sem inicializador declarados dentro de blocos/laços recebem laço de inicialização por iteração.
- **Entrada segura de strings:** `input()` em `String` aloca 256 bytes via `malloc` e lê com formato limitado `%255s`.
