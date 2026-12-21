package cn.xuetu.knowledge.service.impl;

import cn.xuetu.knowledge.service.EmbeddingService;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class EmbeddingServiceImpl implements EmbeddingService {
    private final EmbeddingModel model;
    private final boolean cloud;
    private final int dimensions;
    private final String modelName;

    public EmbeddingServiceImpl(
            EmbeddingModel model,
            @Value("${app.dashscope-key}") String key,
            @Value("${app.embedding-model}") String name,
            @Value("${app.embedding-dimensions}") int dimensions) {
        this.model = model;
        this.cloud = !key.isBlank() && !key.equals("local-demo");
        this.dimensions = cloud ? dimensions : 1024;
        this.modelName = cloud ? name : "local-ngram";
    }

    @Override
    public int dimensions() {
        return dimensions;
    }

    @Override
    public String mode() {
        return cloud ? "阿里云百炼 · " + modelName : "本地文本特征向量";
    }

    @Override
    public String collection() {
        return "xuetu_kb_"
                + (cloud ? "aliyun_" + modelName.replaceAll("[^a-zA-Z0-9]", "_") : "local_v1")
                + "_"
                + dimensions;
    }

    @Override
    public float[] embed(String text) {
        return cloud ? model.embed(text) : local(text);
    }

    @Override
    public List<float[]> embedAll(List<String> texts) {
        if (!cloud) {
            return texts.stream().map(this::local).toList();
        }
        List<float[]> all = new ArrayList<>();
        for (int i = 0; i < texts.size(); i += 8) {
            all.addAll(model.embed(texts.subList(i, Math.min(i + 8, texts.size()))));
        }
        return all;
    }

    private float[] local(String text) {
        float[] out = new float[dimensions];
        String s = text.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
        for (int i = 0; i < s.length(); i++) {
            add(out, s.substring(i, i + 1), 0.6f);
            if (i + 1 < s.length()) {
                add(out, s.substring(i, i + 2), 1.8f);
            }
            if (i + 2 < s.length()) {
                add(out, s.substring(i, i + 3), 1.3f);
            }
        }
        var words = Pattern.compile("[a-z0-9]{2,}").matcher(text.toLowerCase(Locale.ROOT));
        while (words.find()) {
            add(out, words.group(), 3f);
        }
        double norm = 0;
        for (float v : out) {
            norm += v * v;
        }
        if (norm > 0) {
            float n = (float) Math.sqrt(norm);
            for (int i = 0; i < out.length; i++) {
                out[i] /= n;
            }
        }
        return out;
    }

    private void add(float[] out, String feature, float weight) {
        int h = feature.hashCode();
        int index = Math.floorMod(h, out.length);
        out[index] += ((h >>> 10) & 1) == 0 ? weight : -weight;
    }
}
