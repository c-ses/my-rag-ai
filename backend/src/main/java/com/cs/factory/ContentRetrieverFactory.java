package com.cs.factory;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.loader.ClassPathDocumentLoader;
import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Component
public class ContentRetrieverFactory {

    public ContentRetriever createContentRetriever(Path path) {
        List<Document> documents;

        try {
            // ✅ 1. 自动识别文件或目录
            if (Files.isDirectory(path)) {
                // 目录：加载该目录下所有文档
                documents = FileSystemDocumentLoader.loadDocuments(path);
            } else if (Files.isRegularFile(path)) {
                // 文件：只加载该单个文件
                documents = List.of(FileSystemDocumentLoader.loadDocument(path));
            } else {
                throw new IllegalArgumentException("无效路径：" + path + "，请提供有效的文件或目录路径。");
            }

            // ✅ 2. 构建内存向量存储
            InMemoryEmbeddingStore store = new InMemoryEmbeddingStore();

            // ✅ 3. 文本分片、向量化并写入向量库
            EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                    .embeddingStore(store)
                    .build();
            ingestor.ingest(documents);

            // ✅ 4. 返回可用的 ContentRetriever
            return EmbeddingStoreContentRetriever.builder()
                    .embeddingStore(store)
                    .minScore(0.5)
                    .maxResults(3)
                    .build();

        } catch (Exception e) {
            throw new RuntimeException("加载文档失败：" + e.getMessage(), e);
        }
    }
}
