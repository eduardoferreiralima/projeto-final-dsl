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

(defn rodar
  "Executes source, prints outputs or errors, and returns the exit status
  (0 on success, 1 on any error). Input/output lives here, at the edge."
  [source]
  (let [result (executar source)]
    (if (:resultado result)
      (do (doseq [line (get-in result [:resultado :outputs])]
            (println line))
          0)
      (do (doseq [error (or (:erros result) [result])]
            (println (format-error error source)))
          1))))

(defn -main
  [& args]
  (let [source (if-let [path (first args)]
                 (slurp path)
                 exemplo)]
    (System/exit (rodar source))))
