package com.fsd41.review.domain;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fsd41.review.core.Workflow.Role;
import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;
@Document("users")
public class UserAccount {
    @Id public String id;
    public String name;
    @Indexed(unique=true) public String email;
    @JsonIgnore public String passwordHash;
    public Role role;
    public boolean active=true;
    public Instant createdAt, lastLoginAt;
    public UserAccount(){}
    public UserAccount(String name,String email,String passwordHash,Role role){
        this.name=name;this.email=email;this.passwordHash=passwordHash;this.role=role;this.createdAt=Instant.now();
    }
    public record View(String id,String name,String email,Role role,boolean active,Instant lastLoginAt){}
    public View view(){return new View(id,name,email,role,active,lastLoginAt);}
}
