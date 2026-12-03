package com.cyberarabic.app

/** محلل معجمي محافظ لأوامر shell التعليمية؛ لا ينفذ الأوامر ولا يوسّع المتغيرات. */
internal data class ShellCommandSegment(val raw: String, val tokens: List<String>)
internal data class ShellParseResult(val segments: List<ShellCommandSegment>, val operators: List<String>, val warnings: List<String>)

internal object ShellCommandParser {
    private val operators = listOf("&&", "||", "|&", ">>", ">|", ">&", "<&", "<<<", "<<", "<", ">", "|", ";", "&")

    fun parse(input: String): ShellParseResult {
        val segments = mutableListOf<ShellCommandSegment>()
        val seenOperators = mutableListOf<String>()
        val warnings = linkedSetOf<String>()
        val rawSegment = StringBuilder()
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
            if (tokens.isNotEmpty() || rawSegment.isNotBlank()) {
                segments += ShellCommandSegment(rawSegment.toString().trim(), tokens.toList())
            }
            tokens.clear()
            rawSegment.clear()
        }

        while (i < input.length) {
            val c = input[i]
            if (escaped) {
                token.append(c)
                rawSegment.append(c)
                escaped = false
                i++
                continue
            }
            if (quote == '\'') {
                rawSegment.append(c)
                if (c == '\'') quote = null else token.append(c)
                i++
                continue
            }
            if (backtick) {
                token.append(c)
                rawSegment.append(c)
                if (c.code == 96) backtick = false
                i++
                continue
            }
            if (quote == '"') {
                rawSegment.append(c)
                when {
                    c == '\\' -> {
                        token.append(c)
                        escaped = true
                    }
                    c == '"' -> quote = null
                    c == '                    else -> token.append(c)
                }
                i++
                continue
            }
            if (substitutionDepth > 0) {
                token.append(c)
                rawSegment.append(c)
                if (c == '(') substitutionDepth++
                if (c == ')') substitutionDepth--
                i++
                continue
            }

            when {
                c == '\\' -> {
                    rawSegment.append(c)
                    escaped = true
                    i++
                }
                c == '\'' || c == '"' -> {
                    quote = c
                    rawSegment.append(c)
                    i++
                }
                c.code == 96 -> {
                    backtick = true
                    warnings += "توسعة backtick موجودة؛ لم تُقيّم"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '                (c == '<' || c == '>') && input.getOrNull(i + 1) == '(' -> {
                    warnings += "Process substitution موجودة؛ لا يدعمها هذا التحليل المعجمي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '#' && token.isEmpty() -> {
                    while (i < input.length && input[i] != '\n') i++
                }
                c.isWhitespace() -> {
                    rawSegment.append(c)
                    flushToken()
                    if (c == '\n') {
                        flushSegment()
                        seenOperators += "\n"
                    }
                    i++
                }
                else -> {
                    val op = operators.firstOrNull { input.startsWith(it, i) }
                    if (op != null) {
                        flushSegment()
                        seenOperators += op
                        i += op.length
                    } else {
                        token.append(c)
                        rawSegment.append(c)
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

        if (seenOperators.any { it == "<<" || it == "<<<" }) {
            warnings += "Here-document أو Here-string موجود؛ لا يُحلّل محتوى الإدخال اللاحق بالكامل"
        }
        if (seenOperators.any { it == "&" }) {
            warnings += "عامل التشغيل بالخلفية (&) موجود؛ ترتيب التنفيذ والتزامن خارج نطاق هذا الشرح"
        }
        if (input.contains('$' + "{")) {
            warnings += "توسعة متغيرات بصيغة الأقواس لم تُقيّم"
        }
        return ShellParseResult(segments, seenOperators, warnings.toList())
    }
}
 && input.getOrNull(i + 1) == '(' -> {
                    substitutionDepth = 1
                    warnings += "استبدال أوامر $() موجود؛ لم يُحلّل محتواه كأمر مستقل"
                    token.append(c).append('(')
                    rawSegment.append(c).append('(')
                    i += 2
                }
                c == '                (c == '<' || c == '>') && input.getOrNull(i + 1) == '(' -> {
                    warnings += "Process substitution موجودة؛ لا يدعمها هذا التحليل المعجمي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '#' && token.isEmpty() -> {
                    while (i < input.length && input[i] != '\n') i++
                }
                c.isWhitespace() -> {
                    rawSegment.append(c)
                    flushToken()
                    if (c == '\n') {
                        flushSegment()
                        seenOperators += "\n"
                    }
                    i++
                }
                else -> {
                    val op = operators.firstOrNull { input.startsWith(it, i) }
                    if (op != null) {
                        flushSegment()
                        seenOperators += op
                        i += op.length
                    } else {
                        token.append(c)
                        rawSegment.append(c)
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

        if (seenOperators.any { it == "<<" || it == "<<<" }) {
            warnings += "Here-document أو Here-string موجود؛ لا يُحلّل محتوى الإدخال اللاحق بالكامل"
        }
        if (seenOperators.any { it == "&" }) {
            warnings += "عامل التشغيل بالخلفية (&) موجود؛ ترتيب التنفيذ والتزامن خارج نطاق هذا الشرح"
        }
        if (input.contains('$' + "{")) {
            warnings += "توسعة متغيرات بصيغة الأقواس لم تُقيّم"
        }
        return ShellParseResult(segments, seenOperators, warnings.toList())
    }
}
 && (input.getOrNull(i + 1) == '{' || input.getOrNull(i + 1)?.isLetterOrDigit() == true || input.getOrNull(i + 1) in setOf('@', '*', '#', '?', '                (c == '<' || c == '>') && input.getOrNull(i + 1) == '(' -> {
                    warnings += "Process substitution موجودة؛ لا يدعمها هذا التحليل المعجمي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '#' && token.isEmpty() -> {
                    while (i < input.length && input[i] != '\n') i++
                }
                c.isWhitespace() -> {
                    rawSegment.append(c)
                    flushToken()
                    if (c == '\n') {
                        flushSegment()
                        seenOperators += "\n"
                    }
                    i++
                }
                else -> {
                    val op = operators.firstOrNull { input.startsWith(it, i) }
                    if (op != null) {
                        flushSegment()
                        seenOperators += op
                        i += op.length
                    } else {
                        token.append(c)
                        rawSegment.append(c)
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

        if (seenOperators.any { it == "<<" || it == "<<<" }) {
            warnings += "Here-document أو Here-string موجود؛ لا يُحلّل محتوى الإدخال اللاحق بالكامل"
        }
        if (seenOperators.any { it == "&" }) {
            warnings += "عامل التشغيل بالخلفية (&) موجود؛ ترتيب التنفيذ والتزامن خارج نطاق هذا الشرح"
        }
        if (input.contains('$' + "{")) {
            warnings += "توسعة متغيرات بصيغة الأقواس لم تُقيّم"
        }
        return ShellParseResult(segments, seenOperators, warnings.toList())
    }
}
, '!')) -> {
                    warnings += "توسعة متغيرات shell موجودة؛ لم تُقيّم"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '*' || c == '?' || c == '[' -> {
                    warnings += "نمط glob موجود؛ لم تُوسّع أسماء الملفات"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '~' && (i == 0 || input[i - 1].isWhitespace()) -> {
                    warnings += "توسعة tilde محتملة؛ لم تُقيّم"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c in setOf('(', ')', '{', '}') -> {
                    warnings += "أقواس shell أو تجميع موجودة؛ لا يُحلّل نطاقها الدلالي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                (c == '<' || c == '>') && input.getOrNull(i + 1) == '(' -> {
                    warnings += "Process substitution موجودة؛ لا يدعمها هذا التحليل المعجمي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '#' && token.isEmpty() -> {
                    while (i < input.length && input[i] != '\n') i++
                }
                c.isWhitespace() -> {
                    rawSegment.append(c)
                    flushToken()
                    if (c == '\n') {
                        flushSegment()
                        seenOperators += "\n"
                    }
                    i++
                }
                else -> {
                    val op = operators.firstOrNull { input.startsWith(it, i) }
                    if (op != null) {
                        flushSegment()
                        seenOperators += op
                        i += op.length
                    } else {
                        token.append(c)
                        rawSegment.append(c)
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

        if (seenOperators.any { it == "<<" || it == "<<<" }) {
            warnings += "Here-document أو Here-string موجود؛ لا يُحلّل محتوى الإدخال اللاحق بالكامل"
        }
        if (seenOperators.any { it == "&" }) {
            warnings += "عامل التشغيل بالخلفية (&) موجود؛ ترتيب التنفيذ والتزامن خارج نطاق هذا الشرح"
        }
        if (input.contains('$' + "{")) {
            warnings += "توسعة متغيرات بصيغة الأقواس لم تُقيّم"
        }
        return ShellParseResult(segments, seenOperators, warnings.toList())
    }
}
 && input.getOrNull(i + 1) == '(' -> {
                        warnings += "توسعة أوامر داخل اقتباس مزدوج؛ لم تُقيّم"
                        token.append(c).append('(')
                        rawSegment.append('(')
                        substitutionDepth = 1
                        i += 2
                        continue
                    }
                    c == '                    else -> token.append(c)
                }
                i++
                continue
            }
            if (substitutionDepth > 0) {
                token.append(c)
                rawSegment.append(c)
                if (c == '(') substitutionDepth++
                if (c == ')') substitutionDepth--
                i++
                continue
            }

            when {
                c == '\\' -> {
                    rawSegment.append(c)
                    escaped = true
                    i++
                }
                c == '\'' || c == '"' -> {
                    quote = c
                    rawSegment.append(c)
                    i++
                }
                c.code == 96 -> {
                    backtick = true
                    warnings += "توسعة backtick موجودة؛ لم تُقيّم"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '                (c == '<' || c == '>') && input.getOrNull(i + 1) == '(' -> {
                    warnings += "Process substitution موجودة؛ لا يدعمها هذا التحليل المعجمي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '#' && token.isEmpty() -> {
                    while (i < input.length && input[i] != '\n') i++
                }
                c.isWhitespace() -> {
                    rawSegment.append(c)
                    flushToken()
                    if (c == '\n') {
                        flushSegment()
                        seenOperators += "\n"
                    }
                    i++
                }
                else -> {
                    val op = operators.firstOrNull { input.startsWith(it, i) }
                    if (op != null) {
                        flushSegment()
                        seenOperators += op
                        i += op.length
                    } else {
                        token.append(c)
                        rawSegment.append(c)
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

        if (seenOperators.any { it == "<<" || it == "<<<" }) {
            warnings += "Here-document أو Here-string موجود؛ لا يُحلّل محتوى الإدخال اللاحق بالكامل"
        }
        if (seenOperators.any { it == "&" }) {
            warnings += "عامل التشغيل بالخلفية (&) موجود؛ ترتيب التنفيذ والتزامن خارج نطاق هذا الشرح"
        }
        if (input.contains('$' + "{")) {
            warnings += "توسعة متغيرات بصيغة الأقواس لم تُقيّم"
        }
        return ShellParseResult(segments, seenOperators, warnings.toList())
    }
}
 && input.getOrNull(i + 1) == '(' -> {
                    substitutionDepth = 1
                    warnings += "استبدال أوامر $() موجود؛ لم يُحلّل محتواه كأمر مستقل"
                    token.append(c).append('(')
                    rawSegment.append(c).append('(')
                    i += 2
                }
                c == '                (c == '<' || c == '>') && input.getOrNull(i + 1) == '(' -> {
                    warnings += "Process substitution موجودة؛ لا يدعمها هذا التحليل المعجمي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '#' && token.isEmpty() -> {
                    while (i < input.length && input[i] != '\n') i++
                }
                c.isWhitespace() -> {
                    rawSegment.append(c)
                    flushToken()
                    if (c == '\n') {
                        flushSegment()
                        seenOperators += "\n"
                    }
                    i++
                }
                else -> {
                    val op = operators.firstOrNull { input.startsWith(it, i) }
                    if (op != null) {
                        flushSegment()
                        seenOperators += op
                        i += op.length
                    } else {
                        token.append(c)
                        rawSegment.append(c)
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

        if (seenOperators.any { it == "<<" || it == "<<<" }) {
            warnings += "Here-document أو Here-string موجود؛ لا يُحلّل محتوى الإدخال اللاحق بالكامل"
        }
        if (seenOperators.any { it == "&" }) {
            warnings += "عامل التشغيل بالخلفية (&) موجود؛ ترتيب التنفيذ والتزامن خارج نطاق هذا الشرح"
        }
        if (input.contains('$' + "{")) {
            warnings += "توسعة متغيرات بصيغة الأقواس لم تُقيّم"
        }
        return ShellParseResult(segments, seenOperators, warnings.toList())
    }
}
 && (input.getOrNull(i + 1) == '{' || input.getOrNull(i + 1)?.isLetterOrDigit() == true || input.getOrNull(i + 1) in setOf('@', '*', '#', '?', '                (c == '<' || c == '>') && input.getOrNull(i + 1) == '(' -> {
                    warnings += "Process substitution موجودة؛ لا يدعمها هذا التحليل المعجمي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '#' && token.isEmpty() -> {
                    while (i < input.length && input[i] != '\n') i++
                }
                c.isWhitespace() -> {
                    rawSegment.append(c)
                    flushToken()
                    if (c == '\n') {
                        flushSegment()
                        seenOperators += "\n"
                    }
                    i++
                }
                else -> {
                    val op = operators.firstOrNull { input.startsWith(it, i) }
                    if (op != null) {
                        flushSegment()
                        seenOperators += op
                        i += op.length
                    } else {
                        token.append(c)
                        rawSegment.append(c)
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

        if (seenOperators.any { it == "<<" || it == "<<<" }) {
            warnings += "Here-document أو Here-string موجود؛ لا يُحلّل محتوى الإدخال اللاحق بالكامل"
        }
        if (seenOperators.any { it == "&" }) {
            warnings += "عامل التشغيل بالخلفية (&) موجود؛ ترتيب التنفيذ والتزامن خارج نطاق هذا الشرح"
        }
        if (input.contains('$' + "{")) {
            warnings += "توسعة متغيرات بصيغة الأقواس لم تُقيّم"
        }
        return ShellParseResult(segments, seenOperators, warnings.toList())
    }
}
, '!')) -> {
                    warnings += "توسعة متغيرات shell موجودة؛ لم تُقيّم"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '*' || c == '?' || c == '[' -> {
                    warnings += "نمط glob موجود؛ لم تُوسّع أسماء الملفات"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '~' && (i == 0 || input[i - 1].isWhitespace()) -> {
                    warnings += "توسعة tilde محتملة؛ لم تُقيّم"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c in setOf('(', ')', '{', '}') -> {
                    warnings += "أقواس shell أو تجميع موجودة؛ لا يُحلّل نطاقها الدلالي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                (c == '<' || c == '>') && input.getOrNull(i + 1) == '(' -> {
                    warnings += "Process substitution موجودة؛ لا يدعمها هذا التحليل المعجمي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '#' && token.isEmpty() -> {
                    while (i < input.length && input[i] != '\n') i++
                }
                c.isWhitespace() -> {
                    rawSegment.append(c)
                    flushToken()
                    if (c == '\n') {
                        flushSegment()
                        seenOperators += "\n"
                    }
                    i++
                }
                else -> {
                    val op = operators.firstOrNull { input.startsWith(it, i) }
                    if (op != null) {
                        flushSegment()
                        seenOperators += op
                        i += op.length
                    } else {
                        token.append(c)
                        rawSegment.append(c)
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

        if (seenOperators.any { it == "<<" || it == "<<<" }) {
            warnings += "Here-document أو Here-string موجود؛ لا يُحلّل محتوى الإدخال اللاحق بالكامل"
        }
        if (seenOperators.any { it == "&" }) {
            warnings += "عامل التشغيل بالخلفية (&) موجود؛ ترتيب التنفيذ والتزامن خارج نطاق هذا الشرح"
        }
        if (input.contains('$' + "{")) {
            warnings += "توسعة متغيرات بصيغة الأقواس لم تُقيّم"
        }
        return ShellParseResult(segments, seenOperators, warnings.toList())
    }
}
 -> {
                        warnings += "توسعة متغيرات داخل اقتباس مزدوج؛ لم تُقيّم"
                        token.append(c)
                    }
                    else -> token.append(c)
                }
                i++
                continue
            }
            if (substitutionDepth > 0) {
                token.append(c)
                rawSegment.append(c)
                if (c == '(') substitutionDepth++
                if (c == ')') substitutionDepth--
                i++
                continue
            }

            when {
                c == '\\' -> {
                    rawSegment.append(c)
                    escaped = true
                    i++
                }
                c == '\'' || c == '"' -> {
                    quote = c
                    rawSegment.append(c)
                    i++
                }
                c.code == 96 -> {
                    backtick = true
                    warnings += "توسعة backtick موجودة؛ لم تُقيّم"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '                (c == '<' || c == '>') && input.getOrNull(i + 1) == '(' -> {
                    warnings += "Process substitution موجودة؛ لا يدعمها هذا التحليل المعجمي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '#' && token.isEmpty() -> {
                    while (i < input.length && input[i] != '\n') i++
                }
                c.isWhitespace() -> {
                    rawSegment.append(c)
                    flushToken()
                    if (c == '\n') {
                        flushSegment()
                        seenOperators += "\n"
                    }
                    i++
                }
                else -> {
                    val op = operators.firstOrNull { input.startsWith(it, i) }
                    if (op != null) {
                        flushSegment()
                        seenOperators += op
                        i += op.length
                    } else {
                        token.append(c)
                        rawSegment.append(c)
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

        if (seenOperators.any { it == "<<" || it == "<<<" }) {
            warnings += "Here-document أو Here-string موجود؛ لا يُحلّل محتوى الإدخال اللاحق بالكامل"
        }
        if (seenOperators.any { it == "&" }) {
            warnings += "عامل التشغيل بالخلفية (&) موجود؛ ترتيب التنفيذ والتزامن خارج نطاق هذا الشرح"
        }
        if (input.contains('$' + "{")) {
            warnings += "توسعة متغيرات بصيغة الأقواس لم تُقيّم"
        }
        return ShellParseResult(segments, seenOperators, warnings.toList())
    }
}
 && input.getOrNull(i + 1) == '(' -> {
                    substitutionDepth = 1
                    warnings += "استبدال أوامر $() موجود؛ لم يُحلّل محتواه كأمر مستقل"
                    token.append(c).append('(')
                    rawSegment.append(c).append('(')
                    i += 2
                }
                c == '                (c == '<' || c == '>') && input.getOrNull(i + 1) == '(' -> {
                    warnings += "Process substitution موجودة؛ لا يدعمها هذا التحليل المعجمي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '#' && token.isEmpty() -> {
                    while (i < input.length && input[i] != '\n') i++
                }
                c.isWhitespace() -> {
                    rawSegment.append(c)
                    flushToken()
                    if (c == '\n') {
                        flushSegment()
                        seenOperators += "\n"
                    }
                    i++
                }
                else -> {
                    val op = operators.firstOrNull { input.startsWith(it, i) }
                    if (op != null) {
                        flushSegment()
                        seenOperators += op
                        i += op.length
                    } else {
                        token.append(c)
                        rawSegment.append(c)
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

        if (seenOperators.any { it == "<<" || it == "<<<" }) {
            warnings += "Here-document أو Here-string موجود؛ لا يُحلّل محتوى الإدخال اللاحق بالكامل"
        }
        if (seenOperators.any { it == "&" }) {
            warnings += "عامل التشغيل بالخلفية (&) موجود؛ ترتيب التنفيذ والتزامن خارج نطاق هذا الشرح"
        }
        if (input.contains('$' + "{")) {
            warnings += "توسعة متغيرات بصيغة الأقواس لم تُقيّم"
        }
        return ShellParseResult(segments, seenOperators, warnings.toList())
    }
}
 && (input.getOrNull(i + 1) == '{' || input.getOrNull(i + 1)?.isLetterOrDigit() == true || input.getOrNull(i + 1) in setOf('@', '*', '#', '?', '                (c == '<' || c == '>') && input.getOrNull(i + 1) == '(' -> {
                    warnings += "Process substitution موجودة؛ لا يدعمها هذا التحليل المعجمي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '#' && token.isEmpty() -> {
                    while (i < input.length && input[i] != '\n') i++
                }
                c.isWhitespace() -> {
                    rawSegment.append(c)
                    flushToken()
                    if (c == '\n') {
                        flushSegment()
                        seenOperators += "\n"
                    }
                    i++
                }
                else -> {
                    val op = operators.firstOrNull { input.startsWith(it, i) }
                    if (op != null) {
                        flushSegment()
                        seenOperators += op
                        i += op.length
                    } else {
                        token.append(c)
                        rawSegment.append(c)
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

        if (seenOperators.any { it == "<<" || it == "<<<" }) {
            warnings += "Here-document أو Here-string موجود؛ لا يُحلّل محتوى الإدخال اللاحق بالكامل"
        }
        if (seenOperators.any { it == "&" }) {
            warnings += "عامل التشغيل بالخلفية (&) موجود؛ ترتيب التنفيذ والتزامن خارج نطاق هذا الشرح"
        }
        if (input.contains('$' + "{")) {
            warnings += "توسعة متغيرات بصيغة الأقواس لم تُقيّم"
        }
        return ShellParseResult(segments, seenOperators, warnings.toList())
    }
}
, '!')) -> {
                    warnings += "توسعة متغيرات shell موجودة؛ لم تُقيّم"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '*' || c == '?' || c == '[' -> {
                    warnings += "نمط glob موجود؛ لم تُوسّع أسماء الملفات"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '~' && (i == 0 || input[i - 1].isWhitespace()) -> {
                    warnings += "توسعة tilde محتملة؛ لم تُقيّم"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c in setOf('(', ')', '{', '}') -> {
                    warnings += "أقواس shell أو تجميع موجودة؛ لا يُحلّل نطاقها الدلالي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                (c == '<' || c == '>') && input.getOrNull(i + 1) == '(' -> {
                    warnings += "Process substitution موجودة؛ لا يدعمها هذا التحليل المعجمي"
                    token.append(c)
                    rawSegment.append(c)
                    i++
                }
                c == '#' && token.isEmpty() -> {
                    while (i < input.length && input[i] != '\n') i++
                }
                c.isWhitespace() -> {
                    rawSegment.append(c)
                    flushToken()
                    if (c == '\n') {
                        flushSegment()
                        seenOperators += "\n"
                    }
                    i++
                }
                else -> {
                    val op = operators.firstOrNull { input.startsWith(it, i) }
                    if (op != null) {
                        flushSegment()
                        seenOperators += op
                        i += op.length
                    } else {
                        token.append(c)
                        rawSegment.append(c)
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

        if (seenOperators.any { it == "<<" || it == "<<<" }) {
            warnings += "Here-document أو Here-string موجود؛ لا يُحلّل محتوى الإدخال اللاحق بالكامل"
        }
        if (seenOperators.any { it == "&" }) {
            warnings += "عامل التشغيل بالخلفية (&) موجود؛ ترتيب التنفيذ والتزامن خارج نطاق هذا الشرح"
        }
        if (input.contains('$' + "{")) {
            warnings += "توسعة متغيرات بصيغة الأقواس لم تُقيّم"
        }
        return ShellParseResult(segments, seenOperators, warnings.toList())
    }
}
