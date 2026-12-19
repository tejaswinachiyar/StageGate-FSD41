package com.fsd41.review.core;
import java.util.*;
/** Generic ordered-stage policy. The ordered rules come from MongoDB, not an if/else workflow. */
public final class Workflow {
    private Workflow(){}
    public enum Role { SUBMITTER, REVIEWER_LEVEL_1, REVIEWER_LEVEL_2;
        public boolean reviewer(){return this!=SUBMITTER;}
    }
    public enum Status { DRAFT, PENDING, APPROVED, REJECTED }
    public enum Decision { APPROVE, REJECT }
    public enum Action { EDIT, DELETE, SUBMIT, APPROVE, REJECT }
    public record StageRule(String id,String label,Role reviewerRole){
        public StageRule{
            if(id==null||id.isBlank()||label==null||label.isBlank()||reviewerRole==null||!reviewerRole.reviewer())
                throw new IllegalArgumentException("Invalid stage rule");
        }
    }
    public record StageResult(String stageId,Decision decision,String actorId){}
    public record Actor(String id,Role role){}
    public record State(Status status,List<StageRule> stages,int stageIndex,String ownerId,String assigneeId,boolean deleted,List<StageResult> results){
        public State{stages=List.copyOf(stages);results=List.copyOf(results);}
        public StageRule current(){return stageIndex>=0&&stageIndex<stages.size()?stages.get(stageIndex):null;}
    }
    public static void validateDefinition(List<StageRule> stages){
        if(stages==null||stages.isEmpty()||stages.stream().map(StageRule::id).distinct().count()!=stages.size())
            throw new IllegalArgumentException("Workflow stage IDs must be unique and nonempty");
    }
    /** Every prior result must be an approval of exactly the corresponding earlier stage. */
    public static boolean precedingApprovalsComplete(State state){
        if(state.current()==null||state.results().size()!=state.stageIndex())return false;
        for(int i=0;i<state.stageIndex();i++){
            StageResult result=state.results().get(i);
            if(!state.stages().get(i).id().equals(result.stageId())||result.decision()!=Decision.APPROVE)return false;
        }
        return true;
    }
    public static Set<Action> allowed(Actor actor,State state){
        EnumSet<Action> actions=EnumSet.noneOf(Action.class);
        if(actor==null||state.deleted())return actions;
        boolean owner=Objects.equals(actor.id(),state.ownerId());
        if(state.status()==Status.DRAFT&&owner&&actor.role()==Role.SUBMITTER)Collections.addAll(actions,Action.EDIT,Action.DELETE,Action.SUBMIT);
        StageRule stage=state.current();
        if(state.status()==Status.PENDING&&stage!=null&&actor.role()==stage.reviewerRole()
            &&Objects.equals(actor.id(),state.assigneeId())&&!owner&&precedingApprovalsComplete(state)
            &&state.results().stream().noneMatch(r->actor.id().equals(r.actorId())))
            Collections.addAll(actions,Action.APPROVE,Action.REJECT);
        return Collections.unmodifiableSet(actions);
    }
    public static Status afterDecision(State state,Decision decision){
        if(state.status()!=Status.PENDING||!precedingApprovalsComplete(state))throw new IllegalStateException("Invalid review order");
        if(decision==Decision.REJECT)return Status.REJECTED;
        return state.stageIndex()==state.stages().size()-1?Status.APPROVED:Status.PENDING;
    }
}
