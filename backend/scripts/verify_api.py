#!/usr/bin/env python3
"""Live integration test against your local or deployed StageGate API. Creates two test submissions."""
import os,sys,json,http.cookiejar,urllib.request,urllib.error,datetime,uuid
BASE=os.getenv("API_BASE","http://localhost:8080").rstrip("/")
PASSWORD=os.environ.get("DEMO_PASSWORD")
if not PASSWORD:
    sys.exit("Set DEMO_PASSWORD to the password used when seeding demo accounts.")
class Client:
    def __init__(self,email=None):
        self.opener=urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        self.token=None
        if email:
            self.token=self.call("/api/auth/csrf",expect=200)["token"]
            self.call("/api/auth/login","POST",{"email":email,"password":PASSWORD})
    def call(self,path,method="GET",body=None,expect=200):
        headers={"Accept":"application/json"}
        if method!="GET":
            headers["X-XSRF-TOKEN"]=self.token or self.call("/api/auth/csrf")["token"]
        raw=None if body is None else json.dumps(body).encode()
        if raw is not None:headers["Content-Type"]="application/json"
        try:
            with self.opener.open(urllib.request.Request(BASE+path,raw,headers,method=method),timeout=45) as result:
                status=result.status;data=json.load(result)
        except urllib.error.HTTPError as e:
            status=e.code;data=json.loads(e.read())
        if status!=expect:raise AssertionError(f"{method} {path}: expected {expect}, got {status}: {data}")
        return data.get("data") if data.get("success") else data
def passed(name):print("PASS",name)
def create(u,label):
    return u.call("/api/submissions","POST",{"title":label+" "+uuid.uuid4().hex[:8],"description":"Live API integration test of strict review sequence.","referenceUrl":""},201)["submission"]
def submit(c,s):
    return c.call(f"/api/submissions/{s['id']}/submit","POST",{"version":s["version"]})["submission"]
def decide(c,s,stage,action,expected=200):
    return c.call(f"/api/submissions/{s['id']}/review","POST",{"stageId":stage,"decision":action,"remarks":"Integration test decision approved or rejected.","version":s["version"]},expected)
def main():
    anon=Client()
    assert anon.call("/api/health")["database"]=="CONNECTED";passed("MongoDB health")
    anon.call("/api/submissions",expect=401);passed("protected API")
    u=Client("asha@stagegate.test");l1=Client("ravi@stagegate.test");l2=Client("meena@stagegate.test")
    assert u.call("/api/auth/me")["role"]=="SUBMITTER"
    assert l1.call("/api/auth/me")["role"]=="REVIEWER_LEVEL_1"
    assert l2.call("/api/auth/me")["role"]=="REVIEWER_LEVEL_2";passed("exact roles")
    draft=create(u,"Workflow happy path")
    draft=u.call(f"/api/submissions/{draft['id']}","PUT",{"title":draft["title"]+" edited","description":draft["description"],"referenceUrl":"","version":draft["version"]})["submission"]
    s=submit(u,draft);assert s["status"]=="PENDING" and s["stageIndex"]==0;passed("draft/edit/submit Level 1")
    decide(l2,s,"LEVEL_2","APPROVE",409);passed("Level 2 bypass rejected by backend")
    decide(u,s,"LEVEL_1","APPROVE",403);passed("submitter cannot review")
    s=decide(l1,s,"LEVEL_1","APPROVE")["submission"];assert s["stageIndex"]==1 and s["status"]=="PENDING";passed("Level 1 approval unlocks Level 2")
    decide(l1,s,"LEVEL_1","APPROVE",409);passed("duplicate Level 1 decision rejected")
    s=decide(l2,s,"LEVEL_2","APPROVE")["submission"];assert s["status"]=="APPROVED";passed("Level 2 final sign-off")
    decide(l2,s,"LEVEL_2","APPROVE",409);passed("duplicate final decision rejected")
    p=u.call(f"/api/submissions/{s['id']}")["submission"];assert len(p["reviews"])==2 and p["status"]=="APPROVED";passed("persisted decisions")
    history=u.call(f"/api/submissions/{s['id']}/history");assert any(h["stageId"]=="LEVEL_2" for h in history);passed("review history retrievable")
    rejected=submit(u,create(u,"Workflow rejected path"));rejected=decide(l1,rejected,"LEVEL_1","REJECT")["submission"];assert rejected["status"]=="REJECTED";decide(l2,rejected,"LEVEL_2","APPROVE",409);passed("Level 1 rejection stops workflow")
    u.call("/api/auth/logout","POST");u.call("/api/auth/me",expect=401);passed("logout revokes session")
    print("LIVE API VERIFICATION: ALL CHECKS PASSED")
if __name__=="__main__":main()
