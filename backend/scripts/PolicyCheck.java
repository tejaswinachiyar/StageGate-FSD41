import com.fsd41.review.core.Workflow;
import java.util.*;
import static com.fsd41.review.core.Workflow.*;
public class PolicyCheck {
    static int pass,fail;
    static final Actor USER=new Actor("u",Role.SUBMITTER), L1=new Actor("r1",Role.REVIEWER_LEVEL_1), L2=new Actor("r2",Role.REVIEWER_LEVEL_2);
    static final List<StageRule> STAGES=List.of(new StageRule("LEVEL_1","First review",Role.REVIEWER_LEVEL_1),new StageRule("LEVEL_2","Final sign-off",Role.REVIEWER_LEVEL_2));
    static State state(Status status,int index,String assigned,List<StageResult> results){return new State(status,STAGES,index,"u",assigned,false,results);}
    static void check(String name,boolean ok){if(ok)pass++;else fail++;System.out.println((ok?"PASS ":"FAIL ")+name);}
    static boolean throwsIllegal(Runnable task){try{task.run();return false;}catch(IllegalStateException|IllegalArgumentException e){return true;}}
    public static void main(String[] args){
        State draft=state(Status.DRAFT,-1,null,List.of());
        State first=state(Status.PENDING,0,"r1",List.of());
        List<StageResult> firstApproval=List.of(new StageResult("LEVEL_1",Decision.APPROVE,"r1"));
        State second=state(Status.PENDING,1,"r2",firstApproval);
        check("owner can edit and submit a draft",allowed(USER,draft).equals(Set.of(Action.EDIT,Action.DELETE,Action.SUBMIT)));
        check("another submitter cannot edit",allowed(new Actor("other",Role.SUBMITTER),draft).isEmpty());
        check("reviewers cannot review a draft",allowed(L1,draft).isEmpty()&&allowed(L2,draft).isEmpty());
        check("assigned Level 1 reviewer can approve and reject",allowed(L1,first).equals(Set.of(Action.APPROVE,Action.REJECT)));
        check("Level 2 cannot act before Level 1",allowed(L2,first).isEmpty());
        check("submitter cannot approve own submission",allowed(USER,first).isEmpty());
        check("unassigned Level 1 reviewer cannot decide",allowed(new Actor("another",Role.REVIEWER_LEVEL_1),first).isEmpty());
        check("first-stage approval advances but does not finalize",afterDecision(first,Decision.APPROVE)==Status.PENDING);
        check("first-stage rejection is final",afterDecision(first,Decision.REJECT)==Status.REJECTED);
        check("Level 2 available only with Level 1 approval",precedingApprovalsComplete(second)&&allowed(L2,second).contains(Action.APPROVE));
        check("Level 1 cannot decide twice",allowed(L1,second).isEmpty());
        check("second-stage approval is final sign-off",afterDecision(second,Decision.APPROVE)==Status.APPROVED);
        check("second-stage rejection is final",afterDecision(second,Decision.REJECT)==Status.REJECTED);
        State bypass=state(Status.PENDING,1,"r2",List.of());
        check("forged second stage missing approval is blocked",!precedingApprovalsComplete(bypass)&&allowed(L2,bypass).isEmpty());
        check("forged stage cannot transition",throwsIllegal(()->afterDecision(bypass,Decision.APPROVE)));
        check("prior rejection never unlocks next stage",allowed(L2,state(Status.PENDING,1,"r2",List.of(new StageResult("LEVEL_1",Decision.REJECT,"r1")))).isEmpty());
        check("wrong prior stage ID cannot unlock second stage",allowed(L2,state(Status.PENDING,1,"r2",List.of(new StageResult("LEVEL_2",Decision.APPROVE,"r1")))).isEmpty());
        check("finalized states allow no edits or reviews",allowed(USER,state(Status.APPROVED,1,null,firstApproval)).isEmpty()&&allowed(L2,state(Status.REJECTED,1,null,firstApproval)).isEmpty());
        check("deleted draft is inert",allowed(USER,new State(Status.DRAFT,STAGES,-1,"u",null,true,List.of())).isEmpty());
        check("same person cannot review twice, even after role change",allowed(new Actor("r1",Role.REVIEWER_LEVEL_2),state(Status.PENDING,1,"r1",firstApproval)).isEmpty());
        check("duplicate stage IDs rejected",throwsIllegal(()->validateDefinition(List.of(STAGES.get(0),STAGES.get(0)))));
        List<StageRule> extended=List.of(STAGES.get(0),STAGES.get(1),new StageRule("LEVEL_3","Extra configured review",Role.REVIEWER_LEVEL_2));
        State configured=new State(Status.PENDING,extended,1,"u","r2",false,firstApproval);
        check("policy obeys persisted stage count rather than hardcoded Level 2 finalization",afterDecision(configured,Decision.APPROVE)==Status.PENDING);
        System.out.printf("Policy checks: %d PASS, %d FAIL%n",pass,fail);if(fail>0)System.exit(1);
    }
}
