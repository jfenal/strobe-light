package org.fenal.strobelight

private val FREQUENCY_INPUT_REGEX = Regex("""^(\d{1,3})(\.(\d+))?$""")

fun parseFrequencyInput(text: String): TargetFrequency? {
    val match = FREQUENCY_INPUT_REGEX.matchEntire(text.trim()) ?: return null
    val unitsHz = match.groupValues[1].toIntOrNull() ?: return null
    val fractional = match.groupValues[3]
    val hundredthsHz = if (fractional.isEmpty()) 0 else fractional.take(2).padEnd(2, '0').toInt()
    return try {
        TargetFrequency(unitsHz, hundredthsHz)
    } catch (e: IllegalArgumentException) {
        null
    }
}
