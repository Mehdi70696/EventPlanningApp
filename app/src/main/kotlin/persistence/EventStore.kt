package persistence

import domain.EventPlanner

/**
 * Persistence abstraction. The GUI/domain layer only ever depends on this
 * interface, never on a concrete storage mechanism. Swapping the storage
 * medium (flat file today, a database tomorrow) means writing one new class
 * that implements this interface -- nothing else in the app changes.
 */
interface EventStore {
    fun save(planner: EventPlanner)
    fun load(planner: EventPlanner)
}
