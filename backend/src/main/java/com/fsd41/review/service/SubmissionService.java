package com.fsd41.review.service;
import static com.fsd41.review.core.Workflow.*;
import com.fsd41.review.auth.SessionUser;
import com.fsd41.review.domain.*;
import com.fsd41.review.web.ApiProblem;
import java.time.*;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.*;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.stereotype.Service;
@Service
public class SubmissionService {
    private final MongoTemplate mongo;private final AccountService accounts;private final DefinitionService definitions;private final AuditService audit;private final WriteBoundary boundary;private final Clock clock;
    public SubmissionService(MongoTemplate mongo,AccountService accounts,DefinitionService definitions,AuditService audit,WriteBoundary boundary,Clock clock){
        this.mongo=mongo;this.accounts=accounts;this.definitions=definitions;this.audit=audit;this.boundary=boundary;this.clock=clock;
    }
    public record View(Submission submission,Set<Action> allowedActions){}
    public record Page<T>(List<T> content,int page,int size,long totalElements,int totalPages,boolean last){}
    public record Dashboard(long total,long draft,long pending,long approved,long rejected,long awaitingMyReview){}
    public record Payload(String title,String description,String referenceUrl,Long version){}
    private Actor actor(UserAccount u){return new Actor(u.id,u.role);}
    private View view(Submission s,UserAccount u){return new View(s,allowed(actor(u),s.policyState()));}
    private Submission find(String id){
        Submission s=mongo.findById(id,Submission.class);
        if(s==null||s.deleted)throw ApiProblem.missing("Submission not found");return s;
    }
    private boolean visible(Submission s,UserAccount u){
        if(u.role==Role.SUBMITTER)return s.owner.id().equals(u.id);
        return s.assignee!=null&&s.assignee.id().equals(u.id)||s.reviews.stream().anyMatch(r->r.actor().id().equals(u.id));
    }
    private void requireVisible(Submission s,UserAccount u){if(!visible(s,u))throw ApiProblem.forbidden("This submission is outside your review scope");}
    private void requireRole(UserAccount u,Role role){if(u.role!=role)throw ApiProblem.forbidden("This action requires "+role);}
    private void version(Submission s,Long version){
        if(version==null||!Objects.equals(s.version,version))throw ApiProblem.conflict("CONCURRENT_MODIFICATION","Refresh the submission before modifying it");
    }
    private void require(Submission s,UserAccount u,Action action){
        if(s.status==Status.APPROVED||s.status==Status.REJECTED)throw ApiProblem.conflict("FINALIZED","Finalized submissions are read-only");
        if(!allowed(actor(u),s.policyState()).contains(action))throw ApiProblem.forbidden("Action is not allowed for this role, owner or review stage");
    }
    private void validatePayload(Payload p){
        if(p.title()==null||p.title().isBlank()||p.title().length()>120||p.description()==null||p.description().isBlank()||p.description().length()>4000)
            throw ApiProblem.bad("VALIDATION_FAILED","Title (1–120) and description (1–4000) are required");
        if(p.referenceUrl()!=null&&!p.referenceUrl().isBlank()){
            try{java.net.URI uri=java.net.URI.create(p.referenceUrl());if(!List.of("http","https").contains(uri.getScheme())||uri.getHost()==null||p.referenceUrl().length()>500)throw new IllegalArgumentException();}
            catch(IllegalArgumentException e){throw ApiProblem.bad("INVALID_REFERENCE","Reference URL must be a valid HTTP(S) link up to 500 characters");}
        }
    }
    private void apply(Submission s,Payload p){validatePayload(p);s.title=p.title().trim();s.description=p.description().trim();s.referenceUrl=p.referenceUrl()==null||p.referenceUrl().isBlank()?null:p.referenceUrl().trim();}
    private String nextNumber(){
        String year=String.valueOf(Year.now(clock).getValue());
        NumberCounter c=mongo.findAndModify(Query.query(Criteria.where("_id").is("submissions-"+year)),new Update().inc("seq",1),FindAndModifyOptions.options().upsert(true).returnNew(true),NumberCounter.class);
        if(c==null)throw new IllegalStateException("Counter update failed");
        return String.format(Locale.ROOT,"FSD41-%s-%05d",year,c.seq);
    }
    private UserAccount assign(StageRule stage,Submission s){
        Set<String> excluded=new HashSet<>();excluded.add(s.owner.id());
        s.reviews.forEach(r->excluded.add(r.actor().id()));
        Query q=Query.query(Criteria.where("role").is(stage.reviewerRole()).and("active").is(true)).with(Sort.by("email"));
        return mongo.find(q,UserAccount.class).stream().filter(u->!excluded.contains(u.id)).min(
                Comparator.comparingLong((UserAccount u)->mongo.count(Query.query(Criteria.where("assignee.id").is(u.id).and("status").is(Status.PENDING).and("deleted").is(false)),Submission.class))
                          .thenComparing(u->u.email))
                .orElseThrow(()->ApiProblem.conflict("NO_REVIEWER","No active reviewer is available for "+stage.label()));
    }
    public View create(SessionUser principal,Payload p){
        UserAccount u=accounts.current(principal);requireRole(u,Role.SUBMITTER);validatePayload(p);
        return boundary.write(()->{
            WorkflowDefinition definition=definitions.get();
            Submission s=new Submission();apply(s,p);s.submissionNo=nextNumber();s.owner=Submission.Person.of(u);s.workflowId=definition.id;
            s.stages=new ArrayList<>(definition.stages);s.createdAt=clock.instant();s.event("CREATED",null,null,s.owner,null,s.createdAt);
            Submission saved=mongo.insert(s);audit.append("SUBMISSION_CREATED",u,saved.id,saved.submissionNo);return view(saved,u);
        });
    }
    public View update(SessionUser principal,String id,Payload p){
        UserAccount u=accounts.current(principal);requireRole(u,Role.SUBMITTER);
        return boundary.write(()->{
            Submission s=find(id);requireVisible(s,u);require(s,u,Action.EDIT);version(s,p.version());apply(s,p);
            s.event("EDITED",s.status,null,Submission.Person.of(u),null,clock.instant());
            Submission saved=mongo.save(s);audit.append("SUBMISSION_EDITED",u,id,null);return view(saved,u);
        });
    }
    public View submit(SessionUser principal,String id,Long expectedVersion){
        UserAccount u=accounts.current(principal);requireRole(u,Role.SUBMITTER);
        return boundary.write(()->{
            Submission s=find(id);requireVisible(s,u);require(s,u,Action.SUBMIT);version(s,expectedVersion);
            validateDefinition(s.stages);StageRule stage=s.stages.get(0);
            UserAccount reviewer=assign(stage,s);Instant now=clock.instant();
            s.status=Status.PENDING;s.stageIndex=0;s.assignee=Submission.Person.of(reviewer);s.submittedAt=now;
            s.event("SUBMITTED",Status.DRAFT,stage.id(),Submission.Person.of(u),"Assigned to "+reviewer.name,now);
            Submission saved=mongo.save(s);audit.append("SUBMISSION_SUBMITTED",u,id,stage.id());return view(saved,u);
        });
    }
    public View review(SessionUser principal,String id,String stageId,Decision decision,String reason,Long expectedVersion){
        UserAccount u=accounts.current(principal);if(!u.role.reviewer())throw ApiProblem.forbidden("Only reviewers can record decisions");
        if(stageId==null||stageId.isBlank()||decision==null)throw ApiProblem.bad("VALIDATION_FAILED","Stage ID and decision are required");
        String remarks=reason==null?"":reason.trim();
        if(remarks.length()>1000||(decision==Decision.REJECT&&remarks.length()<10))
            throw ApiProblem.bad("INVALID_REMARKS","Rejection requires at least 10 characters; maximum remarks length is 1000");
        return boundary.write(()->{
            Submission s=find(id);
            if(s.status==Status.APPROVED||s.status==Status.REJECTED)throw ApiProblem.conflict("FINALIZED","This submission has already been finalized");
            if(s.status!=Status.PENDING||!Objects.equals(s.currentStageId(),stageId)||!precedingApprovalsComplete(s.policyState()))
                throw ApiProblem.conflict("REVIEW_ORDER","The earlier review must be approved before this stage is available");
            requireVisible(s,u);require(s,u,decision==Decision.APPROVE?Action.APPROVE:Action.REJECT);version(s,expectedVersion);
            State previous=s.policyState();Status next=afterDecision(previous,decision);
            Instant now=clock.instant();String reviewedStage=s.currentStageId();
            s.reviews.add(new Submission.Review(reviewedStage,decision,Submission.Person.of(u),remarks,now));
            s.status=next;
            if(next==Status.PENDING){
                s.stageIndex++;StageRule nextStage=s.stages.get(s.stageIndex);
                s.assignee=Submission.Person.of(assign(nextStage,s));
            }else{s.finalizedAt=now;s.assignee=null;}
            s.event(decision==Decision.APPROVE?"REVIEW_APPROVED":"REVIEW_REJECTED",Status.PENDING,reviewedStage,Submission.Person.of(u),remarks,now);
            Submission saved=mongo.save(s);audit.append("REVIEW_"+decision.name(),u,id,reviewedStage);return view(saved,u);
        });
    }
    public void remove(SessionUser principal,String id,Long expectedVersion){
        UserAccount u=accounts.current(principal);requireRole(u,Role.SUBMITTER);
        boundary.write(()->{
            Submission s=find(id);requireVisible(s,u);require(s,u,Action.DELETE);version(s,expectedVersion);
            s.deleted=true;s.deletedAt=clock.instant();s.event("DELETED",Status.DRAFT,null,Submission.Person.of(u),null,s.deletedAt);
            mongo.save(s);audit.append("SUBMISSION_DELETED",u,id,null);return null;
        });
    }
    public View get(SessionUser principal,String id){
        UserAccount u=accounts.current(principal);Submission s=find(id);requireVisible(s,u);return view(s,u);
    }
    private Criteria scope(UserAccount u){
        Criteria visible=u.role==Role.SUBMITTER?Criteria.where("owner.id").is(u.id):new Criteria().orOperator(Criteria.where("assignee.id").is(u.id),Criteria.where("reviews.actor.id").is(u.id));
        return new Criteria().andOperator(Criteria.where("deleted").is(false),visible);
    }
    public Page<View> list(SessionUser principal,Status status,String q,boolean assignedOnly,int page,int size,String sort){
        UserAccount u=accounts.current(principal);int p=Math.max(0,page),n=Math.min(100,Math.max(1,size));
        List<Criteria> conditions=new ArrayList<>();conditions.add(scope(u));
        if(status!=null)conditions.add(Criteria.where("status").is(status));
        if(assignedOnly&&u.role.reviewer())conditions.add(new Criteria().andOperator(Criteria.where("status").is(Status.PENDING),Criteria.where("assignee.id").is(u.id)));
        if(q!=null&&!q.isBlank()){if(q.length()>120)throw ApiProblem.bad("INVALID_SEARCH","Search text is too long");Pattern pattern=Pattern.compile(Pattern.quote(q.trim()),Pattern.CASE_INSENSITIVE);conditions.add(new Criteria().orOperator(Criteria.where("title").regex(pattern),Criteria.where("submissionNo").regex(pattern)));}
        Query query=Query.query(new Criteria().andOperator(conditions.toArray(Criteria[]::new)));
        long total=mongo.count(query,Submission.class);
        String field="updatedAt".equals(sort)?"updatedAt":"createdAt";
        query.with(Sort.by(Sort.Direction.DESC,field).and(Sort.by(Sort.Direction.DESC,"_id"))).skip((long)p*n).limit(n);
        List<View> rows=mongo.find(query,Submission.class).stream().map(s->view(s,u)).toList();
        int pages=(int)Math.ceil((double)total/n);return new Page<>(rows,p,n,total,pages,p+1>=pages);
    }
    private long count(UserAccount u,Status status){
        Criteria c=status==null?scope(u):new Criteria().andOperator(scope(u),Criteria.where("status").is(status));
        return mongo.count(Query.query(c),Submission.class);
    }
    public Dashboard dashboard(SessionUser principal){
        UserAccount u=accounts.current(principal);
        long assigned=u.role.reviewer()?mongo.count(Query.query(new Criteria().andOperator(scope(u),Criteria.where("status").is(Status.PENDING),Criteria.where("assignee.id").is(u.id))),Submission.class):0;
        return new Dashboard(count(u,null),count(u,Status.DRAFT),count(u,Status.PENDING),count(u,Status.APPROVED),count(u,Status.REJECTED),assigned);
    }
}
