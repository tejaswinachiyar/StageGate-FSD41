package com.fsd41.review.auth;
import java.time.Instant;
import com.fsd41.review.core.Workflow.Role;
public record SessionUser(String id,Role role,String tokenId,Instant expiresAt){}
