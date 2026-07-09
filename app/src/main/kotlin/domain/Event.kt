package domain

import java.time.LocalDate
import java.time.LocalTime

/** Thrown when a registration would exceed the venue's capacity. */
class EventFullException(eventTitle: String, capacity: Int) :
    RuntimeException("Event '$eventTitle' is full (capacity: $capacity)")

/** Thrown when the same participant tries to register twice for the same event. */
class DuplicateRegistrationException(participantName: String, eventTitle: String) :
    RuntimeException("'$participantName' is already registered for '$eventTitle'")

/**
 * Core domain entity representing a plannable event (workshop, festival, conference, etc).
 *
 * All registration/capacity logic lives here rather than in the GUI layer, so the
 * rule "cannot exceed venue capacity" is enforced no matter which UI or persistence
 * mechanism calls into it (separation of concerns).
 */
class Event(
    val id: String,
    var title: String,
    var date: LocalDate,
    var time: LocalTime,
    var venue: Venue,
    var description: String = ""
) {
    private val _participants = mutableListOf<Participant>()
    val participants: List<Participant> get() = _participants.toList()

    val remainingCapacity: Int get() = venue.capacity - _participants.size
    val isFull: Boolean get() = remainingCapacity <= 0

    /**
     * Registers a participant, enforcing the venue capacity limit and preventing
     * duplicate registrations. Throws rather than silently failing so callers
     * (GUI, tests) can decide how to surface the problem to the user.
     */
    fun register(participant: Participant) {
        if (_participants.any { it.id == participant.id }) {
            throw DuplicateRegistrationException(participant.name, title)
        }
        if (isFull) {
            throw EventFullException(title, venue.capacity)
        }
        _participants.add(participant)
    }

    fun unregister(participantId: String): Boolean =
        _participants.removeIf { it.id == participantId }

    override fun toString(): String =
        "$title @ ${venue.name} on $date $time (${_participants.size}/${venue.capacity})"
}
