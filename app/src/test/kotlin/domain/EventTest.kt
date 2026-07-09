package domain

import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class EventTest {

    private fun sampleEvent(capacity: Int = 2): Event {
        val venue = Venue("v1", "Hall A", "Main Street", capacity)
        return Event("e1", "Kotlin Workshop", LocalDate.of(2026, 8, 1), LocalTime.of(9, 0), venue)
    }

    @Test
    fun `registering under capacity succeeds`() {
        val event = sampleEvent(capacity = 2)
        event.register(Participant("p1", "Alice", "alice@example.com"))
        assertEquals(1, event.participants.size)
        assertTrue(!event.isFull)
    }

    @Test
    fun `registering beyond capacity throws`() {
        val event = sampleEvent(capacity = 1)
        event.register(Participant("p1", "Alice", "alice@example.com"))
        assertFailsWith<EventFullException> {
            event.register(Participant("p2", "Bob", "bob@example.com"))
        }
    }

    @Test
    fun `registering the same participant twice throws`() {
        val event = sampleEvent(capacity = 5)
        val alice = Participant("p1", "Alice", "alice@example.com")
        event.register(alice)
        assertFailsWith<DuplicateRegistrationException> {
            event.register(alice)
        }
    }

    @Test
    fun `unregister frees up a capacity slot`() {
        val event = sampleEvent(capacity = 1)
        val alice = Participant("p1", "Alice", "alice@example.com")
        event.register(alice)
        assertTrue(event.isFull)
        event.unregister(alice.id)
        assertTrue(!event.isFull)
    }
}
