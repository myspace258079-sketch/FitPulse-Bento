package com.fitpulse.bento.ui

enum class GreetingTimeOfDay(val english: String, val marathi: String) {
    MORNING("Good Morning", "शुभ सकाळ"),
    AFTERNOON("Good Afternoon", "शुभ दुपार"),
    EVENING("Good Evening", "शुभ संध्याकाळ"),
    NIGHT("Good Night", "शुभ रात्री")
}

object GreetingResolver {
    fun resolve(hour: Int, minute: Int = 0): GreetingTimeOfDay {
        require(hour in 0..23) { "Hour must be between 0 and 23." }
        require(minute in 0..59) { "Minute must be between 0 and 59." }
        return when (hour) {
            in 5..11 -> GreetingTimeOfDay.MORNING
            in 12..16 -> GreetingTimeOfDay.AFTERNOON
            in 17..20 -> GreetingTimeOfDay.EVENING
            else -> GreetingTimeOfDay.NIGHT
        }
    }
}
