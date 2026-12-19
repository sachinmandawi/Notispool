package com.notispool.app.domain

object CategoryClassifier {
    const val CHAT = "chat"
    const val FINANCE = "finance"
    const val PROMO = "promo"
    const val SOCIAL = "social"
    const val SYSTEM = "system"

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

    fun matchKeyword(title: String, text: String, keywords: List<String>): String? {
        if (keywords.isEmpty()) return null
        val haystack = "$title $text".lowercase()
        return keywords.firstOrNull { kw ->
            val clean = kw.trim().lowercase()
            clean.isNotEmpty() && haystack.contains(clean)
        }
    }
}
