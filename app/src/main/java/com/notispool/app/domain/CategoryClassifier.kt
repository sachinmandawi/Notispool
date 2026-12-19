package com.notispool.app.domain

object CategoryClassifier {
    const val CHAT = "chat"
    const val FINANCE = "finance"
    const val PROMO = "promo"
    const val SOCIAL = "social"
    const val SYSTEM = "system"

    private val WHITESPACE_REGEX = Regex("\\s+")

    private val financeTokens = listOf(
        "upi", "debited", "credited", "₹", "inr", "rs.", "rs ", "bank", "a/c",
        "account", "txn", "transaction", "refund", "payment", "paid", "received",
        "invoice", "bill due", "emi", "card ending"
    )

    private val promoTokens = listOf(
        "% off", "flat ", "coupon", "cashback", "sale", "deal", "limited time",
        "order now", "use code", "promo", "offer", "discount", "free delivery",
        "cravings", "flash sale", "ends tonight"
    )

    private val socialTokens = listOf(
        "liked your", "commented", "mentioned you", "started following", "tagged you",
        "reel", "story", "new post", "friend request", "reaction", "subscriber"
    )

    fun classify(packageName: String, text: String, isChat: Boolean): String {
        val lower = text.lowercase()
        val pkg = packageName.lowercase()

        if (financeTokens.any { lower.contains(it) }) return FINANCE
        if (isChat) return CHAT
        if (promoTokens.any { lower.contains(it) } ||
            pkg.contains("swiggy") || pkg.contains("zomato") ||
            pkg.contains("myntra") || pkg.contains("flipkart") ||
            pkg.contains("amazon") || pkg.contains("blinkit")
        ) return PROMO
        if (socialTokens.any { lower.contains(it) } ||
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
        val haystack = "$title $text".lowercase().replace(WHITESPACE_REGEX, " ")
        return terms.firstOrNull { term ->
            val clean = term.trim().replace(WHITESPACE_REGEX, " ").lowercase()
            clean.isNotEmpty() && haystack.contains(clean)
        }
    }
}
