package com.hightemp.proxy_switcher_vpn.vpn.routing

import com.hightemp.proxy_switcher_vpn.R
import com.hightemp.proxy_switcher_vpn.i18n.UserText
import java.net.IDN
import java.util.Locale
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

/** A problem on one line of a domain list; [line] is 1-based, 0 for the whole list. */
data class DomainRuleError(val line: Int, val message: UserText)

/**
 * Matchers of one domain list, ready for sing-box. A list with [errors] is
 * not used for routing until the user fixes it.
 */
data class ParsedDomainList(
    /** Exact names (`full:`), sing-box `domain`. */
    val domains: List<String> = emptyList(),
    /** Name and subdomains (plain lines), sing-box `domain_suffix`. */
    val suffixes: List<String> = emptyList(),
    /** Substrings (`keyword:`), sing-box `domain_keyword`. */
    val keywords: List<String> = emptyList(),
    /** RE2 expressions (`regexp:`), sing-box `domain_regex`. */
    val regexes: List<String> = emptyList(),
    val errors: List<DomainRuleError> = emptyList()
) {
    val isUsable: Boolean
        get() = errors.isEmpty()

    val isEmpty: Boolean
        get() = domains.isEmpty() && suffixes.isEmpty() && keywords.isEmpty() && regexes.isEmpty()
}

/**
 * Parses domain list text. One rule per line:
 * - `example.com`, `.example.com`, `*.example.com` or `domain:example.com`:
 *   the name and its subdomains;
 * - `full:api.example.com`: only that name;
 * - `keyword:google`: names containing the text;
 * - `regexp:^cdn\d+\.example\.net$`: RE2 expression matched against the
 *   lower-case name.
 * `#` starts a comment; blank lines are ignored. Names are lower-cased and
 * IDN names are converted to punycode, as sing-box compares ASCII names.
 */
object DomainRuleParser {
    const val MAX_RULES = 5_000
    const val MAX_DOMAIN_LENGTH = 253
    const val MAX_REGEX_LENGTH = 1_000

    private val LABEL = Regex("[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?")
    private val KNOWN_PREFIXES = setOf("domain", "full", "keyword", "regexp")

    /** [maxRules] is lifted only for the built-in country lists. */
    fun parse(text: String, maxRules: Int = MAX_RULES): ParsedDomainList {
        val domains = LinkedHashSet<String>()
        val suffixes = LinkedHashSet<String>()
        val keywords = LinkedHashSet<String>()
        val regexes = LinkedHashSet<String>()
        val errors = mutableListOf<DomainRuleError>()
        var ruleCount = 0

        text.lineSequence().forEachIndexed { index, rawLine ->
            val lineNumber = index + 1
            val line = rawLine.substringBefore('#').trim()
            if (line.isEmpty()) return@forEachIndexed
            ruleCount++

            val prefix = line.substringBefore(':', missingDelimiterValue = "").lowercase(Locale.ROOT)
            val value = if (prefix.isEmpty()) line else line.substringAfter(':').trim()
            fun error(id: Int, vararg args: Any) {
                errors += DomainRuleError(lineNumber, UserText.of(id, lineNumber, *args))
            }

            when {
                prefix.isNotEmpty() && prefix !in KNOWN_PREFIXES ->
                    error(R.string.routing_rule_error_prefix, prefix)
                value.isEmpty() -> error(R.string.routing_rule_error_empty)
                prefix == "regexp" -> when (val problem = regexProblem(value)) {
                    null -> regexes += value
                    else -> error(problem)
                }
                prefix == "keyword" -> when {
                    value.length > MAX_DOMAIN_LENGTH -> error(R.string.routing_rule_error_too_long)
                    value.any { it.isWhitespace() } -> error(R.string.routing_rule_error_domain)
                    else -> keywords += toAscii(value) ?: value.lowercase(Locale.ROOT)
                }
                prefix == "full" -> when (val name = hostname(value)) {
                    null -> error(if (value.length > MAX_DOMAIN_LENGTH) R.string.routing_rule_error_too_long else R.string.routing_rule_error_domain)
                    else -> domains += name
                }
                else -> {
                    val bare = value.removePrefix("*.").removePrefix(".")
                    when (val name = hostname(bare)) {
                        null -> error(if (bare.length > MAX_DOMAIN_LENGTH) R.string.routing_rule_error_too_long else R.string.routing_rule_error_domain)
                        else -> suffixes += name
                    }
                }
            }
        }
        if (ruleCount > maxRules) {
            errors.add(0, DomainRuleError(0, UserText.of(R.string.routing_rule_error_too_many, maxRules)))
        }

        return ParsedDomainList(
            domains = domains.toList(),
            suffixes = suffixes.toList(),
            keywords = keywords.toList(),
            regexes = regexes.toList(),
            errors = errors
        )
    }

    /** Lower-case ASCII host name, or null when [value] is not a valid name. */
    private fun hostname(value: String): String? {
        val ascii = toAscii(value.removeSuffix(".")) ?: return null
        if (ascii.isEmpty() || ascii.length > MAX_DOMAIN_LENGTH) return null
        return ascii.takeIf { name -> name.split('.').all { LABEL.matches(it) } }
    }

    private fun toAscii(value: String): String? {
        return runCatching { IDN.toASCII(value, IDN.ALLOW_UNASSIGNED).lowercase(Locale.ROOT) }.getOrNull()
    }

    /**
     * Returns the message for a regular expression that Java cannot compile or
     * that uses constructs Go RE2 (sing-box) rejects, or null when it is usable.
     */
    private fun regexProblem(regex: String): Int? {
        if (regex.length > MAX_REGEX_LENGTH) return R.string.routing_rule_error_too_long
        try {
            Pattern.compile(regex)
        } catch (_: PatternSyntaxException) {
            return R.string.routing_rule_error_regex
        }
        return if (usesUnsupportedConstruct(regex)) R.string.routing_rule_error_regex_unsupported else null
    }

    /** Lookaround, atomic groups, backreferences and possessive quantifiers. */
    internal fun usesUnsupportedConstruct(regex: String): Boolean {
        var inClass = false
        var i = 0
        while (i < regex.length) {
            val c = regex[i]
            val next = regex.getOrNull(i + 1)
            when {
                c == '\\' -> {
                    if (!inClass && next != null && (next in '1'..'9' || next == 'k')) return true
                    i += 2
                    continue
                }
                inClass -> if (c == ']') inClass = false
                c == '[' -> {
                    inClass = true
                    // A leading `]` or `^]` is a literal inside the class.
                    if (next == '^') i++
                    if (regex.getOrNull(i + 1) == ']') i++
                }
                c == '(' && next == '?' -> {
                    val rest = regex.substring(i + 2)
                    if (rest.startsWith("=") || rest.startsWith("!") || rest.startsWith("<=") ||
                        rest.startsWith("<!") || rest.startsWith(">")
                    ) {
                        return true
                    }
                }
                (c == '*' || c == '+' || c == '?' || c == '}') && next == '+' -> return true
            }
            i++
        }
        return false
    }
}
