package domain

/**
 * Represents a physical location where an Event can be held.
 *
 * Kept immutable (val properties) so Venue instances can be safely shared
 * between the domain layer, the persistence layer, and the Scala algorithms
 * module without defensive copying.
 */
data class Venue(
    val id: String,
    val name: String,
    val location: String,
    val capacity: Int
) {
    init {
        require(name.isNotBlank()) { "Venue name must not be blank" }
        require(capacity > 0) { "Venue capacity must be positive" }
    }
}
