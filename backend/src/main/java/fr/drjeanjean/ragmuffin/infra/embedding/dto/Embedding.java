package fr.drjeanjean.ragmuffin.infra.embedding.dto;

public record Embedding(DenseEmbedding dense, SparseEmbedding sparse) {
}
