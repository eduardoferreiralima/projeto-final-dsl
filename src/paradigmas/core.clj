(ns paradigmas.core
  (:require [paradigmas.interpreter :as interpreter]
            [paradigmas.parser :as parser]
            [paradigmas.type-checker :as type-checker]))

(def exemplo
  "equacao exemplo {\n  a = 1;\n  b = -5;\n  c = 6;\n  calcular delta;\n  calcular raizes;\n  mostrar resultado;\n}")

(defn executar
  "Parses, checks and interprets DSL source, returning data instead of
  printing. Syntax and semantic errors are returned as maps."
  [source]
  (let [parsed (parser/parse source)]
    (if-let [ast (:ast parsed)]
      (let [errors (type-checker/check ast)]
        (if (seq errors)
          {:erros errors :ast ast}
          {:ast ast :resultado (interpreter/interpret ast)}))
      parsed)))

(defn- format-error [{:keys [erro mensagem pos]} source]
  (let [position (or pos 0)
        prefix (subs source 0 (min position (count source)))
        line (inc (count (filter #{\newline} prefix)))
        last-newline (.lastIndexOf ^String prefix "\n")
        column (- position last-newline)]
    (str (or erro mensagem "erro") " na linha " line ", coluna " column)))

(defn relatorio
  "Pure function: turns the source into {:status n :linhas [...]}, where
  status is 0 on success and 1 on any error."
  [source]
  (let [result (executar source)]
    (if (:resultado result)
      {:status 0 :linhas (get-in result [:resultado :outputs])}
      {:status 1 :linhas (mapv #(format-error % source)
                               (or (:erros result) [result]))})))

(defn rodar
  "Prints the report lines and returns the exit status. Input/output lives
  here, at the edge."
  [source]
  (let [{:keys [status linhas]} (relatorio source)]
    (run! println linhas)
    status))

(defn -main
  [& args]
  (let [source (if-let [path (first args)]
                 (slurp path)
                 exemplo)]
    (System/exit (rodar source))))
