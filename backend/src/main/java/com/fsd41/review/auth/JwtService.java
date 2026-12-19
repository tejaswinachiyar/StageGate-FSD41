package com.fsd41.review.auth;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
@Service
public class JwtService {
    private final SecretKey key;private final long ttl;private final java.time.Clock clock;
    public JwtService(@Value("${app.jwt.secret}")String secret,@Value("${app.jwt.ttl-minutes}")long ttl,java.time.Clock clock){
        try{key=Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));}
        catch(RuntimeException e){throw new IllegalStateException("Set JWT_SECRET to a Base64-encoded random secret of at least 32 bytes",e);}
        if(ttl<5||ttl>1440)throw new IllegalArgumentException("JWT_TTL_MINUTES must be between 5 and 1440");
        this.ttl=ttl;this.clock=clock;
    }
    public record Issued(String token,Instant expiresAt){}
    public Issued issue(String userId){
        Instant now=clock.instant(),exp=now.plus(Duration.ofMinutes(ttl));
        String jwt=Jwts.builder().issuer("stagegate-fsd41").subject(userId).id(UUID.randomUUID().toString()).issuedAt(Date.from(now)).expiration(Date.from(exp)).signWith(key).compact();
        return new Issued(jwt,exp);
    }
    public Claims parse(String value){return Jwts.parser().verifyWith(key).requireIssuer("stagegate-fsd41").build().parseSignedClaims(value).getPayload();}
}
