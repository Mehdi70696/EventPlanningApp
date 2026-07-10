package gui

import algorithms.BookedSlot
import algorithms.SchedulableEvent
import algorithms.SchedulerBridge
import algorithms.VenueSlot
import domain.DuplicateRegistrationException
import domain.Event
import domain.EventFullException
import domain.EventPlanner
import domain.Participant
import domain.Venue
import persistence.FileEventStore
import java.awt.BorderLayout
import java.awt.GridLayout
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import javax.swing.*
import javax.swing.table.DefaultTableModel

/**
 * Swing desktop GUI. This class only handles presentation and user input --
 * every business rule (capacity checks, duplicate registration, id
 * generation) lives in the domain layer, so this file is thin and easy to
 * replace with a different UI toolkit (e.g. JavaFX, Compose) later.
 */
class MainApp : JFrame("Event Planner") {

    private val planner = EventPlanner()
    private val store = FileEventStore(File("event_data.txt"))

    private val venueTableModel = DefaultTableModel(arrayOf("Name", "Location", "Capacity"), 0)
    private val eventTableModel = DefaultTableModel(arrayOf("Title", "Date", "Time", "Venue", "Registered"), 0)
    private val participantTableModel = DefaultTableModel(arrayOf("Name", "Email"), 0)

    // Combo boxes that list venues/participants/events. Kept as fields (rather
    // than locals inside their tab-builder functions) so refreshAllTables()
    // can keep them in sync with the domain model no matter which tab is
    // currently visible.
    private val eventVenueCombo = JComboBox<String>()
    private val registerParticipantCombo = JComboBox<String>()
    private val registerEventCombo = JComboBox<String>()

    init {
        store.load(planner)

        defaultCloseOperation = EXIT_ON_CLOSE
        setSize(900, 600)
        setLocationRelativeTo(null)

        val tabs = JTabbedPane()
        tabs.addTab("Venues", buildVenuesTab())
        tabs.addTab("Events", buildEventsTab())
        tabs.addTab("Participants", buildParticipantsTab())
        tabs.addTab("Register", buildRegisterTab())
        tabs.addTab("Scheduling", buildSchedulingTab())
        add(tabs)

        addWindowListener(object : java.awt.event.WindowAdapter() {
            override fun windowClosing(e: java.awt.event.WindowEvent) {
                store.save(planner)
            }
        })

        refreshAllTables()
    }

    // ---------- Venues ----------
    private fun buildVenuesTab(): JPanel {
        val panel = JPanel(BorderLayout())
        val table = JTable(venueTableModel)
        panel.add(JScrollPane(table), BorderLayout.CENTER)

        val form = JPanel(GridLayout(0, 2, 4, 4))
        val nameField = JTextField()
        val locationField = JTextField()
        val capacityField = JTextField()
        form.add(JLabel("Name")); form.add(nameField)
        form.add(JLabel("Location")); form.add(locationField)
        form.add(JLabel("Capacity")); form.add(capacityField)

        val addButton = JButton("Add Venue")
        addButton.addActionListener {
            try {
                planner.addVenue(nameField.text, locationField.text, capacityField.text.trim().toInt())
                nameField.text = ""; locationField.text = ""; capacityField.text = ""
                refreshAllTables()
            } catch (ex: Exception) {
                JOptionPane.showMessageDialog(this, ex.message, "Could not add venue", JOptionPane.ERROR_MESSAGE)
            }
        }

        val bottom = JPanel(BorderLayout())
        bottom.add(form, BorderLayout.CENTER)
        bottom.add(addButton, BorderLayout.SOUTH)
        panel.add(bottom, BorderLayout.SOUTH)
        return panel
    }

    // ---------- Events ----------
    private fun buildEventsTab(): JPanel {
        val panel = JPanel(BorderLayout())
        val table = JTable(eventTableModel)
        panel.add(JScrollPane(table), BorderLayout.CENTER)

        val form = JPanel(GridLayout(0, 2, 4, 4))
        val titleField = JTextField()
        val dateField = JTextField("2026-08-01")
        val timeField = JTextField("09:00")
        val venueCombo = eventVenueCombo
        val descriptionField = JTextField()

        form.add(JLabel("Title")); form.add(titleField)
        form.add(JLabel("Date (yyyy-mm-dd)")); form.add(dateField)
        form.add(JLabel("Time (HH:mm)")); form.add(timeField)
        form.add(JLabel("Venue")); form.add(venueCombo)
        form.add(JLabel("Description")); form.add(descriptionField)

        val addButton = JButton("Create Event")
        addButton.addActionListener {
            try {
                val venue = venueByName(venueCombo.selectedItem as? String)
                    ?: throw IllegalStateException("Add a venue first")
                planner.createEvent(
                    title = titleField.text,
                    date = LocalDate.parse(dateField.text.trim()),
                    time = LocalTime.parse(timeField.text.trim()),
                    venueId = venue.id,
                    description = descriptionField.text
                )
                titleField.text = ""; descriptionField.text = ""
                refreshAllTables()
            } catch (ex: Exception) {
                JOptionPane.showMessageDialog(this, ex.message, "Could not create event", JOptionPane.ERROR_MESSAGE)
            }
        }

        val bottom = JPanel(BorderLayout())
        bottom.add(form, BorderLayout.CENTER)
        bottom.add(addButton, BorderLayout.SOUTH)
        panel.add(bottom, BorderLayout.SOUTH)
        return panel
    }

    // ---------- Participants ----------
    private fun buildParticipantsTab(): JPanel {
        val panel = JPanel(BorderLayout())
        val table = JTable(participantTableModel)
        panel.add(JScrollPane(table), BorderLayout.CENTER)

        val form = JPanel(GridLayout(0, 2, 4, 4))
        val nameField = JTextField()
        val emailField = JTextField()
        form.add(JLabel("Name")); form.add(nameField)
        form.add(JLabel("Email")); form.add(emailField)

        val addButton = JButton("Add Participant")
        addButton.addActionListener {
            try {
                planner.addParticipant(nameField.text, emailField.text)
                nameField.text = ""; emailField.text = ""
                refreshAllTables()
            } catch (ex: Exception) {
                JOptionPane.showMessageDialog(this, ex.message, "Could not add participant", JOptionPane.ERROR_MESSAGE)
            }
        }

        val bottom = JPanel(BorderLayout())
        bottom.add(form, BorderLayout.CENTER)
        bottom.add(addButton, BorderLayout.SOUTH)
        panel.add(bottom, BorderLayout.SOUTH)
        return panel
    }

    // ---------- Register participant onto event ----------
    private fun buildRegisterTab(): JPanel {
        val panel = JPanel(BorderLayout())
        val form = JPanel(GridLayout(0, 2, 4, 4))
        val participantCombo = registerParticipantCombo
        val eventCombo = registerEventCombo
        form.add(JLabel("Participant")); form.add(participantCombo)
        form.add(JLabel("Event")); form.add(eventCombo)

        val registerButton = JButton("Register")
        registerButton.addActionListener {
            try {
                val participant = planner.allParticipants()
                    .find { it.name == participantCombo.selectedItem } ?: return@addActionListener
                val event = planner.allEvents()
                    .find { it.title == eventCombo.selectedItem } ?: return@addActionListener
                planner.registerParticipant(participant.id, event.id)
                refreshAllTables()
                JOptionPane.showMessageDialog(this, "Registered ${participant.name} for ${event.title}")
            } catch (ex: EventFullException) {
                JOptionPane.showMessageDialog(this, ex.message, "Event full", JOptionPane.WARNING_MESSAGE)
            } catch (ex: DuplicateRegistrationException) {
                JOptionPane.showMessageDialog(this, ex.message, "Already registered", JOptionPane.WARNING_MESSAGE)
            } catch (ex: Exception) {
                JOptionPane.showMessageDialog(this, ex.message, "Could not register", JOptionPane.ERROR_MESSAGE)
            }
        }

        panel.add(form, BorderLayout.CENTER)
        panel.add(registerButton, BorderLayout.SOUTH)
        return panel
    }

    // ---------- Scheduling (calls into the Scala algorithms module) ----------
    private fun buildSchedulingTab(): JPanel {
        val panel = JPanel(BorderLayout())
        val outputArea = JTextArea()
        outputArea.isEditable = false
        panel.add(JScrollPane(outputArea), BorderLayout.CENTER)

        // -- Find next available slot --
        val findForm = JPanel(GridLayout(0, 2, 4, 4))
        val sizeField = JTextField("20")
        val fromDateField = JTextField(LocalDate.now().toString())
        findForm.add(JLabel("Group size")); findForm.add(sizeField)
        findForm.add(JLabel("Earliest date (yyyy-mm-dd)")); findForm.add(fromDateField)

        val findButton = JButton("Find next available slot")
        findButton.addActionListener {
            try {
                val requiredSize = sizeField.text.trim().toInt()
                val earliestDate = LocalDate.parse(fromDateField.text.trim())

                val venueSlots: java.util.List<VenueSlot> =
                    planner.allVenues().map { VenueSlot(it.id, it.name, it.capacity) }.toCollection(ArrayList())
                val bookings: java.util.List<BookedSlot> =
                    planner.allEvents().map { BookedSlot(it.venue.id, it.date) }.toCollection(ArrayList())

                val result = SchedulerBridge.findFirstAvailableSlotJava(venueSlots, bookings, requiredSize, earliestDate, 365)
                outputArea.text = if (result.isPresent) {
                    val slot = result.get()
                    "Next available slot for $requiredSize people from $earliestDate:\n" +
                        "  Venue: ${slot.venueName()} (capacity ${slot.capacity()})\n" +
                        "  Date:  ${slot.date()}"
                } else {
                    "No available slot found for $requiredSize people within the search window."
                }
            } catch (ex: Exception) {
                JOptionPane.showMessageDialog(this, ex.message, "Could not find slot", JOptionPane.ERROR_MESSAGE)
            }
        }

        // -- Auto-schedule all events (conflict-free) --
        val scheduleButton = JButton("Build conflict-free schedule for all events")
        scheduleButton.addActionListener {
            try {
                val venueSlots: java.util.List<VenueSlot> =
                    planner.allVenues().map { VenueSlot(it.id, it.name, it.capacity) }.toCollection(ArrayList())
                val schedulable: java.util.List<SchedulableEvent> =
                    planner.allEvents().map {
                        SchedulableEvent(it.id, it.title, it.venue.id, it.date, it.time, 60, it.participants.size.coerceAtLeast(1))
                    }.toCollection(ArrayList())

                val scheduled = SchedulerBridge.buildScheduleJava(schedulable, venueSlots)
                val unresolved = SchedulerBridge.unresolvedJava(schedulable, venueSlots)

                val sb = StringBuilder("Conflict-free schedule:\n\n")
                scheduled.forEach { s ->
                    val dateChanged = s.date() != s.event().date()
                    val venueChanged = s.venue().venueId() != s.event().preferredVenueId()
                    sb.append("  ${s.event().title()} -> ${s.venue().venueName()} on ${s.date()} at ${s.time()}")
                    if (dateChanged || venueChanged) {
                        sb.append("  [moved from ${s.event().date()} to resolve a conflict]")
                    }
                    sb.append("\n")
                }
                if (!unresolved.isEmpty()) {
                    sb.append("\nCould not be scheduled (no suitable slot found):\n")
                    unresolved.forEach { e -> sb.append("  ${e.title()}\n") }
                }
                outputArea.text = sb.toString()
            } catch (ex: Exception) {
                JOptionPane.showMessageDialog(this, ex.message, "Could not build schedule", JOptionPane.ERROR_MESSAGE)
            }
        }

        val buttonRow = JPanel()
        buttonRow.add(findButton)
        buttonRow.add(scheduleButton)

        val bottom = JPanel(BorderLayout())
        bottom.add(findForm, BorderLayout.CENTER)
        bottom.add(buttonRow, BorderLayout.SOUTH)
        panel.add(bottom, BorderLayout.SOUTH)
        return panel
    }

    // ---------- helpers ----------
    private fun venueByName(name: String?): Venue? = planner.allVenues().find { it.name == name }

    private fun refreshVenueCombo(combo: JComboBox<String>) {
        combo.removeAllItems()
        planner.allVenues().forEach { combo.addItem(it.name) }
    }

    private fun refreshParticipantCombo(combo: JComboBox<String>) {
        combo.removeAllItems()
        planner.allParticipants().forEach { combo.addItem(it.name) }
    }

    private fun refreshEventCombo(combo: JComboBox<String>) {
        combo.removeAllItems()
        planner.allEvents().forEach { combo.addItem(it.title) }
    }

    private fun refreshAllTables() {
        venueTableModel.rowCount = 0
        planner.allVenues().forEach { v ->
            venueTableModel.addRow(arrayOf(v.name, v.location, v.capacity))
        }

        eventTableModel.rowCount = 0
        planner.allEvents().forEach { e: Event ->
            eventTableModel.addRow(
                arrayOf(e.title, e.date.toString(), e.time.toString(), e.venue.name, "${e.participants.size}/${e.venue.capacity}")
            )
        }

        participantTableModel.rowCount = 0
        planner.allParticipants().forEach { p: Participant ->
            participantTableModel.addRow(arrayOf(p.name, p.email))
        }

        refreshVenueCombo(eventVenueCombo)
        refreshParticipantCombo(registerParticipantCombo)
        refreshEventCombo(registerEventCombo)
    }
}

fun main() {
    SwingUtilities.invokeLater {
        MainApp().isVisible = true
    }
}
