# Command Cheatsheet

## Start / Stop

```bash
docker compose up -d
docker compose down
```

## Reset Demo Data

```bash
./scripts/reset-demo-data.sh
```

## Optional: Step-by-Step (No Seed)

```bash
SEED_SPICEDB=false docker compose up -d
```

## Service Status and Logs

```bash
docker compose ps
docker compose logs -f spicedb
docker compose logs -f gitty-api
docker compose logs -f gitty-git
```

## Health Endpoints

```bash
curl -s http://localhost:8080/actuator/health
curl -s http://localhost:8081/actuator/health
```

## Slidev Deck

```bash
npm --prefix presentation install
npm --prefix presentation run dev
npm --prefix presentation run build
npm --prefix presentation run export
```

## Example Git PAT Clone (Alice)

```bash
git clone http://alice:gitty_pat_a1b2c3d4_demo-alice-acme-token-for-gitty@localhost:8081/acme/backend-api.git
```
