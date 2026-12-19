package com.fsd41.review.core;
import static com.fsd41.review.core.Workflow.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
class WorkflowTest {
    private final List<StageRule> stages=List.of(new StageRule("LEVEL_1","Level 1",Role.REVIEWER_LEVEL_1),new StageRule("LEVEL_2","Level 2",Role.REVIEWER_LEVEL_2));
    private final Actor l1=new Actor("one",Role.REVIEWER_LEVEL_1),l2=new Actor("two",Role.REVIEWER_LEVEL_2),owner=new Actor("owner",Role.SUBMITTER);
    private State state(Status s,int i,String id,List<StageResult> prior){return new State(s,stages,i,"owner",id,false,prior);}
    @Test void firstStageOnly(){State s=state(Status.PENDING,0,"one",List.of());assertTrue(allowed(l1,s).contains(Action.APPROVE));assertTrue(allowed(l2,s).isEmpty());assertTrue(allowed(owner,s).isEmpty());assertEquals(Status.PENDING,afterDecision(s,Decision.APPROVE));}
    @Test void secondNeedsPriorApproval(){State invalid=state(Status.PENDING,1,"two",List.of());assertFalse(precedingApprovalsComplete(invalid));assertTrue(allowed(l2,invalid).isEmpty());assertThrows(IllegalStateException.class,()->afterDecision(invalid,Decision.APPROVE));}
    @Test void successfulFinalSignoff(){State s=state(Status.PENDING,1,"two",List.of(new StageResult("LEVEL_1",Decision.APPROVE,"one")));assertTrue(allowed(l2,s).contains(Action.APPROVE));assertEquals(Status.APPROVED,afterDecision(s,Decision.APPROVE));assertEquals(Status.REJECTED,afterDecision(s,Decision.REJECT));}
    @Test void noEditsAfterFinal(){assertTrue(allowed(owner,state(Status.APPROVED,1,null,List.of())).isEmpty());assertTrue(allowed(l2,state(Status.REJECTED,1,null,List.of())).isEmpty());}
    @Test void rejectionNeverUnlocksLevelTwo(){State invalid=state(Status.PENDING,1,"two",List.of(new StageResult("LEVEL_1",Decision.REJECT,"one")));assertTrue(allowed(l2,invalid).isEmpty());}
    @Test void onlyOwnerEditsDraft(){State draft=state(Status.DRAFT,-1,null,List.of());assertEquals(Set.of(Action.EDIT,Action.DELETE,Action.SUBMIT),allowed(owner,draft));assertTrue(allowed(l1,draft).isEmpty());}
}
