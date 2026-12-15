package com.eventhub.common.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public void record(AuditAction action, String objectType, Long objectId,
                       Object beforeSnapshot, Object afterSnapshot) {
        AuditLog entry = new AuditLog();
        entry.setAction(action.name());
        entry.setObjectType(objectType);
        entry.setObjectId(objectId);
        entry.setBeforeData(toJson(beforeSnapshot));
        entry.setAfterData(toJson(afterSnapshot));
        auditLogRepository.save(entry);
    }

    private String toJson(Object snapshot) {
        if (snapshot == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize audit snapshot for {}: {}", snapshot.getClass().getSimpleName(), e.getMessage());
            return null;
        }
    }
}
