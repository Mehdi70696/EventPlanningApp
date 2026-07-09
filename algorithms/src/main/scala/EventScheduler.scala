package algorithms

import java.time.{LocalDate, LocalTime}

/** A request to schedule one event: what venue it wants, when, for how long,
  * and how many people it needs to hold. Mirrors the Kotlin `Event`/`Venue`
  * domain classes but stays independent of them (see note in SlotFinder.scala).
  */
final case class SchedulableEvent(
    id: String,
    title: String,
    preferredVenueId: String,
    date: LocalDate,
    time: LocalTime,
    durationMinutes: Int,
    requiredCapacity: Int
)

final case class ScheduledEvent(event: SchedulableEvent, venue: VenueSlot, date: LocalDate, time: LocalTime) {
  def endTime: LocalTime = time.plusMinutes(event.durationMinutes.toLong)
}

/** Builds a conflict-free schedule from a list of events and available venues.
  *
  * "Conflict" = two events in the *same venue* with *overlapping* time
  * windows on the *same day*. Two events in different venues never conflict.
  *
  * Strategy (functional, immutable state threaded through a fold):
  *   1. Process events in a stable order (earliest requested date/time first).
  *   2. For each event, try its preferred venue/date/time.
  *   3. If that slot overlaps an already-scheduled booking in that venue,
  *      fall back to [[SlotFinder.findFirstAvailableSlot]] to find the next
  *      free venue/date combination that meets the capacity requirement.
  *   4. Accumulate the result as an immutable list; no event's original
  *      request is ever mutated.
  */
object EventScheduler {

  private def overlaps(aStart: LocalTime, aEnd: LocalTime, bStart: LocalTime, bEnd: LocalTime): Boolean =
    aStart.isBefore(bEnd) && bStart.isBefore(aEnd)

  def buildSchedule(
      events: Seq[SchedulableEvent],
      venues: Seq[VenueSlot]
  ): (Seq[ScheduledEvent], Seq[SchedulableEvent]) = {

    val ordered = events.sortBy(e => (e.date.toEpochDay, e.time.toSecondOfDay))

    val initial: (Seq[ScheduledEvent], Seq[SchedulableEvent]) = (Seq.empty, Seq.empty)

    ordered.foldLeft(initial) { case ((scheduled, unresolved), ev) =>
      val preferredVenue = venues.find(_.venueId == ev.preferredVenueId)

      def conflictsWith(candidateVenueId: String, date: LocalDate, start: LocalTime): Boolean = {
        val end = start.plusMinutes(ev.durationMinutes.toLong)
        scheduled.exists { s =>
          s.venue.venueId == candidateVenueId &&
          s.date == date &&
          overlaps(s.time, s.endTime, start, end)
        }
      }

      val fitsPreferred = preferredVenue.exists(v => v.capacity >= ev.requiredCapacity) &&
        !conflictsWith(ev.preferredVenueId, ev.date, ev.time)

      if (fitsPreferred) {
        (scheduled :+ ScheduledEvent(ev, preferredVenue.get, ev.date, ev.time), unresolved)
      } else {
        val bookings = scheduled.map(s => BookedSlot(s.venue.venueId, s.date))
        SlotFinder.findFirstAvailableSlot(venues, bookings, ev.requiredCapacity, ev.date) match {
          case Some((venue, date)) =>
            (scheduled :+ ScheduledEvent(ev, venue, date, ev.time), unresolved)
          case None =>
            (scheduled, unresolved :+ ev)
        }
      }
    }
  }
}
