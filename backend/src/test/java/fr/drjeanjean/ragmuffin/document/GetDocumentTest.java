package fr.drjeanjean.ragmuffin.document;

import fr.drjeanjean.ragmuffin.infra.config.TestcontainersConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static fr.drjeanjean.ragmuffin.infra.security.JwtTestHelper.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
@ActiveProfiles("test")
class GetDocumentTest {

    @Autowired
    private MockMvc mockMvc;

    private static final String WORKSPACE_A = "a1b2c3d4-e5f6-7890-abcd-ef1234567890";
    private static final String WORKSPACE_B = "b2c3d4e5-f6a7-8901-bcde-f12345678901";
    private static final String SUBJECT = "a1b2c3d4-e5f6-7890-abcd-ef1234567890";
    private static final String INDEXED_DOC_ID = "c3d4e5f6-a7b8-9012-cdef-345678901234";   // workspace A
    private static final String PENDING_DOC_ID = "d4e5f6a7-b8c9-0123-defa-456789012345";   // workspace B

    @Test
    @Sql(scripts = {"/sql/clean.sql", "/sql/workspaces.sql", "/sql/users.sql", "/sql/documents.sql"})
    void shouldReturnDocument_whenExists() throws Exception {
        mockMvc.perform(get("/api/workspaces/{workspaceId}/documents/{id}", WORKSPACE_A, INDEXED_DOC_ID)
                        .with(jwt(SUBJECT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(INDEXED_DOC_ID))
                .andExpect(jsonPath("$.fileName").value("Contrat de bail.pdf"))
                .andExpect(jsonPath("$.extension").value("pdf"))
                .andExpect(jsonPath("$.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.sizeBytes").value(125000))
                .andExpect(jsonPath("$.status").value("INDEXED"))
                .andExpect(jsonPath("$.chunkCount").value(15))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.modifiedAt").doesNotExist());
    }

    @Test
    @Sql(scripts = {"/sql/clean.sql", "/sql/workspaces.sql", "/sql/users.sql", "/sql/documents.sql"})
    void shouldReturnDocument_whenPending() throws Exception {
        mockMvc.perform(get("/api/workspaces/{workspaceId}/documents/{id}", WORKSPACE_B, PENDING_DOC_ID)
                        .with(jwt(SUBJECT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(PENDING_DOC_ID))
                .andExpect(jsonPath("$.fileName").value("Manuel parachute.pdf"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.chunkCount").isEmpty());
    }

    @Test
    @Sql(scripts = {"/sql/clean.sql", "/sql/workspaces.sql", "/sql/users.sql"})
    void shouldReturn403_whenNotFound() throws Exception {
        mockMvc.perform(get("/api/workspaces/{workspaceId}/documents/{id}", WORKSPACE_A, UUID.randomUUID())
                        .with(jwt(SUBJECT)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturn401_whenNoToken() throws Exception {
        mockMvc.perform(get("/api/workspaces/{workspaceId}/documents/{id}", WORKSPACE_A, INDEXED_DOC_ID))
                .andExpect(status().isUnauthorized());
    }
}
