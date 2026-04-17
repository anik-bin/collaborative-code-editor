package com.coweave.backend.scheduler;

import com.coweave.backend.entity.Document;
import com.coweave.backend.repository.DocumentRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class DocumentPersistenceScheduler {

    private final StringRedisTemplate redisTemplate;
    private final DocumentRepository documentRepository;

    public DocumentPersistenceScheduler(StringRedisTemplate redisTemplate, DocumentRepository documentRepository) {
        this.redisTemplate = redisTemplate;
        this.documentRepository = documentRepository;
    }

    // Runs every 5 minutes — flushes all active Redis documents to PostgreSQL
    // Acts as a safety net in case any write-through in DocumentStateService failed
    @Scheduled(fixedRateString = "${coweave.persistence.flush-interval-ms:300000}")
    public void flushRedisToDB() {
        Set<String> keys = redisTemplate.keys("doc:*");
        if (keys == null || keys.isEmpty()) {
            return;
        }

        for (String key : keys) {
            String documentId = key.substring(4); // strip "doc:" prefix
            String content = redisTemplate.opsForValue().get(key);
            if (content == null) {
                continue;
            }

            Document document = documentRepository.findById(documentId)
                    .orElseGet(() -> {
                        Document newDoc = new Document();
                        newDoc.setDocumentId(documentId);
                        return newDoc;
                    });
            document.setContent(content);
            documentRepository.save(document);
        }
    }
}
