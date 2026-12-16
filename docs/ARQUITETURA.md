# Arquitetura do Compilador AXIOM

O AXIOM organiza a compilação em estágios bem definidos, separando interfaces de entrada, orquestração, representação intermediária (AST), análise semântica e geração de código nativo x86-64.

## Fluxo de Compilação

```mermaid
flowchart TD
    A["Código-fonte (.ax)"] --> B["AutomatoReconhecedor (Léxico)"]
    B --> C["Lista de Tokens + Transições"]
    C --> D["AnalisadorSintatico (Parser)"]
    D --> E["AST (Programa / Comando / Expressao)"]
    E --> F["AnalisadorSemantico + TabelaSimbolos"]
    F --> G["ProgramaValidado"]
    G --> H["GeradorAssembly (x86-64)"]
    H --> I["Assembly (.s)"]
    I --> J["GCC (Montagem e Ligação)"]
    J --> K["Executável Nativo ELF"]
```

## Componentes em `src/`

| Componente | Responsabilidade |
|---|---|
| [Main.java](../src/Main.java) | Ponto de entrada único; delega para CLI ou terminal interativo |
| [Compilador.java](../src/Compilador.java) | Orquestra análise léxica, sintática, semântica, geração de Assembly e chamada ao GCC |
| [InterfaceCLI.java](../src/InterfaceCLI.java) | Interpretação de argumentos (`--build`, `--asm`, `--tabelas`, `--help`, `-o`) |
| [TerminalInterativo.java](../src/TerminalInterativo.java) | REPL interativo com leitura sem buffer em `FileDescriptor.in` e comandos `:ajuda`, `:arquivo`, `:fim`, `:executar`, etc. |
| [AutomatoReconhecedor.java](../src/AutomatoReconhecedor.java) | Autômato finito determinístico que produz tokens e rastreamento de transições |
| [AnalisadorSintatico.java](../src/AnalisadorSintatico.java) | Parser descendente recursivo com recuperação de erros e construção da AST |
| [AnalisadorSemantico.java](../src/AnalisadorSemantico.java) | Verificação de tipos, escopos, imutabilidade, dimensões e propagação sem cascata |
| [GeradorAssembly.java](../src/GeradorAssembly.java) | Percorre `ProgramaValidado` emitindo Assembly x86-64 (sintaxe Intel, System V ABI) |
| [TabelaSimbolos.java](../src/TabelaSimbolos.java) | Pilha de escopos e registro de variáveis, constantes, vetores e matrizes |
| [Tabelas.java](../src/Tabelas.java) | Formatação das tabelas de símbolos, léxica e de blocos/códigos |
| [Diagnostico.java](../src/Diagnostico.java) | Modelo unificado de erros por categoria com linha, coluna, trecho e destaque |
| [Tipo.java](../src/Tipo.java) | Enumeração dos tipos (`int`, `double`, `String`, `boolean`) e tamanhos em bytes |
| [Token.java](../src/Token.java) / [TipoToken.java](../src/TipoToken.java) | Representação e categorias dos tokens |
| `src/ast/` | Nós imutáveis da AST: [Programa.java](../src/ast/Programa.java), [Comando.java](../src/ast/Comando.java), [Expressao.java](../src/ast/Expressao.java) |
