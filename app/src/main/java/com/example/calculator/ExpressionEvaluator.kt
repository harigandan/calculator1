package com.example.calculator

import kotlin.math.*

class ExpressionEvaluator {

    private val functions = mapOf<String, (Double) -> Double>(
        "sin" to { sin(it) },
        "cos" to { cos(it) },
        "tan" to { tan(it) },
        "asin" to { asin(it) },
        "acos" to { acos(it) },
        "atan" to { atan(it) },
        "sqrt" to { sqrt(it) },
        "ln" to { ln(it) },
        "log" to { log10(it) },
        "abs" to { abs(it) }
    )

    fun evaluate(expr: String): Double {
        val tokens = tokenize(expr)
        val rpn = shuntingYard(tokens)
        return evalRpn(rpn)
    }

    private fun tokenize(s: String): List<String> {
        val out = mutableListOf<String>()
        var i = 0
        val ss = s.replace("π", Math.PI.toString()).replace("e", Math.E.toString())
        while (i < ss.length) {
            val c = ss[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' -> {
                    val start = i
                    while (i < ss.length && (ss[i].isDigit() || ss[i] == '.')) i++
                    out.add(ss.substring(start, i))
                }
                c.isLetter() -> {
                    val start = i
                    while (i < ss.length && ss[i].isLetter()) i++
                    out.add(ss.substring(start, i))
                }
                c == '(' || c == ')' || "+-*/^%,".contains(c) -> {
                    out.add(c.toString()); i++
                }
                else -> { i++ }
            }
        }
        return out
    }

    private fun shuntingYard(tokens: List<String>): List<String> {
        val out = mutableListOf<String>()
        val ops = ArrayDeque<String>()

        fun precedence(op: String) = when (op) {
            "+", "-" -> 2
            "*", "/", "%" -> 3
            "^" -> 4
            else -> 0
        }
        fun isLeftAssoc(op: String) = op != "^"

        tokens.forEach { token ->
            when {
                token.toDoubleOrNull() != null -> out.add(token)
                functions.containsKey(token) -> ops.addFirst(token)
                token == "," -> {
                    while (ops.isNotEmpty() && ops.first() != "(") out.add(ops.removeFirst())
                }
                "+-*/^%".contains(token) -> {
                    while (ops.isNotEmpty() && (
                                (isLeftAssoc(token) && precedence(token) <= precedence(ops.first())) ||
                                        (!isLeftAssoc(token) && precedence(token) < precedence(ops.first()))
                                ) && ops.first() != "(") {
                        out.add(ops.removeFirst())
                    }
                    ops.addFirst(token)
                }
                token == "(" -> ops.addFirst(token)
                token == ")" -> {
                    while (ops.isNotEmpty() && ops.first() != "(") out.add(ops.removeFirst())
                    if (ops.isNotEmpty() && ops.first() == "(") ops.removeFirst()
                    if (ops.isNotEmpty() && functions.containsKey(ops.first())) out.add(ops.removeFirst())
                }
            }
        }
        while (ops.isNotEmpty()) out.add(ops.removeFirst())
        return out
    }

    private fun evalRpn(rpn: List<String>): Double {
        val stack = ArrayDeque<Double>()
        rpn.forEach { token ->
            when {
                token.toDoubleOrNull() != null -> stack.addFirst(token.toDouble())
                functions.containsKey(token) -> {
                    if (stack.isEmpty()) throw IllegalArgumentException("Insufficient operands for function $token")
                    val a = stack.removeFirst()
                    stack.addFirst(functions[token]!!.invoke(a))
                }
                token in listOf("+", "-", "*", "/", "^", "%") -> {
                    if (stack.size < 2) throw IllegalArgumentException("Insufficient operands for operator $token")
                    val b = stack.removeFirst()
                    val a = stack.removeFirst()
                    val res = when (token) {
                        "+" -> a + b
                        "-" -> a - b
                        "*" -> a * b
                        "/" -> a / b
                        "^" -> a.pow(b)
                        "%" -> a % b
                        else -> 0.0
                    }
                    stack.addFirst(res)
                }
            }
        }
        return stack.firstOrNull() ?: 0.0
    }
}
