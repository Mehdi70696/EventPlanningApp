package persistence

import domain.Event
import domain.EventPlanner
import domain.Participant
import domain.Venue
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

/**
 * Simple flat-file implementation of [EventStore].
 *
 * Deliberately dependency-free (no external JSON library) so the project
 * builds offline with just the Kotlin standard library. The format is a
 * lightweight pipe-delimited text file with section headers:
 *
 *   #VENUES
 *   id|name|location|capacity
 *   #PARTICIPANTS
 *   id|name|email
 *   #EVENTS
 *   id|title|date|time|venueId|description|participantId,participantId,...
 *
 * Swapping this for a database-backed EventStore later only requires a new
 * class implementing [EventStore]; nothing in domain/ or gui/ has to change.
 */
class FileEventStore(private val file: File) : EventStore {

    override fun save(planner: EventPlanner) {
        val sb = StringBuilder()

        sb.appendLine("#VENUES")
        planner.allVenues().forEach { v ->
            sb.appendLine(listOf(v.id, v.name, v.location, v.capacity).joinToString("|"))
        }

        sb.appendLine("#PARTICIPANTS")
        planner.allParticipants().forEach { p ->
            sb.appendLine(listOf(p.id, p.name, p.email).joinToString("|"))
        }

        sb.appendLine("#EVENTS")
        planner.allEvents().forEach { e ->
            val participantIds = e.participants.joinToString(",") { it.id }
            sb.appendLine(
                listOf(e.id, e.title, e.date, e.time, e.venue.id, e.description, participantIds)
                    .joinToString("|")
            )
        }

        file.parentFile?.mkdirs()
        file.writeText(sb.toString())
    }

    override fun load(planner: EventPlanner) {
        if (!file.exists()) return

        val venues = mutableListOf<Venue>()
        val participants = mutableListOf<Participant>()
        val events = mutableListOf<Event>()
        val venuesById = mutableMapOf<String, Venue>()
        val participantsById = mutableMapOf<String, Participant>()

        var section = ""
        file.readLines().forEach { line ->
            if (line.isBlank()) return@forEach
            if (line.startsWith("#")) {
                section = line
                return@forEach
            }
            val parts = line.split("|")
            when (section) {
                "#VENUES" -> {
                    val v = Venue(parts[0], parts[1], parts[2], parts[3].toInt())
                    venues.add(v); venuesById[v.id] = v
                }
                "#PARTICIPANTS" -> {
                    val p = Participant(parts[0], parts[1], parts[2])
                    participants.add(p); participantsById[p.id] = p
                }
                "#EVENTS" -> {
                    val venue = venuesById[parts[4]] ?: return@forEach
                    val event = Event(
                        id = parts[0],
                        title = parts[1],
                        date = LocalDate.parse(parts[2]),
                        time = LocalTime.parse(parts[3]),
                        venue = venue,
                        description = parts.getOrElse(5) { "" }
                    )
                    val participantIds = parts.getOrElse(6) { "" }
                    if (participantIds.isNotBlank()) {
                        participantIds.split(",").forEach { pid ->
                            participantsById[pid]?.let { event.register(it) }
                        }
                    }
                    events.add(event)
                }
            }
        }

        planner.restoreState(venues, events, participants)
    }
}
