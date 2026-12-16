# Testes Automatizados

A suíte do AXIOM combina validação léxica, validação de código Assembly/erros e testes de integração com execução nativa via GCC.

## Executando os Testes

```bash
make test
```

Ou apenas os testes de integração:

```bash
make test-integracao
```

## Cobertura Atual

1. **[TesteLexico.java](../testes/TesteLexico.java):**
   - Valida os 10 casos clássicos de reconhecimento léxico (identificadores válidos, identificadores malformados iniciados por dígito, inteiros, reais, números malformados e caractere inválido).
2. **[TesteCompilador.java](../testes/TesteCompilador.java):**
   - Verifica reconhecimento de operadores (`%`, `<>`, `!=`), geração de instruções de laços (`for`, `do-while`), alocação de vetores e matrizes em row-major (`imul rcx, rcx, 3`) e detecção de erros semânticos/dimensionais.
3. **[TesteIntegracao.java](../testes/TesteIntegracao.java):**
   - Compila programas `.ax`, monta e liga com GCC em diretórios temporários isolados, executa os binários nativos com timeout e verifica saída padrão e código de saída:
     - Aritmética, precedência, associatividade, divisão inteira vs. real e conversões.
     - Comparações numéricas, de `String` e `boolean`, escapes e curto-circuito lógico.
     - Laços `for`, `while`, `do-while`, laços aninhados e sombreamento de escopos.
     - Vetores 1D e matrizes 2D (`int`, `double`, `String`, `boolean`), dimensões inferidas, índices calculados e `input()`.
     - Falhas em tempo de execução (índice negativo, índice acima do limite, violação independente de coluna em matriz `2x3`, divisão por zero `int`/`double` e módulo por zero).
     - Recuperação de múltiplos erros sintáticos e semânticos em um mesmo programa.
     - Regressão dos exemplos [matematica.ax](../exemplos/matematica.ax), [ex.ax](../exemplos/ex.ax), [pares.ax](../exemplos/pares.ax) e [matrizes.ax](../exemplos/matrizes.ax).
     - Execução via subprocesso da interface CLI (`--help`, `--asm`, `--build`, `--tabelas`, execução direta e erro) e do terminal interativo (entrada direta com `:fim` + `:executar` e `:arquivo` com `input()`).
