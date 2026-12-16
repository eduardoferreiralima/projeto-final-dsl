# BhaskaraDSL em Clojure

Reimplementação funcional da BhaskaraDSL (originalmente feita com Lark, em Python): uma linguagem de domínio específico para equações do segundo grau, com parser construído por combinadores, verificador de tipos e interpretador.

## Pré-requisitos

Java 8 ou superior e Clojure CLI (o projeto usa Clojure 1.12.0).

## Executar

Na raiz do projeto:

```powershell
# Executa um exemplo embutido
clojure -M:run

# Lê e executa um arquivo da DSL
clojure -M:run "examples\duas-raizes.bh"

# Executa os testes automatizados
clojure -M:test
```

O comando termina com código 0 em sucesso e 1 em erro de sintaxe, de tipo ou semântico, apresentando linha e coluna.

## Exemplo da linguagem

```text
equacao exemplo {
  a = 1;
  b = -5;
  c = 6;
  calcular delta;
  calcular raizes;
  mostrar resultado;
}
```

Saída: `x1 = 3` e `x2 = 2`.

## Gramática (EBNF)

Notação da primeira fase (Lark), com a extensão desta fase: `valor` aceita `TEXTO`, o que permite demonstrar o erro de tipo. Cada regra corresponde a um combinador em `src/paradigmas/parser.clj`.

```text
start: programa
programa: "equacao" NOME "{" coeficientes comando+ "}"
coeficientes: atribuicao_a atribuicao_b atribuicao_c
atribuicao_a: "a" "=" valor ";"     (idem para b e c)
valor: NUMERO | TEXTO
comando: "calcular" "delta" ";"
       | "calcular" "raizes" ";"
       | "mostrar" alvo ";"
alvo: "delta" | "raizes" | "resultado"
NOME:   [a-zA-Z_][a-zA-Z0-9_]*
NUMERO: -?[0-9]+(\.[0-9]+)?
TEXTO:  "\"" [^"\r\n]* "\""
```

## Organização

- `src/paradigmas/parser.clj`: combinadores (`p-char`, `p-string`, `p-regex`, `p-spaces`, `p-seq`, `p-or`, `p-many`, `p-many1`, `p-optional`, `p-map`), gramática e AST.
- `src/paradigmas/type_checker.clj`: `check`, verificador puro que devolve a lista de erros de tipo e semânticos.
- `src/paradigmas/interpreter.clj`: interpreta a AST e devolve as linhas de saída, sem imprimir.
- `src/paradigmas/core.clj`: compõe as etapas; `rodar` e `-main` são a borda de entrada e saída.
- `test/paradigmas/core_test.clj`: testes dos combinadores, parser, verificador, interpretador e da interface.
- `fase-1/`: primeira fase, com a descrição da DSL e a gramática em `.docx` e a implementação em Python com Lark.
- `examples/`: programas `.bh` (válido, erro de sintaxe, semântico e de tipo) e `demonstrar-ast.clj`, que imprime a AST.

## Contrato

O parser retorna `{:ast ...}` no sucesso ou `{:erro "mensagem" :pos n}` na falha, com `:pos` como índice a partir de zero. O combinador `p-or` usa escolha ordenada: a primeira alternativa bem-sucedida prevalece, por isso, na regra numérica, o decimal vem antes do inteiro. As palavras-chave exigem fronteira de palavra: `calcularraizes;` é erro sintático.

O verificador `check` recebe uma AST e, opcionalmente, um ambiente inicial. Ele valida que os coeficientes são números, que `a` é diferente de zero, que o delta é calculado antes das raízes, que as raízes são reais e que nada é exibido antes de ser calculado.
