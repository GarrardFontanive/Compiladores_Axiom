# Análise Semântica e Tabela de Símbolos

A análise semântica é conduzida por [AnalisadorSemantico.java](../src/AnalisadorSemantico.java) em conjunto com [TabelaSimbolos.java](../src/TabelaSimbolos.java), produzindo um `ProgramaValidado` imutável.

## Regras Verificadas

1. **Escopos e declarações:**
   - Escopos aninhados em blocos `{ ... }` e cabeçalhos de `for (...)`.
   - Rejeição de declarações duplicadas no mesmo escopo e de uso de identificadores não declarados.
2. **Constantes (`const`):**
   - Exigência de inicializador na declaração.
   - Rejeição de reatribuição e de `input()` em escalares, vetores ou matrizes constantes.
3. **Sistema de tipos e conversões:**
   - Tipos suportados: `int`, `double`, `String`, `boolean`.
   - Conversão implícita permitida apenas de `int` para `double`.
   - Divisão entre dois operandos `int` permanece inteira (truncada), convertendo para `double` apenas se atribuída a `double` ou se um dos operandos for convertido via `double(...)`.
   - Conversões explícitas suportadas: `int(expr)` e `double(expr)`.
   - Operador `%` restrito a operandos `int`.
   - Operadores lógicos (`&&`, `||`, `!`) restritos a `boolean`.
   - Comparações `<`, `<=`, `>`, `>=` restritas a numéricos; `==`, `!=`, `<>` aceitam numéricos, `String` ou `boolean`.
   - Condições de `if`, `while`, `do-while` e `for` aceitam `boolean` ou `int`.
4. **Vetores e matrizes 2D:**
   - Dimensões positivas e verificação contra overflow de 32 bits no total de bytes.
   - Verificação da quantidade de elementos/linhas/colunas na inicialização e rejeição de matrizes irregulares ou vazias.
   - Índices obrigatoriamente do tipo `int`, na exata aridade da variável (`0`, `1` ou `2` índices).

## Prevenção de Erros em Cascata

Mesmo quando um inicializador falha na validação de tipo, o símbolo declarado é inserido na tabela de símbolos do escopo corrente; e expressões com erro retornam tipo sentinela `null`, suprimindo diagnósticos secundários redundantes na mesma expressão.
