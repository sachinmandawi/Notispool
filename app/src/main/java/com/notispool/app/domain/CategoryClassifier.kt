package com.notispool.app.domain

object CategoryClassifier {
    const val CHAT = "chat"
    const val FINANCE = "finance"
    const val PROMO = "promo"
    const val SOCIAL = "social"
    const val SYSTEM = "system"

    val ALL_CATEGORIES = setOf(CHAT, FINANCE, PROMO, SOCIAL, SYSTEM)

    private val WHITESPACE_REGEX = Regex("\\s+")
    private val WORD_CHAR_REGEX = Regex("[\\p{L}\\p{N}]")
    private val RS_AMOUNT_REGEX = Regex("(?<![\\p{L}\\p{N}])rs\\s+\\d")
    private val termRegexCache = java.util.concurrent.ConcurrentHashMap<String, Regex>()

    private val financeRegexes = listOf(
        "upi", "debited", "credited", "inr", "bank", "account", "txn",
        "transaction", "refund", "payment", "paid", "received", "invoice",
        "bill due", "emi", "card ending"
    ).map(::compileBoundaryRegex)

    private val financeLiterals = listOf("₹", "a/c", "rs.", "rs ")

    private val promoRegexes = listOf(
        "coupon", "cashback", "sale", "deal", "limited time", "order now",
        "use code", "promo", "offer", "discount", "free delivery",
        "cravings", "flash sale", "ends tonight", "flat"
    ).map(::compileBoundaryRegex)

    private val promoLiterals = listOf("% off")

    private val socialRegexes = listOf(
        "liked your", "commented", "mentioned you", "started following",
        "tagged you", "reel", "story", "new post", "friend request",
        "reaction", "subscriber"
    ).map(::compileBoundaryRegex)

    private fun compileBoundaryRegex(token: String): Regex {
        val clean = token.trim()
        termRegexCache[clean]?.let { return it }
        if (termRegexCache.size >= 256) termRegexCache.clear()
        return termRegexCache.getOrPut(clean) {
            val pattern = Regex.escape(clean)
            Regex("(?<![\\p{L}\\p{N}])$pattern(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
        }
    }

    private fun matchesFinance(lower: String): Boolean {
        if (financeLiterals.any { token ->
                if (token == "rs ") RS_AMOUNT_REGEX.containsMatchIn(lower)
                else lower.contains(token)
            }
        ) return true
        return financeRegexes.any { it.containsMatchIn(lower) }
    }

    fun classify(packageName: String, text: String, isChat: Boolean): String {
        val lower = text.lowercase()
        val pkg = packageName.lowercase()

        if (matchesFinance(lower)) return FINANCE
        if (isChat) return CHAT
        if (promoLiterals.any { lower.contains(it) } ||
            promoRegexes.any { it.containsMatchIn(lower) } ||
            pkg.contains("swiggy") || pkg.contains("zomato") ||
            pkg.contains("myntra") || pkg.contains("flipkart") ||
            pkg.contains("amazon") || pkg.contains("blinkit")
        ) return PROMO
        if (socialRegexes.any { it.containsMatchIn(lower) } ||
            pkg.contains("instagram") || pkg.contains("facebook") ||
            pkg.contains("twitter") || pkg.contains("reddit") || pkg.contains("youtube")
        ) return SOCIAL
        return SYSTEM
    }

    /** Splits user input on commas or newlines, normalizes spaces, and drops < 2 char terms. */
    fun parseTerms(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return raw.split(',', '\n')
            .map { it.trim().replace(WHITESPACE_REGEX, " ").lowercase() }
            .filter { it.length >= 2 }
            .distinct()
    }

    fun matchKeyword(title: String, text: String, keywords: List<String>): String? =
        findMatchedTerm(title, text, keywords)

    fun matchIgnoredWord(title: String, text: String, ignoredWords: List<String>): String? =
        findMatchedTerm(title, text, ignoredWords)

    private fun findMatchedTerm(title: String, text: String, terms: List<String>): String? {
        if (terms.isEmpty()) return null
        val normTitle = title.lowercase().replace(WHITESPACE_REGEX, " ").trim()
        val normText = text.lowercase().replace(WHITESPACE_REGEX, " ").trim()
        return terms.firstOrNull { term ->
            val clean = term.trim().replace(WHITESPACE_REGEX, " ").lowercase()
            if (clean.isEmpty()) return@firstOrNull false
            val startsWord = WORD_CHAR_REGEX.matches(clean.first().toString())
            val endsWord = WORD_CHAR_REGEX.matches(clean.last().toString())
            if (startsWord && endsWord) {
                val regex = compileBoundaryRegex(clean)
                regex.containsMatchIn(normTitle) || regex.containsMatchIn(normText)
            } else {
                normTitle.contains(clean) || normText.contains(clean)
            }
        }
    }
}
