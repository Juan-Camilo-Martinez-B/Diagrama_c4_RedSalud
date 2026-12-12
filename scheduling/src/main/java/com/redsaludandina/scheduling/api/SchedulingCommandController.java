package com.redsaludandina.scheduling.api;

import com.redsaludandina.scheduling.internal.application.command.BookSlotCommand;
import com.redsaludandina.scheduling.internal.application.command.PublishSlotCommand;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.domain.ClinicalId;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lado de escritura de Agenda: cada endpoint despacha un comando y responde 204 sin cuerpo.
 *
 * CQRS lado comando: PublishSlotHandler y BookSlotHandler (cableados en SchedulingConfiguration).
 */
@RestController
@RequestMapping("/scheduling/slots")
public class SchedulingCommandController {

    private final CommandHandler<PublishSlotCommand> publishSlot;
    private final CommandHandler<BookSlotCommand> bookSlot;

    public SchedulingCommandController(CommandHandler<PublishSlotCommand> publishSlot,
                                       CommandHandler<BookSlotCommand> bookSlot) {
        this.publishSlot = publishSlot;
        this.bookSlot = bookSlot;
    }

    record PublishSlotRequest(String slotId, String specialistId, Instant start, Instant end) {
    }

    record BookSlotRequest(String bookingId, String patientId, String centerId) {
    }

    @PreAuthorize("hasAnyAuthority('GROUP_especialistas', 'GROUP_gestores-red')")
    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void publish(@RequestBody PublishSlotRequest request) {
        publishSlot.handle(new PublishSlotCommand(ClinicalId.of(request.slotId()), request.specialistId(),
                request.start(), request.end()));
    }

    /**
     * POST /scheduling/slots/{id}/bookings → BookSlotHandler (lock pesimista + SlotBooked al outbox).
     */
    @PreAuthorize("hasAnyAuthority('GROUP_medicos-rurales', 'GROUP_gestores-red')")
    @PostMapping("/{slotId}/bookings")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void book(@PathVariable String slotId, @RequestBody BookSlotRequest request) {
        bookSlot.handle(new BookSlotCommand(ClinicalId.of(slotId), ClinicalId.of(request.bookingId()),
                request.patientId(), request.centerId()));
    }
}
