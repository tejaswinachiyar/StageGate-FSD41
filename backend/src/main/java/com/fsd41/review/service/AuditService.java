package com.fsd41.review.service;
import com.fsd41.review.domain.*;
import java.time.Clock;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;
@Service
public class AuditService {
    private final MongoTemplate mongo;private final Clock clock;
    public AuditService(MongoTemplate mongo,Clock clock){this.mongo=mongo;this.clock=clock;}
    public void append(String action,UserAccount user,String requestId,String details){
        mongo.insert(new AuditEntry(java.util.UUID.randomUUID().toString(),action,user==null?"SYSTEM":user.id,user==null?"System":user.name,requestId,details,clock.instant()));
    }
    public void loginFailed(String email){mongo.insert(new AuditEntry(java.util.UUID.randomUUID().toString(),"LOGIN_FAILED",null,email,null,"Invalid credentials or inactive account",clock.instant()));}
}
