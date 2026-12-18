<p align="center">
  <img src="axiom_logo.png" alt="Logo do AXIOM Compiler" width="220">
</p>

<h1 align="center">AXIOM Compiler</h1>

<p align="center"><em>From source to machine.</em></p>

<p align="center">
  <a href="https://github.com/GarrardFontanive/Compiladores_Axiom">
    <img src="https://img.shields.io/badge/Projeto-AXIOM-00E5FF?style=for-the-badge" alt="Projeto AXIOM">
  </a>
</p>

![Java](https://img.shields.io/badge/Java-27-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![x86-64](https://img.shields.io/badge/Target-x86--64-0078D4?style=for-the-badge)
![Linux](https://img.shields.io/badge/Linux-FCC624?style=for-the-badge&logo=linux&logoColor=black)
![GCC](https://img.shields.io/badge/GCC-Linker-A42E2B?style=for-the-badge&logo=gnu&logoColor=white)
![Git](https://img.shields.io/badge/Git-F05032?style=for-the-badge&logo=git&logoColor=white)

## Sobre o projeto

O **AXIOM Compiler** (anteriormente chamado *Cascata*) é um compilador funcional implementado em Java para uma linguagem de programação própria (extensão `.ax`), desenvolvido como trabalho acadêmico da disciplina de **Compiladores** do curso de Bacharelado em Ciência da Computação do **Instituto Federal Catarinense (IFC) — Campus Rio do Sul**.

O projeto evolui o analisador desenvolvido originalmente na disciplina de **Linguagens Formais e Autômatos (LFA)**, cobrindo todas as etapas de compilação: análise léxica baseada em autômatos finitos determinísticos, análise sintática descendente recursiva com construção de Árvore Sintática Abstrata (AST), análise semântica com tabela de símbolos e geração de código Assembly **x86-64** montado e ligado nativamente no Linux via **GCC**.

## Objetivos acadêmicos

- Aplicar conceitos de linguagens regulares e autômatos finitos determinísticos na análise léxica, com rastreamento real de transições.
- Formalizar a gramática livre de contexto da linguagem AXIOM (EBNF) e construir uma AST estruturada.
- Implementar análise semântica com tabela de símbolos, controle de escopos, verificação de tipos e recuperação de erros sem cascata.
- Gerar código Assembly x86-64 compatível com a System V AMD64 ABI para execução nativa via GCC.
- Disponibilizar interface CLI e terminal interativo para escrita, inspeção de tabelas e execução de programas `.ax`.
- Validar comportamento léxico, semântico e de execução nativa por meio de testes automatizados.

## Fundamentação teórica

```mermaid
flowchart TD
    A["Código-fonte (.ax)"] --> B["Analisador Léxico (AFD)"]
    B --> C["Tokens + Transições"]
    C --> D["Analisador Sintático (GLC)"]
    D --> E["AST"]
    E --> F["Analisador Semântico + Tabela de Símbolos"]
    F --> G["AST Validada"]
    G --> H["Gerador Assembly x86-64"]
    H --> I["GCC (Montagem e Ligação)"]
    I --> J["Executável Nativo"]
```

A relação formal entre os autômatos finitos, gramática em EBNF, análise semântica e geração de código está detalhada em:

- [docs/GRAMATICA.md](docs/GRAMATICA.md)
- [docs/ARQUITETURA.md](docs/ARQUITETURA.md)
- [docs/ANALISE_LEXICA.md](docs/ANALISE_LEXICA.md)
- [docs/ANALISE_SINTATICA.md](docs/ANALISE_SINTATICA.md)
- [docs/ANALISE_SEMANTICA.md](docs/ANALISE_SEMANTICA.md)
- [docs/GERACAO_CODIGO.md](docs/GERACAO_CODIGO.md)
- [docs/TESTES.md](docs/TESTES.md)

## Requisitos e tecnologias

| Tecnologia | Finalidade |
|---|---|
| Java JDK 27 (OpenJDK) | Linguagem de implementação do compilador |
| GCC | Montagem e ligação do Assembly x86-64 |
| GNU Make | Automação de compilação e execução dos testes |
| Linux (x86-64) | Ambiente alvo de execução nativa |
| IntelliJ IDEA / Bash | Desenvolvimento e execução interativa / CLI |
| Git e GitHub | Controle de versionamento |

## Estrutura do projeto

```text
Axiom-Java/
├── axiom                       # Script portátil de inicialização (CLI e interativo)
├── Makefile                    # Alvos all, run, test, test-integracao e clean
├── README.md
├── axiom_logo.png              # Identidade visual do AXIOM (fundo transparente)
├── docs/                       # Documentação técnica e gramática EBNF
├── exemplos/
│   ├── ex.ax                   # Cálculo de média com input() e condicional
│   ├── matematica.ax           # Referência: constantes, vetores, for, do-while e módulo
│   ├── pares.ax                # Verificação de paridade no intervalo [a, b)
│   ├── matrizes.ax             # Matrizes 2D, constantes e laços aninhados
│   └── erros.ax                # Casos de erros léxicos e recuperação
├── src/
│   ├── Main.java               # Ponto de entrada mínimo (CLI ou Terminal Interativo)
│   ├── Compilador.java         # Orquestração do pipeline e integração com GCC
│   ├── InterfaceCLI.java       # Interface de linha de comando
│   ├── TerminalInterativo.java # Terminal interativo (REPL)
│   ├── AutomatoReconhecedor.java
│   ├── AnalisadorSintatico.java
│   ├── AnalisadorSemantico.java
│   ├── GeradorAssembly.java
│   ├── TabelaSimbolos.java
│   ├── Tabelas.java
│   ├── Diagnostico.java
│   ├── Tipo.java
│   ├── TipoToken.java
│   ├── Token.java
│   └── ast/
│       ├── Programa.java
│       ├── Comando.java
│       └── Expressao.java
└── testes/
    ├── TesteLexico.java
    ├── TesteCompilador.java
    └── TesteIntegracao.java
```

## Instalação, compilação e execução

### Clonar o repositório

```bash
git clone git@github.com:GarrardFontanive/Compiladores_Axiom.git
cd Compiladores_Axiom
```

### Compilar e testar via Makefile

```bash
make          # Compila classes fonte e testes em build/
make run      # Inicia o terminal interativo
make test     # Executa TesteLexico, TesteCompilador e TesteIntegracao
make clean    # Remove build/, saida.s e programa
```

### Script portátil `./axiom`

O script `./axiom` localiza o diretório do projeto automaticamente, recompila as classes Java quando necessário e preserva o diretório de trabalho atual:

```bash
./axiom                               # Inicia o terminal interativo
./axiom exemplos/matematica.ax        # Valida, compila e executa diretamente
./axiom --build exemplos/matematica.ax -o meu_binario
./axiom --asm exemplos/matematica.ax  # Gera saida.s e imprime Assembly
./axiom --tabelas exemplos/matematica.ax
./axiom --help
```

## Terminal interativo

Executando `make run`, `./axiom` ou `java -cp build src.Main` pelo IntelliJ IDEA:

```text
========================================
             AXIOM COMPILER
          From source to machine.
========================================

Digite :ajuda para consultar os comandos.

axiom >
```

Comandos disponíveis:

| Comando | Ação |
|---|---|
| `<linhas> + :fim` | Digita código diretamente e executa análise e diagnóstico |
| `:bloco` | Lê múltiplas linhas até `:fim` e exibe análise e tabelas |
| `:arquivo <caminho>` | Carrega e analisa um arquivo `.ax` |
| `:codigo` | Exibe o código atualmente armazenado no buffer |
| `:analisar` | Reexecuta a análise do código atual |
| `:tokens` | Lista todos os tokens reconhecidos |
| `:automato` | Exibe o rastreamento de transições do AFD |
| `:tabelas` | Exibe Tabela de Símbolos, Tabela Léxica e Tabela de Códigos |
| `:simbolos` | Exibe apenas a Tabela de Símbolos |
| `:blocos` | Exibe apenas a Tabela de Códigos/Blocos |
| `:asm` | Gera `saida.s` e imprime o Assembly x86-64 |
| `:compilar` | Gera o executável nativo `programa` via GCC |
| `:executar` | Compila e executa o programa (compartilhando stdin/stdout) |
| `:limpar` | Limpa o buffer e o estado de análise |
| `:ajuda` | Exibe a lista completa de comandos |
| `:sair` / `sair` | Encerra o terminal interativo |

## Visão geral da linguagem AXIOM

### Tipos, constantes e conversões

- **Tipos primitivos:** `int`, `double`, `String`, `boolean`.
- **Constantes:** `const int MAX = 100;`, `const double PI = 3.141592;` (imutáveis, inclusive em vetores e matrizes constantes).
- **Conversões:** conversão implícita `int` → `double` em atribuições, expressões mistas e comparações; conversões explícitas `int(expr)` (truncamento) e `double(expr)`.
- **Divisão inteira vs. real:** `5 / 2` resulta em `2` (mesmo quando atribuído a `double`, produzindo `2.0`); para divisão real utiliza-se `double(a) / b` ou literal real (`2.0`).

### Operadores e precedência

- **Aritméticos:** `+`, `-`, `*`, `/`, `%` (`%` exige operandos `int`; `/` e `%` verificam divisão por zero em tempo de execução para `int` e `double`).
- **Relacionais:** `<`, `<=`, `>`, `>=`, `==`, `!=`, `<>` (`==`, `!=` e `<>` também aceitam `String` e `boolean`).
- **Lógicos:** `&&`, `||` (com avaliação em curto-circuito) e `!`.
- **Unários:** `-`, `!`.

### Entrada, saída e controle de fluxo

- **E/S:** `input(variavel);` (escalar, `vetor[i]` ou `matriz[i][j]`) e `print(expr1, expr2, ...);`.
- **Condicional:** `if (cond) { ... } else { ... }`.
- **Repetições:** `while (cond) { ... }`, `do { ... } while (cond);` e `for (init; cond; passo) { ... }` (com escopo próprio para a variável declarada no cabeçalho).

### Vetores e matrizes bidimensionais

- **Vetores 1D:** `int[5] numeros;`, `double[] valores = [1.5, 2.5, 4.0];`.
- **Matrizes 2D (row-major):** `int[2][3] m;`, `double[][] m = [[1.5, 2.0], [3.0, 4.5]];`.
- **Verificações:** dimensões positivas, rejeição de matrizes irregulares, índices obrigatoriamente `int` e verificação independente dos limites em tempo de execução (`0 <= linha < linhas` e `0 <= coluna < colunas`).

## Diagnósticos e tabelas

- Diagnósticos categorizados (`[ERRO LÉXICO]`, `[ERRO SINTÁTICO]`, `[ERRO SEMÂNTICO]`, `[ERRO DE GERAÇÃO DE CÓDIGO]`, `[ERRO DE MONTAGEM/LIGAÇÃO]`) com linha, coluna, trecho de código, marcador `^` sobre o lexema e sugestão quando aplicável.
- Recuperação de múltiplos erros sem geração de executável inválido.
- Tabelas acadêmicas sincronizadas com a análise semântica (`Tabelas` + `TabelaSimbolos`).

## Limitações conhecidas

- A linguagem suporta um bloco principal implícito (`AutoMain`), sem definição de sub-rotinas/funções declaradas pelo usuário.
- Estruturas indexadas suportam até duas dimensões (vetores 1D e matrizes 2D).
- A leitura de `String` via `input()` utiliza `scanf("%255s")` com buffer de 256 bytes, lendo uma palavra delimitada por espaços e limitada a 255 caracteres.
- O compilador é direcionado à arquitetura Linux x86-64 com GCC instalado.

## Convenção de commits

O projeto utiliza o padrão **Conventional Commits** em português (`feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `build:`, `chore:`).

## Projeto de origem

Baseado nos estudos iniciais desenvolvidos na disciplina de Linguagens Formais e Autômatos:
[LFA — Autômato Finito](https://github.com/GarrardFontanive/LFA_AutomatoFinito/tree/master).

## Referências

- AHO, Alfred V. et al. *Compiladores: princípios, técnicas e ferramentas*. 2. ed. Pearson.
- HOPCROFT, John E.; MOTWANI, Rajeev; ULLMAN, Jeffrey D. *Introdução à teoria de autômatos, linguagens e computação*.
- [Documentação oficial do Java](https://docs.oracle.com/en/java/)
- [Conventional Commits](https://www.conventionalcommits.org/pt-br/)

## Autor

**Carlos Fontanive**  
Bacharelado em Ciência da Computação — Instituto Federal Catarinense (IFC), Campus Rio do Sul  
Disciplina de Compiladores — 2026/2  

[![GitHub](https://img.shields.io/badge/GitHub-GarrardFontanive-181717?style=for-the-badge&logo=github)](https://github.com/GarrardFontanive)
