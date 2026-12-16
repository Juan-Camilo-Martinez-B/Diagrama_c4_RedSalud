package com.redsaludandina.episode.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.redsaludandina.episode.internal.application.command.AttachFileCommand;
import com.redsaludandina.shared.application.ForbiddenAccessException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** Asociar un adjunto exige acceso a ese episodio, no solo pertenecer al grupo de médicos rurales. */
class EpisodeCommandControllerTest {

    private static final String EPISODE = "01JZ0000000000000000000001";
    private static final EpisodeCommandController.AttachFileRequest REQUEST =
            new EpisodeCommandController.AttachFileRequest("01JZ0000000000000000000002", "EXAM", "key", "00".repeat(32));

    private final List<AttachFileCommand> attached = new ArrayList<>();

    @Test
    void attachesWhenTheUserCanAccessTheEpisode() {
        List<String> authorized = new ArrayList<>();
        controller(authorized::add).attach(EPISODE, REQUEST, "med-1");

        assertThat(authorized).containsExactly("med-1");
        assertThat(attached).hasSize(1);
    }

    @Test
    void doesNotAttachWhenAccessIsDenied() {
        EpisodeCommandController controller = controller(userId -> {
            throw new ForbiddenAccessException("sin acceso");
        });

        assertThatThrownBy(() -> controller.attach(EPISODE, REQUEST, "med-2"))
                .isInstanceOf(ForbiddenAccessException.class);
        assertThat(attached).isEmpty();
    }

    private EpisodeCommandController controller(Consumer<String> authorizer) {
        return new EpisodeCommandController(command -> { }, command -> { }, attached::add, command -> { },
                command -> authorizer.accept(command.userId()));
    }
}
