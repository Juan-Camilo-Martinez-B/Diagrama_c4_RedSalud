package com.redsaludandina.identity.internal.application.command;

import com.redsaludandina.identity.internal.application.port.UserRepository;
import com.redsaludandina.identity.internal.domain.model.AccessDecision;
import com.redsaludandina.identity.internal.domain.model.ClinicalResource;
import com.redsaludandina.identity.internal.domain.service.AccessPolicy;
import com.redsaludandina.shared.application.ForbiddenAccessException;
import com.redsaludandina.shared.application.UnitOfWork;
import com.redsaludandina.shared.application.cqrs.CommandHandler;
import com.redsaludandina.shared.application.messaging.OutboxRecorder;
import com.redsaludandina.shared.domain.Require;
import com.redsaludandina.shared.event.AccessDenied;
import java.time.Clock;
import java.util.List;

/**
 * Evalúa la política de acceso; si niega, registra {@link AccessDenied} en el outbox y falla.
 *
 * Interactúa con: UserRepository (JpaUserRepository → identity.user_account), AccessPolicy (servicio de
 * dominio), UnitOfWork, OutboxRecorder (identity.outbox) y Clock. Se cablea en IdentityConfiguration.
 */
public final class AuthorizeAccessHandler implements CommandHandler<AuthorizeAccessCommand> {

    private final UserRepository users;
    private final AccessPolicy policy;
    private final UnitOfWork unitOfWork;
    private final OutboxRecorder outbox;
    private final Clock clock;

    public AuthorizeAccessHandler(UserRepository users, AccessPolicy policy, UnitOfWork unitOfWork,
                                  OutboxRecorder outbox, Clock clock) {
        this.users = Require.notNull(users, "users");
        this.policy = Require.notNull(policy, "policy");
        this.unitOfWork = Require.notNull(unitOfWork, "unitOfWork");
        this.outbox = Require.notNull(outbox, "outbox");
        this.clock = Require.notNull(clock, "clock");
    }

    /**
     * La transacción ({@code unitOfWork.call}) se CONFIRMA antes de lanzar la excepción: por eso el
     * AccessDenied queda guardado en el outbox aunque la respuesta sea 403 (auditoría demostrable,
     * ADR-004).
     */
    @Override
    public void handle(AuthorizeAccessCommand command) {
        Require.notNull(command, "command");
        AccessDecision decision = unitOfWork.call(() -> decide(command));
        if (!decision.allowed()) {
            throw new ForbiddenAccessException(decision.reason());
        }
    }

    /**
     * Arma el recurso, evalúa la política y, si niega, registra el evento AccessDenied (lo consumirá
     * insights). Corre dentro de la unidad de trabajo.
     */
    private AccessDecision decide(AuthorizeAccessCommand command) {
        ClinicalResource resource = new ClinicalResource(command.resource(), command.patientId(), command.centerId(),
                command.specialty());
        String userId = Require.text(command.userId(), "userId");
        AccessDecision decision = policy.evaluate(users.findById(userId), resource);
        if (!decision.allowed()) {
            outbox.record(userId, List.of(new AccessDenied(userId, resource.reference(), decision.reason(),
                    clock.instant())));
        }
        return decision;
    }
}
