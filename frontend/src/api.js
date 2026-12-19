export class ApiError extends Error {
  constructor(status,code,message,details={}){super(message);this.status=status;this.code=code;this.details=details;}
}
function cookieToken(){
  try{const token=document.cookie.split(';').map(s=>s.trim()).find(s=>s.startsWith('XSRF-TOKEN='));return token?decodeURIComponent(token.slice(11)):null;}catch{return null;}
}
export async function csrf(){
  let res;
  try{res=await fetch('/api/auth/csrf',{credentials:'same-origin',cache:'no-store',headers:{Accept:'application/json'}});}
  catch{throw new ApiError(0,'CONNECTION','Could not connect to the API. Check that the backend is running.');}
  const body=await res.json().catch(()=>({}));
  if(!res.ok||!body.token)throw new ApiError(res.status,'CSRF',body.message||'Unable to initialize secure session.');
  return body.token;
}
export async function request(path,{method='GET',body}={}){
  method=method.toUpperCase();
  const headers={Accept:'application/json'};
  if(!['GET','HEAD','OPTIONS'].includes(method))headers['X-XSRF-TOKEN']=cookieToken()||await csrf();
  if(body!==undefined)headers['Content-Type']='application/json';
  let res;
  try{res=await fetch(path,{method,headers,credentials:'same-origin',cache:'no-store',...(body===undefined?{}:{body:JSON.stringify(body)})});}
  catch{throw new ApiError(0,'CONNECTION','Backend unavailable. Check the server connection.');}
  const data=await res.json().catch(()=>({}));
  if(!res.ok||data.success===false)throw new ApiError(res.status,data.code,data.message||'Server returned HTTP '+res.status,data.errors||{});
  return Object.hasOwn(data,'data')?data.data:data;
}
const path=id=>'/api/submissions/'+encodeURIComponent(id);
export const api={
  login:async body=>{await csrf();return request('/api/auth/login',{method:'POST',body});},
  register:async body=>{await csrf();return request('/api/auth/register',{method:'POST',body});},
  me:()=>request('/api/auth/me'),
  logout:()=>request('/api/auth/logout',{method:'POST'}),
  workflow:()=>request('/api/workflow'),
  dashboard:()=>request('/api/dashboard'),
  list:filters=>request('/api/submissions?'+new URLSearchParams(Object.entries(filters).filter(([,v])=>v!==''&&v!=null))),
  get:id=>request(path(id)),
  create:body=>request('/api/submissions',{method:'POST',body}),
  update:(id,body)=>request(path(id),{method:'PUT',body}),
  submit:(id,version)=>request(path(id)+'/submit',{method:'POST',body:{version}}),
  review:(id,body)=>request(path(id)+'/review',{method:'POST',body}),
  remove:(id,version)=>request(path(id)+'?version='+encodeURIComponent(version),{method:'DELETE'})
};
