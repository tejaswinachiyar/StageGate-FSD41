# StageGate | FSD-41 frontend

React role-specific workspace for the Multi-Level Review and Sign-Off System. Submitters create drafts, submit and track progress. Level 1 and Level 2 reviewers see their own assigned queues, approve/reject and view history. The interface uses backend-provided allowedActions rather than assuming role-based buttons are authorization. The backend independently validates every operation.

## Stack and integration
React 19, Vite 6, responsive CSS, native Fetch. The frontend sends relative /api requests. Vite proxies to localhost:8080 in development, and a hosting rewrite proxies to the deployed backend in production. JWT is an HttpOnly cookie, not localStorage. CSRF token is read from the cookie or fetched from the backend and supplied on write requests.

## Run locally
Start the backend first, then with Node.js 20+:

```bash
npm install
npm test
npm run build
npm run dev
```

Open http://localhost:5173. If your backend uses another port, set BACKEND_URL before starting Vite. Use the locally seeded demo accounts described in START_HERE.md; register a separate submitter if desired.

## Deploy
1. Create and push this directory into a separate GitHub repository.
2. Once the backend is deployed, copy vercel.json.example to vercel.json and replace its placeholder backend domain with your actual HTTPS backend host. Commit the file; it must contain no secrets.
3. Import this repository into Vercel as a Vite project. Build: npm run build; output directory: dist. The /api rewrite keeps browser requests same-origin. The backend should use secure cookies in deployed HTTPS.
4. Test real authentication, create/submit, Level 1 approval, Level 2 approval, rejection and history on the hosted frontend. Verify that requests and response cookies pass through the rewrite. Only then add the actual live links to the READMEs.

## Verification
11 dependency-free helper/mocked-fetch tests passed here. JavaScript syntax checked successfully. The React dependency install, production build, real browser/API integration and live deployment remain to be verified.

## Links
- Frontend repository: pending creation
- Backend repository: pending creation
- Frontend live URL: pending deployment
- Backend live URL: pending deployment
