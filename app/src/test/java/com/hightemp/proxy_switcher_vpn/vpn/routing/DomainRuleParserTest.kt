package com.hightemp.proxy_switcher_vpn.vpn.routing

import com.hightemp.proxy_switcher_vpn.R
import com.hightemp.proxy_switcher_vpn.i18n.UserText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainRuleParserTest {
    @Test
    fun parsesEveryPrefixIntoItsMatcher() {
        val parsed = DomainRuleParser.parse(
            """
            # work sites
            example.com
            full:api.site.io
            keyword:google
            regexp:^cdn\d+\.x\.net$
            domain:corp.example
            """.trimIndent()
        )

        assertTrue(parsed.isUsable)
        assertEquals(listOf("example.com", "corp.example"), parsed.suffixes)
        assertEquals(listOf("api.site.io"), parsed.domains)
        assertEquals(listOf("google"), parsed.keywords)
        assertEquals(listOf("^cdn\\d+\\.x\\.net$"), parsed.regexes)
    }

    @Test
    fun normalizesCaseWildcardsTrailingDotsCommentsAndDuplicates() {
        val parsed = DomainRuleParser.parse(
            "  Example.COM  # trailing comment\n*.example.com\n.example.com\nexample.com.\n\n   \nFULL:Api.Site.IO\nru"
        )

        assertTrue(parsed.isUsable)
        assertEquals(listOf("example.com", "ru"), parsed.suffixes)
        assertEquals(listOf("api.site.io"), parsed.domains)
    }

    @Test
    fun convertsInternationalNamesToPunycode() {
        val parsed = DomainRuleParser.parse("пример.рф\nfull:köln.de\nрф")

        assertTrue(parsed.isUsable)
        assertEquals(listOf("xn--e1afmkfd.xn--p1ai", "xn--p1ai"), parsed.suffixes)
        assertEquals(listOf("xn--kln-sna.de"), parsed.domains)
    }

    @Test
    fun reportsInvalidLinesWithTheirNumbers() {
        val parsed = DomainRuleParser.parse(
            "ok.com\nbad_name.com\nhttp://x.com\nfull:\n-dash.com\nkeyword:two words\nregexp:(unclosed"
        )

        assertFalse(parsed.isUsable)
        assertEquals(listOf("ok.com"), parsed.suffixes)
        assertEquals(
            listOf(
                DomainRuleError(2, UserText.of(R.string.routing_rule_error_domain, 2)),
                DomainRuleError(3, UserText.of(R.string.routing_rule_error_prefix, 3, "http")),
                DomainRuleError(4, UserText.of(R.string.routing_rule_error_empty, 4)),
                DomainRuleError(5, UserText.of(R.string.routing_rule_error_domain, 5)),
                DomainRuleError(6, UserText.of(R.string.routing_rule_error_domain, 6)),
                DomainRuleError(7, UserText.of(R.string.routing_rule_error_regex, 7))
            ),
            parsed.errors
        )
    }

    @Test
    fun rejectsRegexConstructsRe2DoesNotSupport() {
        listOf(
            "foo(?=bar)", "foo(?!bar)", "(?<=a)b", "(?<!a)b", "(?>abc)", "(a)\\1", "(?<n>a)\\k<n>",
            "a*+", "a++", "a?+", "a{2}+"
        ).forEach { regex ->
            val parsed = DomainRuleParser.parse("regexp:$regex")
            assertEquals(regex, listOf(DomainRuleError(1, UserText.of(R.string.routing_rule_error_regex_unsupported, 1))), parsed.errors)
        }
    }

    @Test
    fun acceptsRe2CompatibleRegexesWithLookalikeCharacters() {
        listOf(
            "^a\\+\\+b$", "[+*?]+", "[(?=]x", "^(?:www\\.)?example\\.com$", "(?i)example", "a{2,3}", "\\.\\d+$", "[]a]+"
        ).forEach { regex ->
            assertTrue(regex, DomainRuleParser.parse("regexp:$regex").isUsable)
        }
    }

    @Test
    fun enforcesLengthAndCountLimits() {
        val longLabelName = (1..5).joinToString(".") { "a".repeat(60) }
        val tooLong = DomainRuleParser.parse(longLabelName + "\nregexp:" + "a".repeat(DomainRuleParser.MAX_REGEX_LENGTH + 1))
        assertEquals(
            listOf(
                DomainRuleError(1, UserText.of(R.string.routing_rule_error_too_long, 1)),
                DomainRuleError(2, UserText.of(R.string.routing_rule_error_too_long, 2))
            ),
            tooLong.errors
        )

        val many = DomainRuleParser.parse((0..DomainRuleParser.MAX_RULES).joinToString("\n") { "d$it.com" })
        assertEquals(
            DomainRuleError(0, UserText.of(R.string.routing_rule_error_too_many, DomainRuleParser.MAX_RULES)),
            many.errors.single()
        )
        assertTrue(DomainRuleParser.parse((1..DomainRuleParser.MAX_RULES).joinToString("\n") { "d$it.com" }).isUsable)
    }

    @Test
    fun emptyTextIsUsableAndEmpty() {
        val parsed = DomainRuleParser.parse("# only a comment\n\n")

        assertTrue(parsed.isUsable)
        assertTrue(parsed.isEmpty)
    }
}
