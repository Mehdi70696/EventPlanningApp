package algorithms

import java.time.LocalDate
import java.util.{Optional, List => JList}
import scala.jdk.CollectionConverters._

/** Kotlin talks to Scala's `Seq`/`Option` awkwardly, so this object exposes
  * the same two algorithms using plain `java.util.List` / `java.util.Optional`
  * instead. All the actual logic still lives in SlotFinder/EventScheduler --
  * this is purely an adapter layer for JVM-language interop.
  */
object SchedulerBridge {

  final case class SlotResult(venueId: String, venueName: String, capacity: Int, date: LocalDate)

  def findFirstAvailableSlotJava(
      venues: JList[VenueSlot],
      bookings: JList[BookedSlot],
      requiredSize: Int,
      earliestDate: LocalDate,
      searchWindowDays: Int
  ): Optional[SlotResult] = {
    val result = SlotFinder.findFirstAvailableSlot(
      venues.asScala.toSeq,
      bookings.asScala.toSeq,
      requiredSize,
      earliestDate,
      searchWindowDays
    )
    result match {
      case Some((venue, date)) => Optional.of(SlotResult(venue.venueId, venue.venueName, venue.capacity, date))
      case None                => Optional.empty()
    }
  }

  def buildScheduleJava(
      events: JList[SchedulableEvent],
      venues: JList[VenueSlot]
  ): JList[ScheduledEvent] = {
    val (scheduled, _unresolved) = EventScheduler.buildSchedule(events.asScala.toSeq, venues.asScala.toSeq)
    scheduled.asJava
  }

  def unresolvedJava(
      events: JList[SchedulableEvent],
      venues: JList[VenueSlot]
  ): JList[SchedulableEvent] = {
    val (_scheduled, unresolved) = EventScheduler.buildSchedule(events.asScala.toSeq, venues.asScala.toSeq)
    unresolved.asJava
  }
}
