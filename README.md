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

## Gramática (EBNF)

Notação da fase 1 (Lark), com a extensão desta fase (`valor` aceita `TEXTO`). Cada regra corresponde a um combinador em `src/paradigmas/parser.clj`.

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

- `src/paradigmas/parser.clj`: combinadores reutilizáveis (`p-char`, `p-string`, `p-regex`, `p-seq`, `p-or`, `p-many`, `p-many1`, `p-optional`, `p-map`), gramática e geração da AST.
- `src/paradigmas/type_checker.clj`: verificação semântica funcional, incluindo `a != 0`, ordem de cálculo e raízes reais.
- `src/paradigmas/interpreter.clj`: interpreta a AST e retorna as linhas de saída sem imprimir nem alterar estado externo.
- `src/paradigmas/core.clj`: composição das etapas e fronteira de entrada/saída do programa.
- `test/paradigmas/core_test.clj`: testes dos combinadores, parser, verificador semântico e interpretador.
- `examples/duas-raizes.bh`: exemplo executável da DSL.
- `fase-1/`: código Python e documentação da primeira fase.
- `docs/`: enunciado do projeto final, relatório em PDF e `gerar_relatorio.py`, que o produz a partir do Markdown.
- `RELATORIO_FINAL_BHASKARADSL.md`: relatório acadêmico final.
- `RELATORIO_IMPLEMENTACAO_CLOJURE.md`: histórico de implementação e validação.
- `ROTEIRO_APRESENTACAO_BHASKARADSL.md`: roteiro de apresentação e demonstração.
- `ROTEIRO_VIDEO.md`: roteiro cena a cena do vídeo (comandos, falas, tempos e checklist de gravação).
- `ESTUDO_CODIGO.md`: explicação de cada função e perguntas prováveis para a apresentação.
- `preparar-gravacao.ps1`: prepara o terminal e confere testes e exemplos antes de gravar. `demo.ps1`: alternativa que executa a demonstração sozinha.
- `CONTRIBUTING.md`: convenção de commits e orientações de contribuição.

O comando principal termina com código 0 em sucesso e 1 em qualquer erro (sintaxe, tipo ou semântica). Palavras-chave exigem fronteira de palavra: `calcularraizes;` é erro sintático.

O parser retorna `{:ast ...}` no sucesso ou `{:erro ... :pos ...}` na falha. A posição é um índice começando em zero; o comando principal a apresenta como linha e coluna. O combinador `p-or` usa escolha ordenada: a primeira alternativa bem-sucedida prevalece.

O verificador `check` aceita uma AST e, opcionalmente, um ambiente inicial. Ele valida os tipos numéricos dos coeficientes e as regras de uso de delta e raízes. A gramática foi estendida para reconhecer texto entre aspas em coeficientes, permitindo demonstrar um erro de tipo a partir de um arquivo; somente números são valores válidos.

```clojure
clojure -M:run examples\erro-tipo.bh
;; a deve ser número na linha 2, coluna 3
```

A gramática original aceitava apenas números. A extensão preserva seus programas válidos e torna explícita a separação entre erros sintáticos e de tipo. Literais de texto não suportam escapes ou quebras de linha.
