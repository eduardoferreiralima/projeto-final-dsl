(require '[clojure.pprint :refer [pprint]]
         '[paradigmas.parser :as parser]
         '[paradigmas.type-checker :as checker])

(let [source (slurp "examples/duas-raizes.bh")
      ast (:ast (parser/parse source))]
  (println "AST produzida para examples/duas-raizes.bh:")
  (pprint ast)
  (println "\nErro de tipo em AST modificada em memória:")
  (pprint (checker/check (assoc-in ast [:coeficientes :a] "um") {})))
