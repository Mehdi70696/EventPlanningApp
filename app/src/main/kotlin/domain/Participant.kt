package domain

/**
 * A person registered to attend one or more Events.
 */
data class Participant(
    val id: String,
    val name: String,
    val email: String
) {
    init {
        require(name.isNotBlank()) { "Participant name must not be blank" }
        require(email.contains("@")) { "Participant email looks invalid: $email" }
    }
}
