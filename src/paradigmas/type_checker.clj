(ns paradigmas.type-checker)

(defn- type-errors
  "Erros de tipo: cada coeficiente precisa ser número."
  [ast]
  (into [] (keep (fn [k]
                   (when-not (number? (get (:coeficientes ast) k))
                     {:tipo :tipo
                      :mensagem (str (name k) " deve ser número")
                      :pos (get-in ast [:posicoes-coeficientes k] (:pos ast))}))
                 [:a :b :c])))

(defn- check-command
  "Passo do reduce: recebe [estado erros] e um comando, e devolve o novo par."
  [{:keys [a delta]} [state errors] {:keys [tipo alvo pos]}]
  (let [error (fn [message] {:tipo :semantico :mensagem message :pos pos})]
    (case tipo
      :calcular-delta
      (if (zero? a)
        [state errors]
        [(assoc state :delta delta) errors])

      :calcular-raizes
      (cond
        (not (contains? state :delta))
        [state (conj errors (error "calcule o delta antes das raízes"))]

        (neg? delta)
        [state (conj errors (error "a equação não possui raízes reais"))]

        :else
        [(assoc state :raizes true) errors])

      :mostrar
      (cond
        (and (= alvo :delta) (not (contains? state :delta)))
        [state (conj errors (error "o delta ainda não foi calculado"))]

        (and (#{:raizes :resultado} alvo)
             (not (contains? state :raizes)))
        [state (conj errors (error "as raízes ainda não foram calculadas"))]

        :else
        [state errors])

      [state errors])))

(defn check
  "Checks semantic constraints of a parsed AST. Returns a vector of errors.
  The state is local immutable data reduced over the command sequence."
  ([ast] (check ast {}))
  ([ast env]
   (let [errors (type-errors ast)]
     (if (seq errors)
       errors
       (let [{:keys [a b c]} (:coeficientes ast)
             values {:a a :delta (- (* b b) (* 4.0 a c))}
             initial-errors (if (zero? a)
                              [{:tipo :semantico
                                :mensagem "o coeficiente a não pode ser zero"
                                :pos (get-in ast [:posicoes-coeficientes :a] (:pos ast))}]
                              [])]
         (second (reduce (partial check-command values)
                         [env initial-errors]
                         (:comandos ast))))))))
