package com.cyberarabic.app

import org.junit.Assert.*
import org.junit.Test

class ShellCommandParserTest {
    @Test fun rejectsOversizedCommandsWithoutTokenizingThem() {
        val parsed = ShellCommandParser.parse("x".repeat(ShellCommandParser.MAX_INPUT_CHARS + 1))
        assertTrue(parsed.segments.isEmpty())
        assertTrue(parsed.warnings.any { it.contains("4096") })
        val safety = CommandSafetyAnalyzer.analyze("x".repeat(ShellCommandParser.MAX_INPUT_CHARS + 1))
        assertEquals(CommandRisk.BLOCKED, safety.risk)
        assertFalse(safety.handoffAllowed)
    }

    @Test fun quotedWhitespaceRemainsInsideOneArgument() {
        val parsed = ShellCommandParser.parse("grep -n 'error message' notes.txt")
        assertEquals(listOf("grep", "-n", "error message", "notes.txt"), parsed.segments.single().tokens)
        assertTrue(parsed.operators.isEmpty())
    }

    @Test fun operatorsInsideQuotesAreNotSplit() {
        val parsed = ShellCommandParser.parse("grep 'a && b | c' notes.txt")
        assertEquals(1, parsed.segments.size)
        assertEquals(listOf("grep", "a && b | c", "notes.txt"), parsed.segments.single().tokens)
        assertTrue(parsed.operators.isEmpty())
    }

    @Test fun escapedOperatorIsTreatedAsArgumentText() {
        val parsed = ShellCommandParser.parse("printf hello\\|world")
        assertEquals(1, parsed.segments.size)
        assertTrue(parsed.operators.isEmpty())
        assertTrue(parsed.segments.single().tokens.last().contains("|"))
    }

    @Test fun pipelineAndConditionalOperatorsSeparateCommands() {
        val parsed = ShellCommandParser.parse("ip addr show | grep wlan && whoami")
        assertEquals(listOf("|", "&&"), parsed.operators)
        assertEquals(listOf("ip", "grep", "whoami"), parsed.segments.map { it.tokens.first() })
    }

    @Test fun redirectionTargetIsSeparatedAndExplainedAsTarget() {
        val parsed = ShellCommandParser.parse("cat notes.txt > output.txt")
        assertEquals(listOf(">"), parsed.operators)
        assertEquals("output.txt", parsed.segments.last().tokens.single())
        assertTrue(CommandAnalyzer.explain("cat notes.txt > output.txt").contains("وجهة/مدخل إعادة توجيه"))
    }

    @Test fun commandSubstitutionIsNotExecutedOrParsedAsTopLevelCommand() {
        val parsed = ShellCommandParser.parse("echo $(whoami)")
        assertEquals(1, parsed.segments.size)
        assertTrue(parsed.warnings.any { it.contains("استبدال أوامر") })
    }

    @Test fun variableAndGlobExpansionAreExplicitlyFlagged() {
        val variable = ShellCommandParser.parse("ls \"\$HOME\"")
        assertTrue(variable.warnings.any { it.contains("توسعة متغيرات") })
        val glob = ShellCommandParser.parse("ls *.log")
        assertTrue(glob.warnings.any { it.contains("glob") })
    }

    @Test fun shellGroupingIsFlaggedAsUnsupportedSyntax() {
        val parsed = ShellCommandParser.parse("(ls)")
        assertTrue(parsed.warnings.any { it.contains("أقواس shell") })
        val safety = CommandSafetyAnalyzer.analyze("(ls)")
        assertEquals(CommandRisk.REQUIRES_REVIEW, safety.risk)
        assertFalse(safety.handoffAllowed)
    }

    @Test fun unclosedQuoteIsReported() {
        val parsed = ShellCommandParser.parse("grep 'unfinished")
        assertTrue(parsed.warnings.contains("اقتباس غير مغلق"))
    }

    @Test fun commentsAreIgnoredUntilNewline() {
        val parsed = ShellCommandParser.parse("ls # ignore && rm -rf /\nwhoami")
        assertEquals(listOf("ls", "whoami"), parsed.segments.map { it.tokens.first() })
        assertTrue(parsed.operators.contains("\n"))
    }

    @Test fun shellAnalyzerExplainsQuotedArgumentsWithoutBreakingThem() {
        val explanation = CommandAnalyzer.explain("grep -n 'error message' notes.txt")
        assertTrue(explanation.contains("error message"))
        assertTrue(explanation.contains("بحث"))
    }
}
