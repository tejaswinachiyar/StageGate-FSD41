package com.fsd41.review.domain;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
@Document("revoked_tokens")
public record RevokedToken(@Id String id,@Indexed(expireAfter="0s") Instant expiresAt){}
