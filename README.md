# BhaskaraDSL em Clojure

Reimplementação funcional da BhaskaraDSL originalmente descrita em [DSL E EBNF Atividade.docx](fase-1/DSL%20E%20EBNF%20Atividade.docx) e implementada com [Lark em Python](fase-1/bhaskara_dsl.py). O [enunciado do projeto final](docs/Projeto%20Final%20%E2%80%93%20DSL.pdf) está incluído para consulta.

## Pré-requisitos

- Java 8 ou superior e Clojure CLI instalados; o projeto usa Clojure 1.12.0.
- Para executar a versão inicial, Python com a biblioteca `lark` instalada.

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

## Organização

- `src/paradigmas/parser.clj`: combinadores reutilizáveis (`p-char`, `p-string`, `p-regex`, `p-seq`, `p-or`, `p-many`, `p-many1`, `p-optional`, `p-map`), gramática e geração da AST.
- `src/paradigmas/type_checker.clj`: verificação semântica funcional, incluindo `a != 0`, ordem de cálculo e raízes reais.
- `src/paradigmas/interpreter.clj`: interpreta a AST e retorna as linhas de saída sem imprimir nem alterar estado externo.
- `src/paradigmas/core.clj`: composição das etapas e fronteira de entrada/saída do programa.
- `test/paradigmas/core_test.clj`: testes dos combinadores, parser, verificador semântico e interpretador.
- `examples/duas-raizes.bh`: exemplo executável da DSL.
- `fase-1/`: código Python e documentação da primeira fase.
- `docs/`: enunciado do projeto final.
- `RELATORIO_FINAL_BHASKARADSL.md`: rascunho do relatório acadêmico, com campos a completar.
- `RELATORIO_IMPLEMENTACAO_CLOJURE.md`: histórico de implementação e validação.
- `ROTEIRO_APRESENTACAO_BHASKARADSL.md`: roteiro de apresentação e demonstração.
- `CONTRIBUTING.md`: convenção de commits e orientações de contribuição.

O parser retorna `{:ast ...}` no sucesso ou `{:erro ... :pos ...}` na falha. A posição é um índice começando em zero; o comando principal a apresenta como linha e coluna. O combinador `p-or` usa escolha ordenada: a primeira alternativa bem-sucedida prevalece.

O verificador `check` aceita uma AST e, opcionalmente, um ambiente inicial. Ele valida os tipos numéricos dos coeficientes e as regras de uso de delta e raízes. Pela gramática original, `a = "um";` é rejeitado na análise sintática antes de chegar ao verificador. Para demonstrar um erro de tipo sem alterar essa gramática, pode-se modificar uma AST em memória e chamar `check`:

```clojure
(require '[paradigmas.parser :as p] '[paradigmas.type-checker :as t])
(def ast (:ast (p/parse "equacao e { a = 1; b = 2; c = 1; calcular delta; }")))
(t/check (assoc-in ast [:coeficientes :a] "um") {})
;; [{:tipo :tipo, :mensagem "a deve ser número", :pos 12}]
```

Esse exemplo de erro de tipo atua diretamente sobre a AST; a DSL textual original não contém uma expressão sintaticamente válida que atribua uma string a um coeficiente. Se for necessário demonstrar o erro de tipo a partir de um arquivo da DSL, é preciso combinar com a professora uma extensão da gramática.
