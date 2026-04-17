package com.coweave.backend.service;

import com.coweave.backend.entity.Document;
import com.coweave.backend.repository.DocumentRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class DocumentStateService {

    private final StringRedisTemplate redisTemplate;
    private final DocumentRepository documentRepository;

    public DocumentStateService(StringRedisTemplate redisTemplate, DocumentRepository documentRepository) {
        this.redisTemplate = redisTemplate;
        this.documentRepository = documentRepository;
    }

    // Saves the latest code to Redis (fast) and PostgreSQL (durable)
    public void saveDocumentState(String documentId, String content) {
        // 1. Write to Redis for real-time access
        redisTemplate.opsForValue().set("doc:" + documentId, content);

        // 2. Write-through to PostgreSQL so data survives a Redis restart
        Document document = documentRepository.findById(documentId)
                .orElseGet(() -> {
                    Document newDoc = new Document();
                    newDoc.setDocumentId(documentId);
                    return newDoc;
                });
        document.setContent(content);
        documentRepository.save(document);
    }

    // Fetches document content — Redis first, PostgreSQL fallback
    public String getDocumentContent(String documentId) {
        String content = redisTemplate.opsForValue().get("doc:" + documentId);

        if (content != null) {
            return content;
        }

        // Redis miss: load from PostgreSQL and warm the cache
        return documentRepository.findById(documentId)
                .map(doc -> {
                    redisTemplate.opsForValue().set("doc:" + documentId, doc.getContent());
                    return doc.getContent();
                })
                .orElse("");
    }
}
