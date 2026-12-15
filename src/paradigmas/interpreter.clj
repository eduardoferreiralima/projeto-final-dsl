(ns paradigmas.interpreter)

(declare format-number root-lines)

(defn interpret
  "Interprets a semantically valid AST and returns output strings. It does
  not print or mutate external state."
  [ast]
  (let [{:keys [a b c]} (:coeficientes ast)]
    (reduce
     (fn [{:keys [delta raizes outputs] :as state} command]
       (case (:tipo command)
         :calcular-delta
         (assoc state :delta (- (* b b) (* 4.0 a c)))

         :calcular-raizes
         (let [raiz-delta (Math/sqrt (double delta))
               divisor (* 2.0 a)]
           (assoc state :raizes [(/ (+ (- b) raiz-delta) divisor)
                                 (/ (- (- b) raiz-delta) divisor)]))

         :mostrar
         (case (:alvo command)
           :delta (update state :outputs conj (format "Delta = %s" (format-number delta)))
           :raizes (update state :outputs into (root-lines raizes))
           :resultado (update state :outputs into (root-lines raizes)))))
     {:delta nil :raizes nil :outputs []}
     (:comandos ast))))

(defn- format-number [number]
  (if (== (double number) (Math/rint (double number)))
    (str (long number))
    (str number)))

(defn- root-lines [[x1 x2]]
  [(str "x1 = " (format-number x1))
   (str "x2 = " (format-number x2))])
