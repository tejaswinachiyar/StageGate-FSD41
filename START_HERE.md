# StageGate — FSD-41 Multi-Level Review and Sign-Off System

This archive contains two separate source projects. It is based on the supplied FSD-41 assignment, not the trainer's enterprise example. Level 2 is the final sign-off.

## 1. Extract on your Mac
Save the ZIP to Documents and double-click it in Finder. Move the extracted **FSD41** folder directly into Documents. The required paths are:
- `~/Documents/FSD41/backend/pom.xml`
- `~/Documents/FSD41/frontend/package.json`

Keep this final project separate from the earlier Java_FSD_Exercise repository.

## 2. Start the backend (Mac Terminal window 1)
Ensure your installed local MongoDB service is running. Use Java 21.

```bash
cd ~/Documents/FSD41/backend
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
export JWT_SECRET="$(openssl rand -base64 48)"
export DEMO_ENABLED=true
export DEMO_PASSWORD='StageGateLocal@2026'
mvn clean test
mvn spring-boot:run
```

The sample password is only for the local classroom demo. Never reuse it on a public deployment. Demo accounts are seeded only once; changing the environment variable later does not reset their stored passwords. Confirm BUILD SUCCESS for the test command and look for Started StageGateApplication in the running server. Keep this window open.

If port 8080 is occupied, stop the earlier Spring application first or set PORT=8082 and use BACKEND_URL=http://localhost:8082 in the frontend and API_BASE=http://localhost:8082 in the test script.

## 3. Start the frontend (Mac Terminal window 2)
Run `node -v` first. If Node.js is absent, install it via `brew install node`. Node 20+ is required.

```bash
cd ~/Documents/FSD41/frontend
npm install
npm test
npm run build
npm run dev
```

Open http://localhost:5173. Leave both Terminal windows running.

| Role | Demo email |
|---|---|
| Submitter | asha@stagegate.test |
| Level 1 reviewer | ravi@stagegate.test |
| Level 2 reviewer | meena@stagegate.test |

Each uses the local DEMO_PASSWORD specified in step 2. You may also register a new Submitter. Reviewer roles are provisioned on the backend, not self-selected during registration.

## 4. Test the workflow
1. Sign in as Asha, create a draft, open it, and choose Submit for review.
2. Sign out and sign in as Meena. The unreviewed submission must not be present in her active queue.
3. Sign out and sign in as Ravi. Open the request, approve Level 1.
4. Sign in as Meena. Open it, approve Level 2. The submission becomes Final approved.
5. Return to Asha: confirm both decisions and the chronological history. Repeat with a Level 1 rejection: Level 2 must never receive it.
6. Automated live API verification, including direct bypass attempts (Terminal window 3):

```bash
cd ~/Documents/FSD41/backend
export DEMO_PASSWORD='StageGateLocal@2026'
python3 scripts/verify_api.py
```

This creates example submissions; it does not delete prior user data. Save your actual successful output and screenshots for evaluation.

## 5. Deliverables
Only after the local tests pass, create two empty GitHub repositories (do not initialize them with README files):
- `FSD41-Review-Backend`
- `FSD41-Review-Frontend`

From each corresponding directory separately use git init, git add ., git commit, git branch -M main, git remote add origin (the actual repository HTTPS URL), and git push -u origin main. Keep passwords, JWT signing keys and database connection strings out of both repositories.

Deploy the backend, then frontend, following their README instructions. Record the real GitHub and live service links in both READMEs. The assignment expects a deployed MongoDB-backed API and a deployed frontend. No live links are provided in this archive because deployment has not occurred.

Included verification: the dependency-free workflow policy suite passed 22 checks; the frontend's dependency-free helper and mocked API tests passed 11 checks. Java syntax was parsed successfully. Full Maven dependency resolution/build, MongoDB runtime tests, frontend build/browser tests and deployment must still be performed on your device.
