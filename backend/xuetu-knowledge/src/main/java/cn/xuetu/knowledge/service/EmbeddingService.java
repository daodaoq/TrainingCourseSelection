package cn.xuetu.knowledge.service;

import java.util.List;

/** Business service contract. */
public interface EmbeddingService {
    int dimensions();

    String mode();

    String collection();

    float[] embed(String text);

    List<float[]> embedAll(List<String> texts);
}
