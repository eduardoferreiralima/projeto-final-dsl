(ns paradigmas.parser
  "Parser combinators and the BhaskaraDSL grammar. Parsers receive a source
  string and a position, and return a value/position pair or an error map.")

(defn- success [value pos]
  {:ok true :value value :pos pos})

(defn- failure [message pos]
  {:ok false :erro message :pos pos})

(defn p-char
  "Parses one exact character."
  [expected]
  (fn [{:keys [source pos]}]
    (if (and (< pos (count source)) (= expected (.charAt ^String source pos)))
      (success expected (inc pos))
      (failure (str "esperava " (pr-str expected)) pos))))

(defn p-string
  "Parses an exact string."
  [expected]
  (fn [{:keys [source pos]}]
    (if (and (<= (+ pos (count expected)) (count source))
             (.startsWith ^String source ^String expected pos))
      (success expected (+ pos (count expected)))
      (failure (str "esperava " (pr-str expected)) pos))))

(defn p-regex
  "Parses a regular expression anchored at the current position."
  [pattern description]
  (fn [{:keys [source pos]}]
    (let [matcher (re-matcher pattern source)]
      (.region matcher pos (count source))
      (if (.lookingAt matcher)
        (let [text (.group matcher)]
          (success text (+ pos (count text))))
        (failure (str "esperava " description) pos)))))

(defn p-spaces
  "Parses zero or more whitespace characters."
  []
  (fn [state]
    ((fn advance [pos]
      (if (and (< pos (count (:source state)))
               (Character/isWhitespace (.charAt ^String (:source state) pos)))
        (recur (inc pos))
        (success nil pos))) (:pos state))))

(defn p-seq
  "Runs parsers in order and returns their values as a vector."
  [& parsers]
  (fn [state]
    ((fn advance [remaining pos values]
      (if-let [parser (first remaining)]
        (let [result (parser (assoc state :pos pos))]
          (if (:ok result)
            (recur (next remaining) (:pos result) (conj values (:value result)))
            result))
        (success values pos))) parsers (:pos state) [])))

(defn p-or
  "Ordered choice: returns the first successful parser, trying each at the
  same input position. If all fail, it reports the failure furthest in input."
  [& parsers]
  (fn [state]
    (let [results (map #(% state) parsers)
          successes (filter :ok results)]
      (or (first successes)
          (when (seq results)
            (apply max-key :pos results))
          (failure "nenhuma alternativa disponível" (:pos state))))))

(defn p-map
  "Transforms the value produced by a parser without changing its position."
  [f parser]
  (fn [state]
    (let [result (parser state)]
      (if (:ok result)
        (assoc result :value (f (:value result)))
        result))))

(defn p-many
  "Parses zero or more occurrences. Rejects parsers that succeed without
  consuming input, preventing accidental infinite loops."
  [parser]
  (fn [state]
    ((fn advance [pos values]
      (let [result (parser (assoc state :pos pos))]
        (cond
          (not (:ok result))
          (if (> (:pos result) pos)
            result
            (success values pos))

          (= (:pos result) pos)
          (failure "p-many recebeu um parser que não consome entrada" pos)

          :else
          (recur (:pos result) (conj values (:value result)))))) (:pos state) [])))

(defn p-many1 [parser]
  (p-map (fn [[first-value remaining]] (into [first-value] remaining))
         (p-seq parser (p-many parser))))

(defn p-optional [parser]
  (p-or parser (fn [state] (success nil (:pos state)))))

(defn- p-lexeme [parser]
  (p-map second (p-seq (p-spaces) parser (p-spaces))))

(defn- token
  "Palavras-chave exigem fronteira de palavra (como no Lark); símbolos não."
  [text]
  (p-lexeme
   (if (Character/isLetter (.charAt ^String text 0))
     (p-regex (re-pattern (str (java.util.regex.Pattern/quote text) "(?![a-zA-Z0-9_])"))
              (pr-str text))
     (p-string text))))

(defn- located [parser f]
  (fn [state]
    (let [start (:pos state)
          result (parser state)]
      (if (:ok result)
        (assoc result :value (f (:value result) start))
        result))))

(def ^:private p-name
  (p-lexeme (p-regex #"[a-zA-Z_][a-zA-Z0-9_]*" "identificador")))

;; Um inteiro é prefixo de um decimal; a alternativa mais longa vem primeiro.
(def ^:private p-decimal (p-regex #"-?[0-9]+\.[0-9]+" "número decimal"))
(def ^:private p-integer (p-regex #"-?[0-9]+" "número inteiro"))
(def ^:private p-number
  (p-map (fn [value] (Double/parseDouble value))
         (p-lexeme (p-or p-decimal p-integer))))

;; Texto é reconhecido sintaticamente para que o verificador apresente
;; erros de tipo; coeficientes válidos continuam sendo exclusivamente números.
(def ^:private p-text
  (p-map #(subs % 1 (dec (count %)))
         (p-lexeme (p-regex #"\"[^\"\r\n]*\"" "texto entre aspas"))))

(def ^:private p-value (p-or p-number p-text))

(defn- assignment [coefficient]
  (located (p-map (fn [[_ _ value _]] [coefficient value])
                  (p-seq (token (name coefficient)) (token "=") p-value (token ";")))
           (fn [[key value] pos] {:chave key :valor value :pos pos})))

(def ^:private p-coefficients
  (p-map (fn [assignments] {:valores (into {} (map (juxt :chave :valor) assignments))
                            :posicoes (into {} (map (juxt :chave :pos) assignments))})
         (p-seq (assignment :a) (assignment :b) (assignment :c))))

(def ^:private p-command
  (let [calc-delta (located
                    (p-map (fn [_] {:tipo :calcular-delta})
                           (p-seq (token "calcular") (token "delta") (token ";")))
                    (fn [value pos] (assoc value :pos pos)))
        calc-roots (located
                    (p-map (fn [_] {:tipo :calcular-raizes})
                           (p-seq (token "calcular") (token "raizes") (token ";")))
                    (fn [value pos] (assoc value :pos pos)))
        target (p-or (p-map (fn [_] :delta) (token "delta"))
                     (p-map (fn [_] :raizes) (token "raizes"))
                     (p-map (fn [_] :resultado) (token "resultado")))
        show (located
              (p-map (fn [[_ value _]] {:tipo :mostrar :alvo value})
                     (p-seq (token "mostrar") target (token ";")))
              (fn [value pos] (assoc value :pos pos)))]
    (p-or calc-delta calc-roots show)))

(def ^:private p-program
  (located
   (p-map (fn [[_ name _ coefficients commands _]]
            {:tipo :programa
             :nome name
             :coeficientes (:valores coefficients)
             :posicoes-coeficientes (:posicoes coefficients)
             :comandos commands})
          (p-seq (token "equacao")
                 p-name
                 (token "{")
                 p-coefficients
                 (p-many1 p-command)
                 (token "}")))
   (fn [value pos] (assoc value :pos pos))))

(defn parse
  "Parses a complete BhaskaraDSL source. Returns {:ast ...} or
  {:erro message :pos zero-based-position}."
  [source]
  (let [state {:source source :pos 0}
        leading ((p-spaces) state)
        result (p-program (assoc state :pos (:pos leading)))]
    (if-not (:ok result)
      (select-keys result [:erro :pos])
      (let [trailing ((p-spaces) (assoc state :pos (:pos result)))
            end-pos (:pos trailing)]
        (if (= end-pos (count source))
          {:ast (:value result)}
          {:erro "conteúdo inesperado após o fim do programa" :pos end-pos})))))

