package com.fsd41.review.domain;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
@Document("audit_logs")
public record AuditEntry(@Id String id,@Indexed String action,String actorId,String actorName,String requestId,String details,@Indexed Instant at){}
