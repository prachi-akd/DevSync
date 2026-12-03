# secureapi-scanner

Scanner backend for SecureAPI. Discovers REST operations from OpenAPI/Swagger, builds an ownership
graph from multiple sources, runs a **baseline** and/or **ownership-aware** BOLA approach, evaluates
findings against optional lab ground truth, and produces research reports.

## Run

```bash
cd secureapi-scanner
mvn spring-boot:run          # H2 file DB under ./data, port 8080
mvn test                     # unit + API integration tests
```

MySQL / RDS:

```bash
export SPRING_PROFILES_ACTIVE=mysql
export DB_URL='jdbc:mysql://host:3306/secureapi_scanner?createDatabaseIfNotExist=true&serverTimezone=UTC'
export DB_USERNAME=... DB_PASSWORD=...
export SCANNER_JWT_SECRET='...'          # ≥ 32 bytes
export SCANNER_ENCRYPTION_KEY='...'      # independent secret for credential encryption
java -jar target/secureapi-scanner-1.0.0-SNAPSHOT.jar
```

- API / Swagger: `http://localhost:8080/swagger-ui.html`
- Health: `GET /api/health`

## Module map

| Package | Responsibility |
|---|---|
| `auth` | Researcher registration/login, JWT, `CurrentUser` |
| `crypto` | AES-GCM encryption of stored target passwords/tokens |
| `target` | Target CRUD (owner-scoped; foreign IDs → 404) |
| `account` | Test/control accounts, login session factory |
| `spec` | OpenAPI 3 / Swagger 2 import, endpoint analysis |
| `identifier` | Identifier name/type/role heuristics |
| `discovery` | Collection harvesting → observations |
| `ownership` | Hybrid ownership graph + user declarations |
| `engine` | Lab client, generators, executor, verifier, approach runner |
| `scan` | Scan lifecycle, async launch, cancel, comparison DTO |
| `finding` | Persisted findings, review workflow |
| `evaluation` | Ground-truth confusion matrix and efficiency |
| `experiment` | Multi-scenario comparative campaigns + CSV |
| `report` | JSON / escaped HTML reports |
| `dashboard` | Summary counts + health |

## Scan modes

| Mode | Approaches |
|---|---|
| `BASELINE` | Identifier replay; 2xx (including soft-denial bodies) ⇒ vulnerable |
| `OWNERSHIP_AWARE` | Skip legitimate pairs; verify unauthorized effect |
| `COMPARATIVE` | Both approaches on a freshly reset target |

Scan options (ablation): `ownershipSources`, `trustObservedAccess`, `testUuidVariants`,
`neighborEnumeration`, `includeMutatingTests`, `isolateMutatingTests`, `resetBeforeRun`,
`requestDelayMs`, `maxRequests`.

## Security notes

- Tokens are redacted from evidence, `toString()`, logs and reports.
- `DestinationPolicy` blocks link-local / metadata IPs; private networks require
  `SCANNER_ALLOW_PRIVATE_NETWORKS=true` (default in lab).
- Bootstrap an admin once with `SCANNER_ADMIN_PASSWORD`, then remove it from the environment.
