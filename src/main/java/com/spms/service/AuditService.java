package com.spms.service;

import com.spms.dto.AuditView;
import com.spms.model.AuditLogEntry;
import com.spms.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** Writes and reads the append-only audit log (NFR08). */
@Service
public class AuditService {

    private final AuditLogRepository auditLog;

    public AuditService(AuditLogRepository auditLog) {
        this.auditLog = auditLog;
    }

    /**
     * REQUIRES_NEW: called by an observer after the business transaction has already
     * committed, so the audit row needs a transaction of its own.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long actorUserId, String action, String targetType, Long targetId, Instant when) {
        auditLog.save(new AuditLogEntry(actorUserId, action, targetType, targetId, when));
    }

    @Transactional(readOnly = true)
    public List<AuditView> latest() {
        return auditLog.findTop50ByOrderByOccurredAtDesc().stream().map(AuditView::from).toList();
    }
}
