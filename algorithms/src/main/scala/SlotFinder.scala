package algorithms

import java.time.LocalDate

/** Plain data carriers mirroring the Kotlin domain types, so this module has
  * no compile-time dependency on the Kotlin `app` module. Kotlin classes are
  * ordinary JVM classes and can call into this Scala code directly at
  * runtime; these case classes just keep the algorithms module self
  * contained and easy to unit test in isolation.
  */
final case class VenueSlot(venueId: String, venueName: String, capacity: Int)

final case class BookedSlot(venueId: String, date: LocalDate)

/** Finds the first available venue, from an earliest start date, that can
  * hold a given group size and is not already booked on that date.
  *
  * Implemented in the functional style: no mutable state, no loops -- just
  * a search over an (theoretically infinite) stream of candidate dates,
  * filtered/mapped with pure functions.
  */
object SlotFinder {

  /** @param venues        candidate venues
    * @param bookings      existing (venueId, date) bookings to avoid clashing with
    * @param requiredSize  minimum capacity needed
    * @param earliestDate  don't consider dates before this one
    * @param searchWindowDays how many days ahead to search before giving up
    * @return the first (venue, date) pair that satisfies capacity and has no clash
    */
  def findFirstAvailableSlot(
      venues: Seq[VenueSlot],
      bookings: Seq[BookedSlot],
      requiredSize: Int,
      earliestDate: LocalDate,
      searchWindowDays: Int = 365
  ): Option[(VenueSlot, LocalDate)] = {

    val bookedSet: Set[(String, LocalDate)] = bookings.map(b => (b.venueId, b.date)).toSet

    val eligibleVenues: Seq[VenueSlot] =
      venues.filter(_.capacity >= requiredSize).sortBy(_.capacity) // smallest suitable venue first

    val candidateDates: LazyList[LocalDate] =
      LazyList.iterate(earliestDate)(_.plusDays(1)).take(searchWindowDays)

    // Cartesian product of candidate dates x eligible venues, in date-major
    // order, so we always find the *earliest* possible slot first.
    val candidates: LazyList[(VenueSlot, LocalDate)] =
      for {
        date <- candidateDates
        venue <- LazyList.from(eligibleVenues)
      } yield (venue, date)

    candidates.find { case (venue, date) => !bookedSet.contains((venue.venueId, date)) }
  }
}
