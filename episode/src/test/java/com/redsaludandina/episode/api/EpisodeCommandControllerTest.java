package com.redsaludandina.episode.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.redsaludandina.shared.application.ForbiddenAccessException;
import java.util.ArrayList;
import java.util.List;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

/** Modificar un episodio exige acceso a ese episodio, no solo pertenecer al grupo. */
class EpisodeCommandControllerTest {

    private static final String EPISODE = "01JZ0000000000000000000001";
    private static final EpisodeCommandController.AttachFileRequest FILE =
            new EpisodeCommandController.AttachFileRequest("01JZ0000000000000000000002", "EXAM", "key", "00".repeat(32));
    private static final EpisodeCommandController.RecordCareRequest CARE =
            new EpisodeCommandController.RecordCareRequest("Fiebre", "centro-a", null);

    private final List<String> applied = new ArrayList<>();
    private final EpisodeCommandController controller = new EpisodeCommandController(
            command -> applied.add("open"),
            command -> applied.add("care"),
            command -> applied.add("attach"),
            command -> applied.add("close"),
            command -> authorize(command.userId()));

    private static void authorize(String userId) {
        if (!"med-1".equals(userId)) {
            throw new ForbiddenAccessException("El recurso es de otro centro");
        }
    }

    @Test
    void appliesTheChangesOfAUserWithAccess() {
        controller.recordCare(EPISODE, "REASON", CARE, "med-1");
        controller.attach(EPISODE, FILE, "med-1");
        controller.close(EPISODE, "med-1");

        assertThat(applied).containsExactly("care", "attach", "close");
    }

    @Test
    void rejectsEveryChangeOfAUserWithoutAccess() {
        assertForbidden(() -> controller.recordCare(EPISODE, "REASON", CARE, "med-2"));
        assertForbidden(() -> controller.attach(EPISODE, FILE, "med-2"));
        assertForbidden(() -> controller.close(EPISODE, "med-2"));

        assertThat(applied).isEmpty();
    }

    private static void assertForbidden(ThrowingCallable change) {
        assertThatThrownBy(change).isInstanceOf(ForbiddenAccessException.class);
    }
}
