package online.educoreng.educore.presentation

internal fun firstNameGreeting(greeting: String, fullName: String, fallback: String = greeting): String {
    val name = fullName.trim().takeWhile { !it.isWhitespace() }
    return if (name.isEmpty()) fallback else "$greeting, $name"
}
