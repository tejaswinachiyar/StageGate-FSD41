import React,{useState,useEffect,useMemo} from 'react';
import {createRoot} from 'react-dom/client';
import {api} from './api.js';
import {ROLE_LABELS,STATUS_LABELS,hasAction,currentStage,stageLabel,stageProgress,formatDate} from './workflow.js';
import './style.css';
const h=React.createElement;
const cls=(...xs)=>xs.filter(Boolean).join(' ');
const message=e=>[e.message,...Object.entries(e.details||{}).map(([k,v])=>k+': '+v)].join(' · ');
const mark=()=>h('span',{className:'brand-mark','aria-hidden':'true'},h('span'),h('span'),h('span'));
function Button({children,onClick,type='button',kind='secondary',disabled=false,...rest}){return h('button',{type,className:'btn '+kind,onClick,disabled,...rest},children);}
function Badge({status,children}){return h('span',{className:'badge '+String(status).toLowerCase()},children||STATUS_LABELS[status]||status);}
function Field({label,children}){return h('label',{className:'field'},h('span',null,label),children);}
function ErrorBox({text}){return text?h('div',{className:'error',role:'alert'},text):null;}
function Brand(){return h('div',{className:'brand'},mark(),h('div',null,h('strong',null,'StageGate'),h('small',null,'FSD-41 · Review & Sign-Off')));}
function AuthScreen({onLogin,initialError}){
  const [mode,setMode]=useState('login'),[email,setEmail]=useState(''),[name,setName]=useState(''),[password,setPassword]=useState(''),[busy,setBusy]=useState(false),[error,setError]=useState(initialError||''),[notice,setNotice]=useState('');
  async function submit(e){e.preventDefault();setBusy(true);setError('');setNotice('');
    try{
      if(mode==='register'){await api.register({name,email,password});setMode('login');setPassword('');setNotice('Account created. Sign in to submit your work.');}
      else{onLogin(await api.login({email,password}));}
    }catch(e){setError(message(e));}finally{setBusy(false);}
  }
  return h('main',{className:'auth-layout'},
    h('section',{className:'auth-brand'},h(Brand),h('div',{className:'auth-intro'},h('h1',null,'Every decision,',h('br'),'in the right order.'),
      h('p',null,'Submit work, track two independent review stages, and reach final sign-off with a complete decision history.'),
      h('div',{className:'auth-flow'},h('span',null,'Submission'),h('span',{className:'arrow'},'→'),h('span',null,'Level 1'),h('span',{className:'arrow'},'→'),h('span',null,'Level 2')))),
    h('section',{className:'auth-main'},h('div',{className:'auth-card'},h('div',{className:'auth-heading'},h('h2',null,mode==='login'?'Sign in':'Create submitter account'),h('p',null,mode==='login'?'Access your review workspace.':'Registration creates a submitter role only.')),
      h('form',{onSubmit:submit},mode==='register'&&h(Field,{label:'Full name'},h('input',{required:true,maxLength:100,value:name,onChange:e=>setName(e.target.value),autoComplete:'name'})),
        h(Field,{label:'Email address'},h('input',{type:'email',required:true,maxLength:180,value:email,onChange:e=>setEmail(e.target.value),placeholder:'name@example.com',autoComplete:'username'})),
        h(Field,{label:'Password'},h('input',{type:'password',required:true,minLength:mode==='register'?8:undefined,maxLength:72,value:password,onChange:e=>setPassword(e.target.value),autoComplete:mode==='register'?'new-password':'current-password'})),
        h(ErrorBox,{text:error}),notice&&h('div',{className:'success'},notice),h(Button,{type:'submit',kind:'primary full',disabled:busy},busy?'Please wait…':mode==='login'?'Sign in':'Create account')),
      h('p',{className:'auth-switch'},mode==='login'?'New here? ':'Already registered? ',h('button',{className:'link-button',type:'button',onClick:()=>{setMode(mode==='login'?'register':'login');setError('');setNotice('');setPassword('');}},mode==='login'?'Create account':'Sign in')),
      mode==='login'&&h('div',{className:'demo-accounts'},h('p',null,'Demo accounts (only if seeded by your backend):'),h('div',{className:'demo-row'},...[
        ['Submitter','asha@stagegate.test'],['Level 1','ravi@stagegate.test'],['Level 2','meena@stagegate.test']
      ].map(([label,value])=>h(Button,{key:value,kind:'secondary compact',onClick:()=>setEmail(value)},label))),h('small',null,'Use the private demo password configured on your backend.')))));
}
function StageTrack({submission,compact=false}){
  const stages=stageProgress(submission);
  return h('div',{className:cls('stage-track',compact&&'compact-track')},...stages.map((stage,i)=>h('div',{className:'stage-item '+stage.status,key:stage.id},
    h('div',{className:'stage-dot'},stage.status==='approved'?'✓':stage.status==='rejected'?'×':String(i+1)),
    h('div',{className:'stage-copy'},h('strong',null,stage.label),h('small',null,stage.status==='approved'?'Approved':stage.status==='rejected'?'Rejected':stage.status==='current'?'Awaiting review':'Not reached')))));
}
function Metric({label,value,kind}){return h('div',{className:'metric '+(kind||'')},h('div',{className:'metric-label'},label),h('strong',null,value??'—'));}
function Shell({user,children,onLogout,busy}){
  return h('div',{className:'shell'},h('aside',{className:'sidebar'},h(Brand),
    h('div',{className:'nav-group'},h('small',null,'WORKSPACE'),h('div',{className:'nav-active'},h('span',{className:'nav-icon'},'▤'),user.role==='SUBMITTER'?'My submissions':'Review queue')),
    h('div',{className:'sidebar-end'},h('div',{className:'profile'},h('div',{className:'avatar'},user.name?.slice(0,1).toUpperCase()||'?'),h('div',null,h('strong',null,user.name),h('small',null,ROLE_LABELS[user.role]||user.role))),
      h(Button,{kind:'sidebar-btn',onClick:onLogout,disabled:busy},'Sign out'))),
    h('main',{className:'workspace'},children));
}
function Modal({title,children,onClose,busy}){
  useEffect(()=>{const fn=e=>{if(e.key==='Escape'&&!busy)onClose();};document.addEventListener('keydown',fn);return()=>document.removeEventListener('keydown',fn);},[onClose,busy]);
  return h('div',{className:'modal-layer',onClick:e=>{if(e.target===e.currentTarget&&!busy)onClose();}},
    h('section',{className:'modal',role:'dialog','aria-modal':'true','aria-labelledby':'modal-heading'},h('header',{className:'modal-heading'},h('h2',{id:'modal-heading'},title),h(Button,{kind:'icon',onClick:onClose,disabled:busy,'aria-label':'Close dialog'},'×')),children));
}
function EditForm({view,onSave,onCancel,busy,error}){
  const s=view?.submission;
  const [title,setTitle]=useState(s?.title||''),[description,setDescription]=useState(s?.description||''),[referenceUrl,setReferenceUrl]=useState(s?.referenceUrl||'');
  return h('form',{onSubmit:e=>{e.preventDefault();onSave({title,description,referenceUrl,version:s?.version});}},h('div',{className:'modal-body'},
    h(Field,{label:'Submission title'},h('input',{required:true,maxLength:120,value:title,onChange:e=>setTitle(e.target.value),placeholder:'e.g. Final release readiness document',autoFocus:true})),
    h(Field,{label:'Description'},h('textarea',{required:true,maxLength:4000,value:description,onChange:e=>setDescription(e.target.value),placeholder:'Explain what should be reviewed and any relevant context.'})),
    h(Field,{label:'Reference link (optional)'},h('input',{type:'url',maxLength:500,value:referenceUrl,onChange:e=>setReferenceUrl(e.target.value),placeholder:'https://…'})),h(ErrorBox,{text:error})),
    h('footer',{className:'modal-actions'},h(Button,{onClick:onCancel,disabled:busy},'Cancel'),h(Button,{type:'submit',kind:'primary',disabled:busy},busy?'Saving…':s?'Save draft':'Create draft')));
}
function DecisionForm({view,decision,onSave,onCancel,busy,error}){
  const [remarks,setRemarks]=useState(''),s=view.submission,stage=currentStage(s),reject=decision==='REJECT';
  return h('form',{onSubmit:e=>{e.preventDefault();onSave({stageId:stage.id,decision,remarks,version:s.version});}},
    h('div',{className:'modal-body'},h('p',{className:'muted'},stage?.label,' · ',s.submissionNo),h('h3',null,s.title),
      h(Field,{label:reject?'Rejection reason (at least 10 characters)':'Review remarks (optional)'},h('textarea',{value:remarks,onChange:e=>setRemarks(e.target.value),required:reject,minLength:reject?10:undefined,maxLength:1000,autoFocus:true})),
      h(ErrorBox,{text:error})),
    h('footer',{className:'modal-actions'},h(Button,{onClick:onCancel,disabled:busy},'Back'),h(Button,{type:'submit',kind:reject?'danger':'primary',disabled:busy||reject&&remarks.trim().length<10},busy?'Saving…':reject?'Reject submission':'Approve stage')));
}
function Details({view,onAction,error,busy}){
  const s=view.submission;
  const actions=view.allowedActions||[];
  const labels={EDIT:'Edit draft',DELETE:'Delete draft',SUBMIT:'Submit for review',APPROVE:'Approve stage',REJECT:'Reject'};
  return h(React.Fragment,null,
    h('div',{className:'modal-body details'},h('div',{className:'detail-top'},h('div',null,h('div',{className:'request-number'},s.submissionNo),h('h2',null,s.title)),h(Badge,{status:s.status},stageLabel(s))),
      h(StageTrack,{submission:s}),
      h('div',{className:'detail-grid'},h('div',null,h('span',null,'Submitted by'),h('strong',null,s.owner?.name||'—')),h('div',null,h('span',null,'Current reviewer'),h('strong',null,s.assignee?.name||'—')),
      h('div',null,h('span',null,'Created'),h('strong',null,formatDate(s.createdAt))),h('div',null,h('span',null,'Finalized'),h('strong',null,formatDate(s.finalizedAt)))),
      h('h3',null,'Submission details'),h('p',{className:'description'},s.description),
      s.referenceUrl&&/^https?:\/\//i.test(s.referenceUrl)&&h('p',null,h('a',{href:s.referenceUrl,target:'_blank',rel:'noopener noreferrer'},'Open reference link ↗')),
      h('h3',{className:'section-title'},'Review decisions'),
      s.reviews?.length?h('div',{className:'review-list'},...s.reviews.map((r,i)=>h('article',{key:i,className:'review-card'},h('div',{className:'review-head'},h('strong',null,s.stages.find(x=>x.id===r.stageId)?.label||r.stageId),h(Badge,{status:r.decision==='APPROVE'?'APPROVED':'REJECTED'},r.decision==='APPROVE'?'Approved':'Rejected')),
        h('small',null,r.actor?.name,' · ',formatDate(r.at)),h('p',null,r.remarks||'No remarks.')))):h('p',{className:'muted'},'No review decisions yet.'),
      h('h3',{className:'section-title'},'Activity history'),
      h('ol',{className:'timeline'},...(s.history||[]).map((event,i)=>h('li',{key:i},h('strong',null,event.action.replaceAll('_',' ').toLowerCase()),h('small',null,event.actor?.name||'System',' · ',formatDate(event.at)),event.remarks&&h('p',null,event.remarks)))),
      h(ErrorBox,{text:error})),
    h('footer',{className:'modal-actions'},actions.length?actions.map(a=>h(Button,{key:a,kind:a==='DELETE'||a==='REJECT'?'danger':a==='SUBMIT'||a==='APPROVE'?'primary':'secondary',disabled:busy,onClick:()=>onAction(a)},labels[a]||a)):h('p',{className:'muted'},'No further actions are available for this role.')));
}
function Table({page,loading,onOpen}){
  if(loading)return h('div',{className:'empty'},'Loading submissions…');
  if(!page?.content?.length)return h('div',{className:'empty'},h('strong',null,'No matching submissions'),h('p',null,'Create a draft or change your filters.'));
  return h('div',{className:'table-scroll'},h('table',null,h('thead',null,h('tr',null,...['Submission','Status','Review progress','Owner','Current reviewer','Updated',''].map((label,i)=>h('th',{key:i,scope:'col'},label)))),
    h('tbody',null,...page.content.map(view=>{const s=view.submission;return h('tr',{key:s.id},h('td',{className:'table-title'},h('button',{className:'title-link',onClick:()=>onOpen(s.id)},s.title),h('small',null,s.submissionNo)),
      h('td',null,h(Badge,{status:s.status},stageLabel(s))),h('td',null,h(StageTrack,{submission:s,compact:true})),
      h('td',null,s.owner?.name||'—'),h('td',null,s.assignee?.name||'—'),h('td',null,formatDate(s.updatedAt)),
      h('td',null,h(Button,{kind:'compact',onClick:()=>onOpen(s.id)},'Open →')));}))));
}
function Workspace({user,onLogout,onSessionExpired}){
  const reviewer=user.role!=='SUBMITTER';
  const [filter,setFilter]=useState({q:'',status:'',assignedOnly:reviewer,page:0,size:10,sort:'updatedAt'}),[search,setSearch]=useState(''),[data,setData]=useState(null),[counts,setCounts]=useState(null),[loading,setLoading]=useState(true),[error,setError]=useState(''),[reload,setReload]=useState(0),[busy,setBusy]=useState(false),[modal,setModal]=useState(null),[selected,setSelected]=useState(null),[modalError,setModalError]=useState(''),[toast,setToast]=useState('');
  useEffect(()=>{let current=true;setLoading(true);setError('');
    Promise.all([api.list(filter),api.dashboard()]).then(([d,c])=>{if(current){setData(d);setCounts(c);if(d.totalPages>0&&d.page>=d.totalPages)setFilter(f=>({...f,page:d.totalPages-1}));}})
      .catch(e=>{if(current){if(e.status===401)onSessionExpired();else setError(message(e));}}).finally(()=>{if(current)setLoading(false);});
    return()=>{current=false;};
  },[filter,reload,onSessionExpired]);
  useEffect(()=>{if(!toast)return;const t=setTimeout(()=>setToast(''),3800);return()=>clearTimeout(t);},[toast]);
  function fail(e){if(e.status===401)onSessionExpired();else setModalError(message(e));}
  function close(){setModal(null);setSelected(null);setModalError('');}
  function updateFilter(key,value){setFilter(f=>({...f,[key]:value,page:0}));}
  function refresh(){setReload(x=>x+1);}
  async function open(id){setBusy(true);setModalError('');try{setSelected(await api.get(id));setModal('detail');}catch(e){if(e.status===401)onSessionExpired();else setError(message(e));}finally{setBusy(false);}}
  async function save(payload){setBusy(true);setModalError('');try{
    const next=selected?await api.update(selected.submission.id,payload):await api.create(payload);
    setSelected(next);setModal('detail');setToast(selected?'Draft updated.':'Draft created.');refresh();
  }catch(e){fail(e);}finally{setBusy(false);}}
  async function decide(payload){setBusy(true);setModalError('');try{
    setSelected(await api.review(selected.submission.id,payload));setModal('detail');setToast(payload.decision==='APPROVE'?'Stage approved.':'Submission rejected.');refresh();
  }catch(e){fail(e);}finally{setBusy(false);}}
  async function action(name){setModalError('');
    if(name==='EDIT'){setModal('edit');return;}
    if(['APPROVE','REJECT'].includes(name)){setModal(name);return;}
    if(name==='DELETE'&&!window.confirm('Delete this unsubmitted draft?'))return;
    setBusy(true);try{
      if(name==='SUBMIT'){setSelected(await api.submit(selected.submission.id,selected.submission.version));setToast('Submitted to Level 1 review.');}
      if(name==='DELETE'){await api.remove(selected.submission.id,selected.submission.version);close();setToast('Draft deleted.');}
      refresh();
    }catch(e){fail(e);}finally{setBusy(false);}
  }
  async function logout(){setBusy(true);try{await api.logout();onLogout();}catch(e){if(e.status===401)onLogout();else setError(message(e));}finally{setBusy(false);}}
  return h(Shell,{user,onLogout:logout,busy},
    h('header',{className:'topbar'},h('div',null,h('div',{className:'context'},'WORKSPACE / ',ROLE_LABELS[user.role]),h('h1',null,reviewer?'Review workspace':'My submissions'),h('p',null,reviewer?'Review your assigned stage. Earlier approvals are verified by the server.':'Create submissions and follow every stage to final sign-off.')),
      !reviewer&&h(Button,{kind:'primary',onClick:()=>{setSelected(null);setModalError('');setModal('new');}},'+ New submission')),
    h('section',{className:'metrics'},h(Metric,{label:reviewer?'Visible submissions':'All submissions',value:counts?.total}),h(Metric,{label:reviewer?'Awaiting my review':'In review',value:reviewer?counts?.awaitingMyReview:counts?.pending,kind:'pending'}),h(Metric,{label:'Final approved',value:counts?.approved,kind:'approved'}),h(Metric,{label:'Rejected',value:counts?.rejected,kind:'rejected'})),
    h(ErrorBox,{text:error}),h('section',{className:'panel'},h('header',{className:'panel-heading'},h('div',null,h('h2',null,reviewer?'Submission queue':'Submission register'),h('p',null,(data?.totalElements??0)+' matching submissions')),h(Button,{onClick:refresh},'Refresh')),
      h('div',{className:'filters'},h('form',{className:'search',onSubmit:e=>{e.preventDefault();updateFilter('q',search);}},h('input',{value:search,onChange:e=>setSearch(e.target.value),placeholder:'Search title or submission ID','aria-label':'Search submissions'}),h(Button,{type:'submit',kind:'secondary'},'Search')),
        h('select',{value:filter.status,onChange:e=>updateFilter('status',e.target.value),'aria-label':'Filter by status'},h('option',{value:''},'All statuses'),...Object.entries(STATUS_LABELS).map(([value,label])=>h('option',{key:value,value},label))),
        reviewer&&h('select',{value:String(filter.assignedOnly),onChange:e=>updateFilter('assignedOnly',e.target.value==='true'),'aria-label':'Review scope'},h('option',{value:'true'},'My active queue'),h('option',{value:'false'},'Queue + reviewed history')),
        h('select',{value:filter.sort,onChange:e=>updateFilter('sort',e.target.value),'aria-label':'Sort submissions'},h('option',{value:'updatedAt'},'Recently updated'),h('option',{value:'createdAt'},'Recently created')),
        h(Button,{kind:'secondary',onClick:()=>{setSearch('');setFilter({q:'',status:'',assignedOnly:reviewer,page:0,size:10,sort:'updatedAt'});}},'Clear')),
      h(Table,{page:data,loading,onOpen:open}),h('footer',{className:'pagination'},h('span',null,'Page ',(data?.page??0)+1,' of ',Math.max(1,data?.totalPages??0)),h('div',null,
        h(Button,{kind:'compact',disabled:filter.page===0||loading,onClick:()=>setFilter(f=>({...f,page:Math.max(0,f.page-1)}))},'Previous'),
        h(Button,{kind:'compact',disabled:!data||data.last||loading,onClick:()=>setFilter(f=>({...f,page:f.page+1}))},'Next')))),
    modal&&h(Modal,{title:modal==='new'?'Create submission':modal==='edit'?'Edit draft':modal==='APPROVE'?'Approve review stage':modal==='REJECT'?'Reject submission':'Submission details',onClose:close,busy},
      modal==='new'||modal==='edit'?h(EditForm,{key:modal,view:modal==='edit'?selected:null,onSave:save,onCancel:()=>modal==='edit'?setModal('detail'):close(),busy,error:modalError}):
      modal==='APPROVE'||modal==='REJECT'?h(DecisionForm,{key:modal,view:selected,decision:modal,onSave:decide,onCancel:()=>setModal('detail'),busy,error:modalError}):
      selected&&h(Details,{view:selected,onAction:action,busy,error:modalError})),
    toast&&h('div',{className:'toast',role:'status'},toast));
}
function App(){
  const [user,setUser]=useState(null),[loading,setLoading]=useState(true),[authError,setAuthError]=useState('');
  const expired=React.useCallback(()=>{setUser(null);setAuthError('Your session expired. Sign in again.');},[]);
  const logout=React.useCallback(()=>{setUser(null);setAuthError('');},[]);
  useEffect(()=>{let current=true;api.me().then(u=>{if(current)setUser(u);}).catch(e=>{if(current&&e.status!==401)setAuthError(message(e));}).finally(()=>{if(current)setLoading(false);});return()=>{current=false;};},[]);
  if(loading)return h('main',{className:'startup'},mark(),h('h2',null,'StageGate'),h('p',null,'Connecting to the review workspace…'));
  return user?h(Workspace,{key:user.id,user,onLogout:logout,onSessionExpired:expired}):h(AuthScreen,{onLogin:u=>{setAuthError('');setUser(u);},initialError:authError});
}
createRoot(document.getElementById('root')).render(h(App));
