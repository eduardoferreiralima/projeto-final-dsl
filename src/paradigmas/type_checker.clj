(ns paradigmas.type-checker)

(defn check
  "Checks semantic constraints of a parsed AST. Returns a vector of errors.
  The state is local immutable data reduced over the command sequence."
  ([ast] (check ast {}))
  ([ast env]
  (let [coeffs (:coeficientes ast)
        type-errors (into [] (keep (fn [k]
                                     (when-not (number? (get coeffs k))
                                       {:tipo :tipo :mensagem (str (name k) " deve ser número")
                                        :pos (get-in ast [:posicoes-coeficientes k] (:pos ast))}))
                                   [:a :b :c]))]
    (if (seq type-errors)
      type-errors
      (let [{:keys [a b c]} coeffs
        delta (- (* b b) (* 4.0 a c))]
    (second
     (reduce
      (fn [[state errors] command]
        (let [{:keys [tipo alvo pos]} command
              error (fn [message] {:tipo :semantico :mensagem message :pos pos})]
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
      [env (if (zero? a)
            [{:tipo :semantico :mensagem "o coeficiente a não pode ser zero" :pos (get-in ast [:posicoes-coeficientes :a] (:pos ast))}]
            [])]
      (:comandos ast))))))))
