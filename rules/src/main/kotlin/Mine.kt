package rules

// What a rule gives back: Allowed, or NotAllowed with the sentence that says why.
sealed class RuleResult
data object Allowed : RuleResult()
data class NotAllowed(val why: String) : RuleResult()

// Two solved examples, about things that aren't in your app. Your app never calls them.

// A rule. How many books can one person borrow? A number goes in, Allowed or NotAllowed comes back.
fun checkLoan(booksOut: Int): RuleResult {
    if (booksOut >= 5) return NotAllowed("That's 5 already. Bring one back first.")
    return Allowed
}

// A status. How much water today? A number goes in, one of three labels comes back.
fun waterLabel(glasses: Int): String {
    if (glasses >= 8) return "Plenty"
    if (glasses >= 4) return "Halfway"
    return "Thirsty"
}

// S10 step 3: copy the one that fits your feature, paste it here and make the copy yours.
