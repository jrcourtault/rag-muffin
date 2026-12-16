package fr.drjeanjean.ragmuffin.vertical;

import fr.drjeanjean.ragmuffin.vertical.dto.CreateVerticalRequest;
import fr.drjeanjean.ragmuffin.vertical.dto.UpdateVerticalRequest;
import fr.drjeanjean.ragmuffin.vertical.dto.VerticalMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@Transactional(rollbackFor = Exception.class)
@RequiredArgsConstructor
public class VerticalService {
    private final VerticalRepository verticalRepository;

    public Vertical create(CreateVerticalRequest request) {
        return verticalRepository.save(VerticalMapper.INSTANCE.toEntity(request));
    }

    public List<Vertical> findAll() {
        return verticalRepository.findAll();
    }

    public Vertical findById(UUID id) {
        return verticalRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public Vertical update(UUID id, UpdateVerticalRequest request) {
        var vertical = findById(id);
        vertical.update(request.name(), request.queryRewritePrompt(), request.systemPrompt());
        return vertical;
    }

    public void delete(UUID id) {
        var vertical = findById(id);
        if (vertical.isLocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This vertical cannot be deleted");
        }
        if (verticalRepository.isUsedByWorkspace(vertical.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vertical is still associated with workspaces");
        }
        verticalRepository.delete(vertical);
    }
}
