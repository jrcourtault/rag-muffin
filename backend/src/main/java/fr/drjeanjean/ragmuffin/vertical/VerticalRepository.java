package fr.drjeanjean.ragmuffin.vertical;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface VerticalRepository extends JpaRepository<Vertical, UUID> {

    @Query("SELECT COUNT(w) > 0 FROM Workspace w WHERE w.vertical.id = :verticalId")
    boolean isUsedByWorkspace(UUID verticalId);
}
