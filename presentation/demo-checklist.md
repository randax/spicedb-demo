# Demo Checklist

## 1) Environment Preflight (T-30 to T-10)

- `docker compose ps` shows all critical services running:
  - `gitty-frontend`, `gitty-api`, `gitty-git`, `spicedb`, `postgresql`, `zitadel`
- Frontend loads: `http://localhost:3000`
- Playground loads: `http://localhost:3000/playground`
- API health: `http://localhost:8080/actuator/health`
- Git health: `http://localhost:8081/actuator/health`
- Debug panel toggle is visible and working.

## 2) Data State

Pick one mode and verify it:

- Seeded full demo mode:
  - `SEED_SPICEDB=true` behavior (default), relationships present.
- Step-by-step mode:
  - started with `SEED_SPICEDB=false` and intentionally sparse graph.

## 3) Login Sanity

- Verify at least these users can log in:
  - Alice, Bob, Henry.
- Verify quick context switch path works (sign-out then sign-in).

## 4) Demo Reliability Triggers

If any of these fail, switch to fallback plan:

- Playground schema tab not responsive.
- Permission checks timing out or returning unstable errors.
- Relationship graph not rendering.
- Auth loop or session mismatch between tabs.

## 5) Time Control

- Hard stop markers prepared:
  - At ~20 min: enter live demo.
  - At ~33 min: exit demo and summarize.
- If behind schedule, skip optional steps in runbook section 4 and 5.
