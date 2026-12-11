
# Axiom — Analisador Léxico

![Java](https://img.shields.io/badge/Java-27-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Linux](https://img.shields.io/badge/Linux-FCC624?style=for-the-badge&logo=linux&logoColor=black)
![Git](https://img.shields.io/badge/Git-F05032?style=for-the-badge&logo=git&logoColor=white)
![Status](https://img.shields.io/badge/Status-Em%20desenvolvimento-yellow?style=for-the-badge)

## Sobre o projeto

O projeto Axiom consiste no desenvolvimento de um 
analisador léxico para uma linguagem de programação, 
como atividade acadêmica da disciplina de Compiladores 
do curso de Bacharelado em Ciência da Computação do 
Instituto Federal Catarinense (IFC).

A implementação utiliza conceitos de autômatos finitos 
para realizar o reconhecimento e a classificação dos 
lexemas presentes em um código-fonte, identificando 
tokens válidos e possíveis erros léxicos.

O projeto representa uma evolução do trabalho 
desenvolvido anteriormente na disciplina de 
Linguagens Formais e Autômatos (LFA), ampliando 
suas funcionalidades para o contexto da construção 
de compiladores.

## Objetivos

- Implementar um analisador léxico em Java.
- Aplicar conceitos de linguagens regulares e 
  autômatos finitos.
- Reconhecer e classificar tokens.
- Identificar erros léxicos.
- Implementar mecanismos de recuperação após erros.
- Construir as tabelas necessárias à análise léxica.
- Disponibilizar uma interface interativa para testes.
- Validar o funcionamento por meio de testes automatizados.

## Fundamentação teórica

A análise léxica representa uma das primeiras etapas 
do processo de compilação.

Sua responsabilidade consiste em percorrer o 
código-fonte, agrupando sequências de caracteres 
em unidades significativas denominadas lexemas.

Cada lexema reconhecido é associado a uma categoria 
denominada token.

O processo de reconhecimento pode ser representado 
por autômatos finitos, utilizando estados e transições 
para determinar se uma determinada cadeia pertence 
à linguagem reconhecida.

```mermaid
flowchart TD
    A[Codigo-fonte] --> B[Analisador lexico]
    B --> C[Reconhecimento de lexemas]
    C --> D{Lexema valido?}
    D -->|Sim| E[Classificacao do token]
    D -->|Nao| F[Registro de erro lexico]
    E --> G[Sequencia de tokens]
    F --> H[Recuperacao e continuidade]
    H --> C
```

## Tecnologias utilizadas

| Tecnologia | Finalidade |
|---|---|
| Java 27 | Linguagem de implementação |
| OpenJDK | Compilação e execução |
| IntelliJ IDEA | Ambiente de desenvolvimento |
| GNU Make | Automação da compilação |
| Git | Controle de versionamento |
| GitHub | Hospedagem do código-fonte |
| Arch Linux | Ambiente de desenvolvimento |

## Estrutura do projeto

```text
Compiladores_Cascata/
├── src/
│   ├── AutomatoReconhecedor.java
│   ├── Main.java
│   ├── TipoToken.java
│   └── Token.java
├── exemplos/
├── testes/
├── .gitignore
├── Makefile
└── README.md
```

### Componentes

| Arquivo | Responsabilidade |
|---|---|
| AutomatoReconhecedor.java | Reconhecimento e classificação de lexemas |
| Main.java | Interface interativa do analisador |
| TipoToken.java | Definição das categorias de tokens |
| Token.java | Representação dos tokens reconhecidos |
| Makefile | Automação da compilação e execução |

Os diretórios de exemplos e testes serão utilizados
nas próximas etapas do desenvolvimento.

## Funcionamento

O analisador percorre o código-fonte caractere por 
caractere, identificando padrões e classificando 
as cadeias reconhecidas.

As categorias contempladas incluem:

| Categoria | Exemplos |
|---|---|
| Palavra reservada | int, float, if, while |
| Identificador | valor, contador, numero1 |
| Número inteiro | 10, 25, 100 |
| Número real | 1.5, 3.14 |
| Operador matemático | +, -, *, / |
| Operador de negação | ! |
| Operador diferente | <> |
| Delimitador | (, ), {, }, ; |
| Literal | "Hello World" |
| Erro léxico | @, 1nteiro |
| Fim de arquivo | EOF |

As categorias e os exemplos serão revisados conforme 
a especificação definitiva da linguagem Axiom.

## Instalação e execução

### Pré-requisitos

- Java JDK 27, ambiente utilizado no desenvolvimento;
- Git;
- GNU Make (opcional).

### Clonar o repositório

```bash
git clone https://github.com/GarrardFontanive/Compiladores_Cascata.git

cd Compiladores_Cascata
```

### Compilar

```bash
make
```

### Executar

```bash
make run
```

### Limpar arquivos compilados

```bash
make clean
```

### Executar sem Makefile

```bash
mkdir -p build

javac -encoding UTF-8 -d build src/*.java

java -cp build Main
```

## Exemplos de utilização

### Identificador válido

Entrada:

```java
int inteiro = 10;
```

Saída:

```text
Token: PALAVRA_RESERVADA    | Valor: int
Token: IDENTIFICADOR        | Valor: inteiro
Token: OPERADOR_MATEMATICO  | Valor: =
Token: NUMERO_INTEIRO       | Valor: 10
Token: DELIMITADOR          | Valor: ;
Token: FIM_ARQUIVO          | Valor: EOF
```

### Identificador malformado

Entrada:

```java
int 1nteiro = 10;
```

Saída esperada após a correção:

```text
Token: PALAVRA_RESERVADA    | Valor: int
Token: ERRO                 | Valor: Identificador malformado: 1nteiro
Token: OPERADOR_MATEMATICO  | Valor: =
Token: NUMERO_INTEIRO       | Valor: 10
Token: DELIMITADOR          | Valor: ;
Token: FIM_ARQUIVO          | Valor: EOF
```

O analisador deverá identificar o erro e continuar 
processando os caracteres restantes.

## Autômato de reconhecimento de identificadores

Um identificador deve iniciar com uma letra ou 
sublinhado, podendo ser seguido por letras, 
dígitos ou sublinhados, conforme as regras 
adotadas nesta etapa da implementação.

Expressão regular:

```regex
[A-Za-z_][A-Za-z0-9_]*
```

Representação simplificada do autômato:

```mermaid
stateDiagram-v2
    direction LR

    [*] --> q0
    q0 --> q1: Letra ou _
    q0 --> qErro: Digito
    q1 --> q1: Letra, digito ou _
    q1 --> [*]
```

O estado q1 representa a aceitação de um identificador.

O estado qErro representa a rejeição de uma cadeia 
como identificador.

A representação considera o reconhecimento de 
identificadores isoladamente, não o reconhecimento 
simultâneo de todas as categorias de tokens.

## Casos de teste

| Entrada | Resultado esperado |
|---|---|
| inteiro | Identificador válido |
| inteiro1 | Identificador válido |
| _contador | Identificador válido |
| 1nteiro | Identificador malformado |
| 12sobre10 | Identificador malformado |
| 1_inteiro | Identificador malformado |
| 123 | Número inteiro |
| 3.14 | Número real |
| 1.2abc | Número malformado |
| @ | Caractere inválido |

## Etapas de desenvolvimento

### Infraestrutura

- [x] Criação do repositório independente.
- [x] Configuração do versionamento Git.
- [x] Organização dos arquivos-fonte.
- [x] Configuração do ambiente Java.
- [x] Implementação do Makefile.
- [x] Implementação da interface interativa.

### Analisador léxico

- [x] Reconhecimento básico de palavras reservadas.
- [x] Reconhecimento básico de identificadores.
- [x] Reconhecimento de números inteiros.
- [x] Reconhecimento de números reais.
- [x] Validação de identificadores malformados.
- [ ] Validação de números malformados.
- [ ] Revisão dos operadores compostos.
- [ ] Revisão dos delimitadores.
- [ ] Reconhecimento de comentários.
- [ ] Adequação à gramática da linguagem Axiom.
- [ ] Identificação de linha e coluna.
- [ ] Padronização dos erros léxicos.

### Tabelas

- [ ] Tabela de símbolos.
- [ ] Tabela de códigos.
- [ ] Tabela léxica.

### Validação e documentação

- [ ] Leitura de arquivos de código-fonte.
- [ ] Rastreamento das transições dos autômatos.
- [ ] Implementação de testes automatizados.
- [ ] Desenvolvimento de programas de exemplo.
- [ ] Validação dos requisitos acadêmicos.
- [ ] Documentação final.

## Convenção de commits

O projeto utiliza o padrão Conventional Commits 
para organizar o histórico de desenvolvimento.

| Prefixo | Descrição |
|---|---|
| feat | Implementação de funcionalidades |
| fix | Correção de erros |
| refactor | Reestruturação do código |
| test | Implementação de testes |
| docs | Alterações na documentação |
| chore | Configuração e manutenção |
| build | Alterações no processo de compilação |

Cada commit representa uma etapa identificável 
do desenvolvimento do projeto.

## Projeto de origem

Este projeto utiliza como base os conceitos e a 
implementação desenvolvidos anteriormente na 
disciplina de Linguagens Formais e Autômatos.

Repositório original:

[LFA — Autômato Finito](https://github.com/GarrardFontanive/LFA_AutomatoFinito/tree/master)

Os dois projetos possuem repositórios independentes, 
preservando o histórico acadêmico de cada disciplina.

## Referências

- AHO, Alfred V. et al. Compiladores: princípios, 
  técnicas e ferramentas. 2. ed. Pearson.
- HOPCROFT, John E.; MOTWANI, Rajeev; ULLMAN, 
  Jeffrey D. Introdução à teoria de autômatos, 
  linguagens e computação.
- [Documentação oficial do Java](https://docs.oracle.com/en/java/)
- [Conventional Commits](https://www.conventionalcommits.org/pt-br/)

## Autor

**Carlos Fontanive**

Bacharelado em Ciência da Computação  
Instituto Federal Catarinense — Campus Rio do Sul  
Disciplina de Compiladores — 2026/2

[![GitHub](https://img.shields.io/badge/GitHub-GarrardFontanive-181717?style=for-the-badge&logo=github)](https://github.com/GarrardFontanive)

---

Projeto desenvolvido para fins acadêmicos.
