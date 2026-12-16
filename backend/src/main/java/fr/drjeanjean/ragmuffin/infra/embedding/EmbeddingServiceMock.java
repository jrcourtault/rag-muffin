package fr.drjeanjean.ragmuffin.infra.embedding;

import fr.drjeanjean.ragmuffin.infra.embedding.dto.DenseEmbedding;
import fr.drjeanjean.ragmuffin.infra.embedding.dto.Embedding;
import fr.drjeanjean.ragmuffin.infra.embedding.dto.SparseEmbedding;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Profile("test")
public class EmbeddingServiceMock implements EmbeddingService {

    @Override
    public Embedding embed(String text) {
        return emptyEmbedding();
    }

    @Override
    public List<Embedding> embedBatch(List<String> texts) {
        return texts.stream()
                .map(_ -> emptyEmbedding())
                .toList();
    }

    private static Embedding emptyEmbedding() {
        return new Embedding(new DenseEmbedding(new float[1024]), new SparseEmbedding(List.of(), List.of()));
    }
}
