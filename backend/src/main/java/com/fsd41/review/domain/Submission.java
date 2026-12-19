package com.fsd41.review.domain;
import static com.fsd41.review.core.Workflow.*;
import java.time.Instant;
import java.util.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.*;
import org.springframework.data.mongodb.core.mapping.Document;
@Document("submissions")
@CompoundIndexes({
 @CompoundIndex(name="owner_status",def="{'owner.id':1,'status':1,'createdAt':-1}"),
 @CompoundIndex(name="assignee_status",def="{'assignee.id':1,'status':1,'createdAt':-1}"),
 @CompoundIndex(name="review_history_actor",def="{'reviews.actor.id':1,'status':1}")
})
public class Submission {
    @Id public String id;
    @Indexed(unique=true) public String submissionNo;
    @Version public Long version;
    public String title,description,referenceUrl,workflowId;
    public Status status=Status.DRAFT;
    public Person owner,assignee;
    public List<StageRule> stages=new ArrayList<>();
    public int stageIndex=-1;
    public Instant createdAt,updatedAt,submittedAt,finalizedAt,deletedAt;
    public boolean deleted;
    public List<Review> reviews=new ArrayList<>();
    public List<Event> history=new ArrayList<>();
    public record Person(String id,String name,Role role){public static Person of(UserAccount u){return new Person(u.id,u.name,u.role);}}
    public record Review(String stageId,Decision decision,Person actor,String remarks,Instant at){}
    public record Event(String action,Status from,Status to,String stageId,Person actor,String remarks,Instant at){}
    public State policyState(){
        return new State(status,stages,stageIndex,owner.id(),assignee==null?null:assignee.id(),deleted,
                reviews.stream().map(r->new StageResult(r.stageId(),r.decision(),r.actor().id())).toList());
    }
    public String currentStageId(){return stageIndex>=0&&stageIndex<stages.size()?stages.get(stageIndex).id():null;}
    public void event(String action,Status from,String stageId,Person actor,String remarks,Instant now){
        history.add(new Event(action,from,status,stageId,actor,remarks,now));updatedAt=now;
    }
}
