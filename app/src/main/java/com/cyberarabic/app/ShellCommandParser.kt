package com.cyberarabic.app

/** محلل معجمي محافظ لأوامر shell التعليمية؛ لا ينفذ الأوامر ولا يقيّم التوسعات. */
internal data class ShellCommandSegment(val raw: String, val tokens: List<String>)
internal data class ShellParseResult(val segments: List<ShellCommandSegment>, val operators: List<String>, val warnings: List<String>)

internal object ShellCommandParser {
    const val MAX_INPUT_CHARS = 4096
    private val operators = listOf("&&", "||", "|&", ">>", ">|", ">&", "<&", "<<<", "<<", "<", ">", "|", ";", "&")

    fun parse(input: String): ShellParseResult {
        if (input.length > MAX_INPUT_CHARS) {
            return ShellParseResult(
                emptyList(),
                emptyList(),
                listOf("الأمر تجاوز حد التحليل البالغ 4096 حرفاً؛ لم يتم تحليله أو تسليمه.")
            )
        }
        val segments = mutableListOf<ShellCommandSegment>()
        val foundOperators = mutableListOf<String>()
        val warnings = linkedSetOf<String>()
        val raw = StringBuilder()
        val token = StringBuilder()
        val tokens = mutableListOf<String>()
        var quote: Char? = null
        var escaped = false
        var substitutionDepth = 0
        var backtick = false
        var i = 0

        fun flushToken() {
            if (token.isNotEmpty()) {
                tokens += token.toString()
                token.clear()
            }
        }
        fun flushSegment() {
            flushToken()
            if (tokens.isNotEmpty() || raw.isNotBlank()) {
                segments += ShellCommandSegment(raw.toString().trim(), tokens.toList())
            }
            tokens.clear()
            raw.clear()
        }

        while (i < input.length) {
            val c = input[i]

            if (escaped) {
                token.append(c)
                raw.append(c)
                escaped = false
                i++
                continue
            }

            if (quote == '\'') {
                raw.append(c)
                if (c == '\'') quote = null else token.append(c)
                i++
                continue
            }

            if (backtick) {
                token.append(c)
                raw.append(c)
                if (c.code == 96) backtick = false
                i++
                continue
            }

            if (quote == '"') {
                raw.append(c)
                when {
                    c == '\\' -> {
                        token.append(c)
                        escaped = true
                    }
                    c == '"' -> quote = null
                    c == '$' -> {
                        warnings += "توسعة متغيرات أو أوامر داخل اقتباس مزدوج؛ لم تُقيّم"
                        token.append(c)
                    }
                    else -> token.append(c)
                }
                i++
                continue
            }

            if (substitutionDepth > 0) {
                token.append(c)
                raw.append(c)
                if (c == '(') substitutionDepth++
                if (c == ')') substitutionDepth--
                i++
                continue
            }

            when {
                c == '\\' -> {
                    raw.append(c)
                    escaped = true
                    i++
                }
                c == '\'' || c == '"' -> {
                    quote = c
                    raw.append(c)
                    i++
                }
                c.code == 96 -> {
                    backtick = true
                    warnings += "استبدال أوامر بعلامة backtick؛ لم يُقيّم"
                    token.append(c)
                    raw.append(c)
                    i++
                }
                c == '$' && input.getOrNull(i + 1) == '(' -> {
                    substitutionDepth = 1
                    warnings += "استبدال أوامر $() موجود؛ لم يُحلّل محتواه كأمر مستقل"
                    token.append('$').append('(')
                    raw.append('$').append('(')
                    i += 2
                }
                c == '$' -> {
                    warnings += "توسعة متغيرات shell موجودة؛ لم تُقيّم"
                    token.append(c)
                    raw.append(c)
                    i++
                }
                (c == '<' || c == '>') && input.getOrNull(i + 1) == '(' -> {
                    warnings += "Process substitution موجودة؛ لا يدعمها هذا التحليل المعجمي"
                    token.append(c)
                    raw.append(c)
                    i++
                }
                c == '#' && token.isEmpty() -> {
                    while (i < input.length && input[i] != '\n') i++
                }
                c.isWhitespace() -> {
                    raw.append(c)
                    flushToken()
                    if (c == '\n') {
                        flushSegment()
                        foundOperators += "\n"
                    }
                    i++
                }
                c == '*' || c == '?' || c == '[' -> {
                    warnings += "نمط glob موجود؛ لم تُوسّع أسماء الملفات"
                    token.append(c)
                    raw.append(c)
                    i++
                }
                c == '~' && (i == 0 || input[i - 1].isWhitespace()) -> {
                    warnings += "توسعة tilde محتملة؛ لم تُقيّم"
                    token.append(c)
                    raw.append(c)
                    i++
                }
                c == '(' || c == ')' || c == '{' || c == '}' -> {
                    warnings += "أقواس shell أو تجميع موجودة؛ لا يُحلّل نطاقها الدلالي"
                    token.append(c)
                    raw.append(c)
                    i++
                }
                else -> {
                    val op = operators.firstOrNull { input.startsWith(it, i) }
                    if (op != null) {
                        flushSegment()
                        foundOperators += op
                        i += op.length
                    } else {
                        token.append(c)
                        raw.append(c)
                        i++
                    }
                }
            }
        }

        if (quote != null) warnings += "اقتباس غير مغلق"
        if (escaped) warnings += "شرطة هروب نهائية غير مكتملة"
        if (substitutionDepth > 0) warnings += "استبدال أوامر غير مكتمل؛ الأقواس غير متوازنة"
        if (backtick) warnings += "اقتباس backtick غير مغلق"
        flushSegment()

        if (foundOperators.any { it == "<<" || it == "<<<" }) {
            warnings += "Here-document أو Here-string موجود؛ لا يُحلّل محتوى الإدخال اللاحق بالكامل"
        }
        if (foundOperators.any { it == "&" }) {
            warnings += "عامل التشغيل بالخلفية (&) موجود؛ ترتيب التنفيذ والتزامن خارج نطاق هذا الشرح"
        }
        return ShellParseResult(segments, foundOperators, warnings.toList())
    }
}
