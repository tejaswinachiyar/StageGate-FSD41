export const ROLE_LABELS={SUBMITTER:'Submitter',REVIEWER_LEVEL_1:'Level 1 reviewer',REVIEWER_LEVEL_2:'Level 2 reviewer'};
export const STATUS_LABELS={DRAFT:'Draft',PENDING:'In review',APPROVED:'Final approved',REJECTED:'Rejected'};
export const hasAction=(view,action)=>Array.isArray(view?.allowedActions)&&view.allowedActions.includes(action);
export const currentStage=submission=>submission?.stages?.[submission.stageIndex]||null;
export const stageLabel=s=>s.status==='PENDING'?(currentStage(s)?.label||'In review'):STATUS_LABELS[s.status]||s.status;
export function stageProgress(s){
  return (s.stages||[]).map((stage,index)=>{
    const result=(s.reviews||[]).find(r=>r.stageId===stage.id);
    const status=result?(result.decision==='APPROVE'?'approved':'rejected'):s.status==='PENDING'&&s.stageIndex===index?'current':'waiting';
    return {...stage,status,result};
  });
}
export function formatDate(value){
  if(!value)return '—';
  const d=new Date(value);
  if(Number.isNaN(+d))return '—';
  return new Intl.DateTimeFormat('en-IN',{dateStyle:'medium',timeStyle:'short'}).format(d);
}
