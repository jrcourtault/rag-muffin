package fr.drjeanjean.ragmuffin.workspace;

import fr.drjeanjean.ragmuffin.infra.config.TestcontainersConfig;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(TestcontainersConfig.class)
@ActiveProfiles("test")
class WorkspaceServiceTest {

    private static final UUID WORKSPACE_ID = UUID.fromString("a1b2c3d4-e5f6-7890-abcd-ef1234567890");

    @Autowired
    private WorkspaceService workspaceService;

    @Test
    @Sql(scripts = {"/sql/clean.sql", "/sql/workspaces.sql"})
    void findByIdWithVertical_shouldLoadVertical_soItIsReadableOutsideTransaction() {
        var workspace = workspaceService.findByIdWithVertical(WORKSPACE_ID);

        assertThat(Hibernate.isInitialized(workspace.getVertical())).isTrue();
        assertThat(workspace.getVertical().getSystemPrompt()).isNotBlank();
    }

    @Test
    @Sql(scripts = {"/sql/clean.sql"})
    void findByIdWithVertical_shouldThrow404_whenWorkspaceDoesNotExist() {
        assertThatThrownBy(() -> workspaceService.findByIdWithVertical(UUID.randomUUID()))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
