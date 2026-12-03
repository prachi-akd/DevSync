# SecureAPI

Ownership-aware automated framework for detecting **Broken Object Level Authorization (BOLA / IDOR)**
vulnerabilities in RESTful APIs.

Research title: *Design and Evaluation of an Ownership-Aware Automated Framework for Detecting Broken
Object Level Authorization Vulnerabilities in RESTful APIs*.

The framework compares a **baseline scanner** (conventional cross-account identifier replay, judged by
HTTP status) with a **proposed ownership-aware scanner** (hybrid ownership analysis, pruned test
generation, and response/state verification). Evaluation against a controlled lab target measures
detection, false-positive reduction, consistency across REST operations, and request efficiency.

> For authorized security research only. Obtain written permission before scanning any API you do not own.

## Repository layout

| Path | Role |
|---|---|
| [`secureapi-target-api/`](secureapi-target-api/) | Intentionally configurable Student Management lab API (port **8081**) |
| [`secureapi-scanner/`](secureapi-scanner/) | Scanner backend: discovery, ownership analysis, both approaches, evaluation, reports (port **8080**) |
| [`frontend/`](frontend/) | React research console (Vite; proxied to the scanner in development) |
| [`deploy/`](deploy/) | Nginx, systemd units, env examples, EC2 install script |
| [`docs/`](docs/) | Architecture, research evaluation method, AWS deployment |
| [`scripts/lab-demo.sh`](scripts/lab-demo.sh) | One-shot comparative scan against the lab target |

## Stack

- **Frontend:** React 18, JavaScript, CSS3, Axios, React Router, Vite
- **Backend:** Java 21, Spring Boot 4.2, Spring Security (JWT), Spring Data JPA, Maven
- **Scanner HTTP:** JDK `HttpClient`, Jackson 3, OpenAPI 3 / Swagger 2 parsing
- **Data:** H2 (local/lab default) or MySQL 8 / AWS RDS (`mysql` profile)
- **Deployment:** EC2, Nginx reverse proxy, systemd

No additional runtimes were introduced beyond this stack. Vite is used only as the React build tool
(equivalent to a static Nginx deploy); H2 is the disposable lab/test database and is not required in
production.

## Quick start (local)

Requires **JDK 21+** (the project compiles with `--release 21`), **Maven** (or `./mvnw`), **Node.js 20+**,
**curl** and **jq** for the demo script.

```bash
# Terminal 1 — lab target
cd secureapi-target-api && mvn spring-boot:run

# Terminal 2 — scanner
cd secureapi-scanner && mvn spring-boot:run

# Terminal 3 — UI (optional)
cd frontend && npm install && npm run dev
# open http://localhost:5173

# Comparative demo (MIXED scenario by default)
./scripts/lab-demo.sh MIXED FORBIDDEN
```

Or build everything from the aggregator:

```bash
./mvnw -q -B verify          # both Java modules + tests
cd frontend && npm ci && npm run build
```

### Lab accounts (target API)

| Username | Password | Role |
|---|---|---|
| alice | Alice@12345 | owns students 101, 102 |
| bob | Bob@12345 | owns 201, 202; READ share on 102 |
| carol | Carol@12345 | no students (false-positive trap) |
| admin | Admin@12345 | CONTROL account for reset / ground truth / scenarios |

Shares (102→bob READ, 202→alice WRITE) are deliberate legitimate non-owner access so a status-only
baseline can be scored for false positives.

## Research workflow

1. Start the lab target and set a scenario (`SECURE`, `FULLY_VULNERABLE`, `VULNERABLE_READ`, …).
2. In the console: register → create a target pointing at `http://localhost:8081` → import `/v3/api-docs`
   → add alice/bob/carol as `TEST_USER` and admin as `CONTROL`.
3. Run a **COMPARATIVE** scan (or an **experiment** that sweeps multiple scenario presets).
4. Open the scan comparison: precision / recall / F1 / FPR and request counts for both approaches.
5. Export HTML/JSON/CSV reports for the thesis appendix.

See [docs/RESEARCH.md](docs/RESEARCH.md) for the evaluation universe, metrics and ablation options.

## Security constraints

- Target credentials are stored **AES-256-GCM encrypted**; tokens never appear in logs, reports or the UI.
- The scanner refuses link-local destinations (including the EC2 instance-metadata address).
- Every lookup of another researcher's target returns **404** (the scanner API is itself BOLA-safe).
- The lab target must **not** be exposed publicly when running a vulnerable scenario; Nginx only proxies
  the scanner.

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Research evaluation](docs/RESEARCH.md)
- [AWS EC2 / RDS deployment](docs/DEPLOYMENT-AWS.md)
- [Target API](secureapi-target-api/README.md)
- [Scanner API](secureapi-scanner/README.md)
- [Frontend](frontend/README.md)
