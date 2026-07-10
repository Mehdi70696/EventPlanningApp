# Event Planning Application

A desktop event-planning app: create venues and events, register participants
(capacity-enforced), persist everything to disk, and use two Scala
algorithms to find open slots and build conflict-free schedules.

## Structure

```
EventPlanningApp/
├── app/                        Kotlin module (domain, persistence, GUI)
│   └── src/main/kotlin/
│       ├── domain/             Venue, Participant, Event, EventPlanner
│       ├── persistence/        EventStore interface + FileEventStore
│       └── gui/                MainApp.kt (Swing GUI, entry point)
│   └── src/test/kotlin/domain/ Unit tests for capacity/registration rules
├── algorithms/                 Scala module (functional algorithms)
│   └── src/main/scala/
│       ├── SlotFinder.scala        first available venue+date for a group size
│       └── EventScheduler.scala    conflict-free schedule builder
├── build.gradle.kts / settings.gradle.kts / */build.gradle.kts
└── docs/                       report goes here
```

## Design notes (for the report's reflection section)

- **Separation of concerns**: `domain/` has zero references to Swing or file
  I/O. The GUI only calls `EventPlanner` methods and reacts to exceptions;
  all business rules (capacity, duplicate registration) live in `Event`.
- **Persistence is swappable**: `gui/MainApp.kt` depends only on the
  `EventStore` interface, not on `FileEventStore` directly. Replacing the
  flat file with a database means writing one new class.
- **Kotlin ↔ Scala interop**: both are JVM languages, so the Kotlin `app`
  module can call `SlotFinder`/`EventScheduler` directly as ordinary JVM
  classes (see `algorithms` as a Gradle dependency of `app`). The Scala
  case classes (`VenueSlot`, `BookedSlot`, `SchedulableEvent`) are kept
  independent of the Kotlin domain classes on purpose, so the algorithms
  module has no compile dependency on `app` (avoids a circular dependency
  and keeps the algorithms independently testable).
- **Scala algorithms are pure/functional**: no `var`, no loops — built from
  `LazyList`, `filter`, `sortBy`, `fold`, and `Option`.

## Scheduling tab (Kotlin ↔ Scala interop)

A "Scheduling" tab in the GUI now calls straight into the Scala module:

- **Find next available slot** — enter a group size and earliest date, calls
  `SlotFinder.findFirstAvailableSlot` and shows the first venue/date that fits.
- **Build conflict-free schedule for all events** — snapshots every current
  event as a `SchedulableEvent` and calls `EventScheduler.buildSchedule`.
  Events whose original venue/date clash with another event are moved to the
  next free slot; the result is shown in a read-only preview (it does **not**
  overwrite the events in `EventPlanner` — that would be a reasonable next
  step, e.g. an "Apply schedule" button, but felt safer to preview-only for now).

Because Kotlin can't consume Scala's `Seq`/`Option` cleanly, there's a small
adapter, `algorithms/SchedulerBridge.scala`, that re-exposes both algorithms
using `java.util.List`/`java.util.Optional`. This is a common, deliberate
pattern for mixed-JVM-language projects — worth mentioning in the report as
a design decision, not an accident.

**Assumptions made** (state these in the report too):
- `Event` doesn't currently store a duration, so the scheduler assumes a
  fixed 60-minute slot for every event.
- Auto-scheduling treats each event's required capacity as its current
  number of registered participants (minimum 1), not the venue's full
  capacity — i.e. it's asking "does a venue exist that fits who's already
  signed up", not "does a venue exist as big as the original one".

## What's not yet done

- Part B report (checklist table, reflection/evaluation).
- An "Apply schedule" action that writes the auto-scheduled venue/date back
  onto the real `Event` objects (currently preview-only, see above).
- `.gitignore` / actual git repo init + first commit (item g in the brief).

- **Name-based lookups are ambiguous**: the Register tab's dropdowns (and
  venue lookup when creating an event) match by display name/title, not by
  ID. Two participants named "Alex Kim", or two events both called
  "Kickoff", can't be told apart by the GUI — whichever matches first wins.
  Fine for a small demo dataset, but a real fix means showing a disambiguated
  label (e.g. name + short ID) or backing the combo boxes with actual
  id-keyed items instead of plain strings.

## Known limitations

- **Persistence delimiter**: `FileEventStore` uses `|` to separate fields with
  no escaping. A venue name, participant name/email, or event title/description
  containing a literal `|` character will corrupt that line on save/load.
  Fine for normal use, but worth calling out rather than leaving undocumented
  — an escaping scheme (or switching to a real serialization format) would
  be the fix.
- **Combo box refresh (fixed)**: an earlier version of the GUI wired venue/
  participant/event dropdowns to `addPropertyChangeListener` on the JFrame,
  which does not fire on tab switches or data changes — so those dropdowns
  only ever populated once at startup. Fixed by making them instance fields
  refreshed centrally from `refreshAllTables()`, which already runs after
  every add/register action.

## Building & running

Requires JDK 17+ and internet access for Gradle to download dependencies
(Kotlin/Scala stdlib, Gradle wrapper) the first time.

```bash
# from the EventPlanningApp/ directory
gradle wrapper            # generates gradlew if you don't already have one
./gradlew :app:run        # launches the Swing GUI
./gradlew test            # runs the Kotlin unit tests
```

Data is saved to `event_data.txt` in the working directory on window close,
and reloaded automatically on next launch.
