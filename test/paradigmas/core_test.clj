(ns paradigmas.core-test
  (:require [clojure.test :refer [deftest is]]
            [paradigmas.core :as core]
            [paradigmas.interpreter :as interpreter]
            [paradigmas.parser :as parser]
            [paradigmas.type-checker :as type-checker]))

(deftest palavras-chave-exigem-fronteira
  (is (:erro (parser/parse "equacaoexemplo { a = 1; b = 2; c = 1; calcular delta; }")))
  (is (:erro (parser/parse "equacao e { a = 1; b = 2; c = 1; calcularraizes; }")))
  (is (:erro (parser/parse "equacao e { a = 1; b = 2; c = 1; mostrar deltax; }")))
  (is (:ast (parser/parse "equacao e{a=1;b=2;c=1;calcular delta;}"))))

(deftest relatorio-devolve-status-e-posicao-de-erro
  (let [ok (core/relatorio core/exemplo)
        sintaxe (core/relatorio "equacao e {\n  a = 1\n  b = 2; c = 1; calcular delta; }")
        semantico (core/relatorio "equacao e { a = 1; b = 2; c = 1; calcular raizes; }")
        sem-raizes (core/relatorio "equacao e { a = 1; b = 0; c = 1; calcular delta; calcular raizes; }")]
    (is (= {:status 0 :linhas ["x1 = 3" "x2 = 2"]} ok))
    (is (= 1 (:status sintaxe)))
    (is (= ["esperava \";\" na linha 3, coluna 3"] (:linhas sintaxe)))
    (is (= 1 (:status semantico)))
    (is (= ["calcule o delta antes das raízes na linha 1, coluna 34"] (:linhas semantico)))
    (is (= 1 (:status sem-raizes)))
    (is (= "a equação não possui raízes reais na linha 1, coluna 50"
           (first (:linhas sem-raizes))))))

(deftest rodar-imprime-e-devolve-status
  (is (= "x1 = 3\nx2 = 2\n"
         (clojure.string/replace (with-out-str (core/rodar core/exemplo)) "\r\n" "\n")))
  (is (= 0 (binding [*out* (java.io.StringWriter.)] (core/rodar core/exemplo))))
  (is (= 1 (binding [*out* (java.io.StringWriter.)] (core/rodar "equacao e {")))))

(deftest combinadores-basicos
  (let [state {:source "abc" :pos 0}]
    (is (= {:ok true :value \a :pos 1}
           ((parser/p-char \a) state)))
    (is (= {:ok true :value "ab" :pos 2}
           ((parser/p-string "ab") state)))
    (is (= {:ok true :value ["ab" \c] :pos 3}
           ((parser/p-seq (parser/p-string "ab") (parser/p-char \c)) state)))
    (is (= {:ok true :value "ab" :pos 2}
           ((parser/p-or (parser/p-string "ab") (parser/p-string "abc")) state)))
    (is (= {:ok true :value ["a" "b" "c"] :pos 3}
           ((parser/p-many (parser/p-regex #"[a-z]" "letra")) state)))))

(deftest parser-produz-ast-e-reporta-posicao
  (let [parsed (parser/parse core/exemplo)]
    (is (= :programa (get-in parsed [:ast :tipo])))
    (is (= "exemplo" (get-in parsed [:ast :nome])))
    (is (= {:a 1.0 :b -5.0 :c 6.0}
           (get-in parsed [:ast :coeficientes])))
    (is (= 3 (count (get-in parsed [:ast :comandos])))))
  (let [error (parser/parse "equacao x { a = 1; b = 2; c = 3; calcular delta;")]
    (is (string? (:erro error)))
    (is (number? (:pos error)))))

(deftest verificador-de-tipos-detecta-ordem-e-casos-invalidos
  (let [valid-ast (:ast (parser/parse core/exemplo))
        invalid-source "equacao ruim { a = 0; b = 2; c = 1; calcular delta; calcular raizes; mostrar delta; }"
        invalid-ast (:ast (parser/parse invalid-source))
        errors (type-checker/check invalid-ast)]
    (is (empty? (type-checker/check valid-ast)))
    (is (= 3 (count errors)))
    (is (every? #(= :semantico (:tipo %)) errors))
    (is (every? number? (map :pos errors)))))

(deftest interpretador-devolve-saidas-sem-imprimir
  (let [ast (:ast (parser/parse core/exemplo))
        result (interpreter/interpret ast)]
    (is (= ["x1 = 3" "x2 = 2"] (:outputs result))))
  (is (= ["Delta = 0" "x1 = -1" "x2 = -1"]
         (get-in (core/executar
                  "equacao dupla { a = 1; b = 2; c = 1; calcular delta; mostrar delta; calcular raizes; mostrar raizes; }")
                 [:resultado :outputs]))))

(deftest erros-e-casos-de-borda
  (let [programa (fn [a b c comandos]
                   (str "equacao teste { a = " a "; b = " b "; c = " c "; " comandos " }"))]
    (doseq [fonte [(programa 0 2 1 "mostrar delta;")
                   (programa 1 2 1 "calcular raizes;")
                   (programa 1 0 1 "calcular delta; calcular raizes;")
                   (programa 1 2 1 "mostrar delta;")
                   (programa 1 2 1 "mostrar resultado;")]]
      (is (seq (:erros (core/executar fonte)))))
    (is (= ["x1 = 3" "x2 = 2"]
           (get-in (core/executar (str "  " core/exemplo "  ")) [:resultado :outputs])))
    (is (:erro (parser/parse (str core/exemplo " lixo"))))
    (is (:erro (parser/parse (programa 1 2 1 "calcular delta"))))
    (is (:erro (parser/parse (programa 1 2 1 "")))))
  (is (false? (:ok ((parser/p-many (parser/p-optional (parser/p-char \a)))
                    {:source "" :pos 0}))))
  (is (= 1 (:pos ((parser/p-or (parser/p-string "a") (parser/p-string "ab"))
                  {:source "ab" :pos 0})))))

(deftest combinadores-adicionais
  (let [s {:source "abc" :pos 0}]
    (is (= "AB" (:value ((parser/p-map clojure.string/upper-case (parser/p-string "ab")) s))))
    (is (nil? (:value ((parser/p-optional (parser/p-char \z)) s))))
    (is (= \a (:value ((parser/p-optional (parser/p-char \a)) s))))
    (is (= [\a] (:value ((parser/p-many1 (parser/p-char \a)) s))))
    (is (false? (:ok ((parser/p-many1 (parser/p-char \z)) s))))
    (is (= 2 (:pos ((parser/p-spaces) {:source "  a" :pos 0}))))))

(deftest verifica-tipo-da-ast-e-posicao
  (let [source "equacao t {\n  a = 0; b = 2; c = 1; calcular delta; }"
        ast (:ast (parser/parse source))
        erro (first (type-checker/check ast))
        erro-tipo (first (type-checker/check (assoc-in ast [:coeficientes :a] "um") {}))]
    (is (= (.indexOf source "a =") (:pos erro)))
    (is (= :tipo (:tipo erro-tipo)))
    (is (= "a deve ser número" (:mensagem erro-tipo)))
    (let [input "equacao t { a = \"um\"; b = 2; c = 1; calcular delta; }"
          result (core/executar input)]
      (is (= "um" (get-in result [:ast :coeficientes :a])))
      (is (= :tipo (get-in result [:erros 0 :tipo])))
      (is (= (.indexOf input "a =") (get-in result [:erros 0 :pos])))
      (is (nil? (:resultado result))))))

(deftest texto-malformado-e-erro-sintatico
  (is (:erro (parser/parse "equacao t { a = \"um; b = 2; c = 1; calcular delta; }"))))

(deftest exemplo-coeficiente-decimal
  (let [result (core/executar "equacao decimal { a = 0.5; b = -3; c = 1; calcular delta; calcular raizes; mostrar resultado; }")
        [x1 x2] (get-in result [:resultado :raizes])]
    (is (number? x1))
    (is (< (Math/abs (- x1 5.645751311064591)) 1.0e-10))
    (is (< (Math/abs (- x2 0.3542486889354093)) 1.0e-10))))

(deftest ordem-da-regra-numerica
  (let [decimal @#'paradigmas.parser/p-decimal
        inteiro @#'paradigmas.parser/p-integer
        state {:source "0.5" :pos 0}]
    (is (= "0.5" (:value ((parser/p-or decimal inteiro) state))))
    (is (= "0" (:value ((parser/p-or inteiro decimal) state))))
    (is (= 3 (:pos ((parser/p-or decimal inteiro) state))))
    (is (= 1 (:pos ((parser/p-or inteiro decimal) state))))))

(deftest exemplos-do-documento-de-tipos
  (let [programa (fn [a b comandos]
                   (str "equacao caso { a = " a "; b = " b "; c = 6; " comandos " }"))]
    (is (empty? (:erros (core/executar (programa 1 -5 "calcular delta;")))))
    (is (= :semantico (get-in (core/executar (programa 0 -5 "calcular delta;")) [:erros 0 :tipo])))
    (is (= :semantico (get-in (core/executar (programa 1 -5 "calcular raizes;")) [:erros 0 :tipo])))
    (is (= :tipo (get-in (core/executar (programa "\"um\"" -5 "calcular delta;")) [:erros 0 :tipo])))
    (is (= :semantico (get-in (core/executar (programa 1 -5 "mostrar resultado;")) [:erros 0 :tipo])))))
