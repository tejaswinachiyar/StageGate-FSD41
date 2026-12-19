package com.fsd41.review.service;
import com.fsd41.review.auth.SessionUser;
import com.fsd41.review.core.Workflow.Role;
import com.fsd41.review.domain.*;
import com.fsd41.review.web.ApiProblem;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Locale;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
@Service
public class AccountService {
    private final MongoTemplate mongo;private final PasswordEncoder passwords;private final AuditService audit;private final Clock clock;private final WriteBoundary boundary;
    public AccountService(MongoTemplate mongo,PasswordEncoder passwords,AuditService audit,Clock clock,WriteBoundary boundary){
        this.mongo=mongo;this.passwords=passwords;this.audit=audit;this.clock=clock;this.boundary=boundary;
    }
    public static String email(String value){return value.trim().toLowerCase(Locale.ROOT);}
    public static void validatePassword(String value){
        if(value==null||value.length()<8||value.getBytes(StandardCharsets.UTF_8).length>72)throw ApiProblem.bad("INVALID_PASSWORD","Password must contain at least 8 characters and at most 72 UTF-8 bytes");
    }
    public UserAccount byEmail(String email){return mongo.findOne(Query.query(Criteria.where("email").is(email(email))),UserAccount.class);}
    public UserAccount register(String name,String email,String password){
        validatePassword(password);
        return boundary.write(()->{
            if(byEmail(email)!=null)throw ApiProblem.conflict("EMAIL_EXISTS","Email is already registered");
            UserAccount user=mongo.insert(new UserAccount(name.trim(),email(email),passwords.encode(password),Role.SUBMITTER));
            audit.append("USER_REGISTERED",user,null,"Requester registered");return user;
        });
    }
    public UserAccount login(String email,String password){
        UserAccount u=byEmail(email);
        if(u==null||!u.active||password==null||password.getBytes(StandardCharsets.UTF_8).length>72||!passwords.matches(password,u.passwordHash)){
            audit.loginFailed(email(email));throw ApiProblem.unauthenticated("Invalid email or password");
        }
        return boundary.write(()->{
            u.lastLoginAt=clock.instant();mongo.updateFirst(Query.query(Criteria.where("_id").is(u.id)),new Update().set("lastLoginAt",u.lastLoginAt),UserAccount.class);
            audit.append("LOGIN_SUCCESS",u,null,"Signed in");return u;
        });
    }
    public UserAccount current(SessionUser principal){
        if(principal==null)throw ApiProblem.unauthenticated("Sign in required");
        UserAccount u=mongo.findById(principal.id(),UserAccount.class);
        if(u==null||!u.active)throw ApiProblem.unauthenticated("Account is inactive");
        return u;
    }
    public void logout(SessionUser principal){
        UserAccount u=current(principal);
        boundary.write(()->{mongo.save(new RevokedToken(principal.tokenId(),principal.expiresAt()));audit.append("LOGOUT",u,null,"Session revoked");return null;});
    }
    public void seed(String name,String email,String password,Role role){
        validatePassword(password);
        UserAccount existing=byEmail(email);
        if(existing==null)mongo.insert(new UserAccount(name,email(email),passwords.encode(password),role));
        else if(existing.role!=role)throw new IllegalStateException("Bootstrap account email is already assigned to a different role");
    }
}
