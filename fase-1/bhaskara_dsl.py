from math import sqrt

from lark import Lark, Transformer

GRAMATICA = r"""
start: programa
programa: "equacao" NOME "{" coeficientes comando+ "}"

coeficientes: atribuicao_a atribuicao_b atribuicao_c
atribuicao_a: "a" "=" NUMERO ";"
atribuicao_b: "b" "=" NUMERO ";"
atribuicao_c: "c" "=" NUMERO ";"

?comando: "calcular" "delta" ";"  -> calcular_delta
        | "calcular" "raizes" ";" -> calcular_raizes
        | "mostrar" alvo ";"       -> mostrar

alvo: "delta"     -> alvo_delta
    | "raizes"    -> alvo_raizes
    | "resultado" -> alvo_resultado

NOME: /[a-zA-Z_][a-zA-Z0-9_]*/
NUMERO: /-?\d+(\.\d+)?/

%import common.WS
%ignore WS
"""


class ErroBhaskara(Exception):
    pass


class Executor(Transformer):
    def __init__(self):
        self.a = self.b = self.c = None
        self.delta = None
        self.raizes = None

    def NUMERO(self, token):
        return float(token)

    def atribuicao_a(self, valores):
        self.a = valores[0]

    def atribuicao_b(self, valores):
        self.b = valores[0]

    def atribuicao_c(self, valores):
        self.c = valores[0]

    def calcular_delta(self, _):
        if self.a == 0:
            raise ErroBhaskara("o coeficiente a não pode ser zero")
        self.delta = self.b ** 2 - 4 * self.a * self.c

    def calcular_raizes(self, _):
        if self.delta is None:
            raise ErroBhaskara("calcule o delta antes das raízes")
        if self.delta < 0:
            raise ErroBhaskara("a equação não possui raízes reais")
        divisor = 2 * self.a
        self.raizes = (
            (-self.b + sqrt(self.delta)) / divisor,
            (-self.b - sqrt(self.delta)) / divisor,
        )

    def alvo_delta(self, _):
        return "delta"

    def alvo_raizes(self, _):
        return "raizes"

    def alvo_resultado(self, _):
        return "resultado"

    def mostrar(self, valores):
        alvo = valores[0]
        if alvo == "delta":
            if self.delta is None:
                raise ErroBhaskara("o delta ainda não foi calculado")
            print(f"Delta = {self.delta:g}")
            return
        if self.raizes is None:
            raise ErroBhaskara("as raízes ainda não foram calculadas")
        x1, x2 = self.raizes
        print(f"x1 = {x1:g}")
        print(f"x2 = {x2:g}")


parser = Lark(GRAMATICA, parser="lalr")


def executar(codigo):
    arvore = parser.parse(codigo)
    print(arvore.pretty())
    Executor().transform(arvore)


EXEMPLOS = {
    "duas raízes": """
equacao exemplo {
    a = 1;
    b = -5;
    c = 6;
    calcular delta;
    calcular raizes;
    mostrar resultado;
}
""",
    "raiz dupla": """
equacao raiz_dupla {
    a = 1;
    b = 2;
    c = 1;
    calcular delta;
    mostrar delta;
    calcular raizes;
    mostrar raizes;
}
""",
    "coeficiente decimal": """
equacao decimal {
    a = 0.5;
    b = -3;
    c = 1;
    calcular delta;
    calcular raizes;
    mostrar resultado;
}
""",
}


if __name__ == "__main__":
    for nome, codigo in EXEMPLOS.items():
        print(f"\n=== {nome} ===")
        executar(codigo)

