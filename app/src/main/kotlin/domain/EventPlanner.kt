package domain

import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

/**
 * Aggregate root / facade for the whole domain model.
 *
 * This is the single object the UI layer talks to. It owns the collections of
 * venues, events and participants and is responsible for all business rules
 * that span multiple entities (e.g. "you can't create an event without a
 * registered venue"). Keeping this logic out of the GUI classes means the
 * GUI, persistence and algorithms layers can all change independently
 * (low coupling, high cohesion).
 */
class EventPlanner {
    private val venues = mutableMapOf<String, Venue>()
    private val events = mutableMapOf<String, Event>()
    private val participants = mutableMapOf<String, Participant>()

    fun allVenues(): List<Venue> = venues.values.toList()
    fun allEvents(): List<Event> = events.values.toList()
    fun allParticipants(): List<Participant> = participants.values.toList()

    fun addVenue(name: String, location: String, capacity: Int): Venue {
        val venue = Venue(id = newId(), name = name, location = location, capacity = capacity)
        venues[venue.id] = venue
        return venue
    }

    fun createEvent(
        title: String,
        date: LocalDate,
        time: LocalTime,
        venueId: String,
        description: String = ""
    ): Event {
        val venue = venues[venueId] ?: throw NoSuchElementException("Unknown venue id: $venueId")
        val event = Event(id = newId(), title = title, date = date, time = time, venue = venue, description = description)
        events[event.id] = event
        return event
    }

    fun addParticipant(name: String, email: String): Participant {
        val participant = Participant(id = newId(), name = name, email = email)
        participants[participant.id] = participant
        return participant
    }

    /** Registers an existing participant onto an existing event, enforcing capacity. */
    fun registerParticipant(participantId: String, eventId: String) {
        val event = events[eventId] ?: throw NoSuchElementException("Unknown event id: $eventId")
        val participant = participants[participantId] ?: throw NoSuchElementException("Unknown participant id: $participantId")
        event.register(participant)
    }

    fun removeEvent(eventId: String) {
        events.remove(eventId)
    }

    /** Replaces the current in-memory state, used when loading from persistence. */
    fun restoreState(venues: List<Venue>, events: List<Event>, participants: List<Participant>) {
        this.venues.clear(); venues.forEach { this.venues[it.id] = it }
        this.participants.clear(); participants.forEach { this.participants[it.id] = it }
        this.events.clear(); events.forEach { this.events[it.id] = it }
    }

    private fun newId(): String = UUID.randomUUID().toString()
}
