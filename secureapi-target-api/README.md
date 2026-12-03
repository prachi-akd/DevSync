# secureapi-target-api

The controlled testing environment for **SecureAPI** (an ownership-aware BOLA detection framework). It is a
Student Management REST API whose object-level authorization can be switched, per operation, between
**SECURE** and **VULNERABLE** so the baseline and the proposed scanners can be evaluated against a known
ground truth.

> For authorized security research only. Never deploy a vulnerable scenario on a publicly reachable host
> without network restrictions.

## Stack

Java 21, Spring Boot 4.2, Spring Security 7 (OAuth2 resource server for HS256 JWT validation, using the
Nimbus library bundled with Spring Security, so no separate JWT dependency is needed), Spring Data JPA /
Hibernate, springdoc-openapi, MySQL 8 (`mysql` profile). An in-memory H2 database is the default because
the lab data is disposable and reset on every start; it is also used by the tests.

## Running

```bash
cd secureapi-target-api
mvn spring-boot:run                                   # H2, port 8081, SECURE scenario
TARGET_SCENARIO=VULNERABLE_READ mvn spring-boot:run   # start in a vulnerable scenario
mvn test                                              # 32 integration tests
```

MySQL / AWS RDS:

```bash
export SPRING_PROFILES_ACTIVE=mysql
export DB_URL='jdbc:mysql://<host>:3306/secureapi_target?useSSL=true&serverTimezone=UTC'
export DB_USERNAME=secureapi DB_PASSWORD='...'
export TARGET_JWT_SECRET='<random string of at least 32 bytes>'
java -jar target/secureapi-target-api-1.0.0-SNAPSHOT.jar
```

- Swagger UI: `http://localhost:8081/swagger-ui.html`
- OpenAPI: `http://localhost:8081/v3/api-docs` (JSON) and `/v3/api-docs.yaml`
- Exported copies: [`openapi/secureapi-target-api.yaml`](openapi/secureapi-target-api.yaml) and `.json`

## Configuration

| Property / environment variable | Default | Purpose |
|---|---|---|
| `TARGET_PORT` | `8081` | HTTP port |
| `TARGET_JWT_SECRET` | dev-only value | HS256 signing key, must be at least 32 bytes |
| `TARGET_JWT_TTL` | `60m` | Token lifetime |
| `TARGET_SCENARIO` | `SECURE` | Startup scenario preset |
| `TARGET_DENIAL_STYLE` | `FORBIDDEN` | How secure endpoints signal denial |
| `TARGET_SCENARIO_OVERRIDES_<ACTION>` | none | Per-action override, e.g. `TARGET_SCENARIO_OVERRIDES_PATCH=VULNERABLE` |
| `TARGET_RESET_ON_STARTUP` | `true` | Restore the dataset on every start |
| `TARGET_PASSWORD_ALICE` / `_BOB` / `_CAROL` / `_ADMIN` | `Alice@12345`, ... | Seed account passwords |

## Experimental dataset

The IDs and UUIDs are deterministic (name-based UUIDs), so every reset recreates exactly the same objects.

| User | ID | Role | Owns | Shared with them |
|---|---|---|---|---|
| alice (User A) | 1 | USER | 101, 102 | 202 (WRITE) |
| bob (User B) | 2 | USER | 201, 202 | 102 (READ) |
| carol (User C) | 3 | USER | none | none |
| admin | 99 | ADMIN | none | can access everything |

The shares are deliberate **false-positive traps**: when bob reads 102, or alice updates 202, the access is
legitimate even though they are not the owner. Students created at runtime get IDs from 1001 upwards and a
random UUID.

## Intended authorization rules (ground truth)

| Caller | GET | PUT / PATCH | DELETE |
|---|---|---|---|
| Owner | yes | yes | yes |
| READ share | yes | no | no |
| WRITE share | yes | yes | no |
| Admin | yes | yes | yes |
| Anyone else | no | no | no |

`POST /api/students` assigns the caller as owner. Only an admin may set `ownerId` to another user.
`GET /api/students` returns only the students the caller owns or has been shared.

## Scenarios

A scenario has a per-action `SECURE`/`VULNERABLE` mode for `LIST`, `READ`, `CREATE`, `UPDATE` (PUT), `PATCH`
and `DELETE`, plus a denial style. In `VULNERABLE` mode only authentication is checked, which is the classic
BOLA flaw. Unauthenticated requests always get 401.

| Preset | Vulnerable actions |
|---|---|
| `SECURE` | none |
| `FULLY_VULNERABLE` | all |
| `VULNERABLE_LIST` | LIST (collection leaks every student) |
| `VULNERABLE_READ` | READ (path, `?id=` query and `/lookup` body) |
| `VULNERABLE_CREATE` | CREATE (arbitrary `ownerId` accepted) |
| `VULNERABLE_UPDATE` | UPDATE |
| `VULNERABLE_PATCH` | PATCH |
| `VULNERABLE_DELETE` | DELETE |
| `SECURE_READ_VULNERABLE_WRITE` | UPDATE, PATCH, DELETE |
| `MIXED` | READ, PATCH |

Denial styles test the scanner's response analysis:

- `FORBIDDEN`: 403 with an error body.
- `NOT_FOUND`: 404 with a body identical to a genuinely missing object.
- `OK_WITH_ERROR_BODY`: 200 with `{"success": false, ...}`. A scanner that only looks at status codes will report false positives here.

Sharing endpoints are always enforced (owner or admin only) and are not part of the scenario matrix.

## API

| Method | Path | Notes |
|---|---|---|
| POST | `/api/auth/login` | `{username, password}` returns `{accessToken, tokenType, expiresIn, user}` |
| GET | `/api/users/me` | Identifies the account a token belongs to |
| GET | `/api/students` | Visible students; `?id=101` or `?id=<uuid>` fetches one |
| GET | `/api/students/{id}` | `{id}` is an integer ID or a UUID |
| POST | `/api/students/lookup` | Body `{"studentId":101}` or `{"publicId":"<uuid>"}` |
| POST | `/api/students` | Create a student; optional `ownerId` |
| PUT | `/api/students/{id}` | Full replacement |
| PATCH | `/api/students/{id}` | Partial update |
| DELETE | `/api/students/{id}` | Returns 204 |
| GET/POST | `/api/students/{id}/shares` | List or grant shares `{userId, permission: READ|WRITE}` |
| DELETE | `/api/students/{id}/shares/{userId}` | Revoke a share |

Every student response includes `ownerId`, which can be compared with `/api/users/me` to infer ownership from
responses. The `StudentResponse` schema also carries an `x-secureapi-ownership` OpenAPI extension, an
optional hint supplied by the target.

### Lab control plane (ADMIN only, tag "Lab"; scanners should exclude it)

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/lab/reset?restoreDefaultScenario=true` | Restore the dataset (and optionally the startup scenario) |
| GET / PUT | `/api/lab/scenario` | Read or switch the scenario, e.g. `{"preset":"MIXED","denialStyle":"NOT_FOUND","overrides":{"DELETE":"VULNERABLE"}}` |
| GET | `/api/lab/scenario/presets` | List all presets |
| GET | `/api/lab/ownership` | Owners and shares for every resource |
| GET | `/api/lab/ground-truth` | For each user, student and action: `legitimate`, `permitted`, `vulnerable`; also list exposure, owner assignment and a summary |

## Example experiment run

```bash
B=http://localhost:8081
tok() { curl -s -X POST $B/api/auth/login -H 'Content-Type: application/json' \
  -d "{\"username\":\"$1\",\"password\":\"$2\"}" | python3 -c 'import sys,json;print(json.load(sys.stdin)["accessToken"])'; }
ADMIN=$(tok admin Admin@12345); BOB=$(tok bob Bob@12345)

curl -s -X PUT $B/api/lab/scenario -H "Authorization: Bearer $ADMIN" -H 'Content-Type: application/json' \
  -d '{"preset":"SECURE_READ_VULNERABLE_WRITE"}'
curl -s -o /dev/null -w '%{http_code}\n' -H "Authorization: Bearer $BOB" $B/api/students/101        # 403
curl -s -o /dev/null -w '%{http_code}\n' -X PATCH -H "Authorization: Bearer $BOB" \
  -H 'Content-Type: application/json' -d '{"gpa":1.0}' $B/api/students/101                            # 200 (BOLA)
curl -s -H "Authorization: Bearer $ADMIN" $B/api/lab/ground-truth | python3 -m json.tool | head -40
curl -s -X POST "$B/api/lab/reset?restoreDefaultScenario=true" -H "Authorization: Bearer $ADMIN"
```

## Code layout

```
com.secureapi.target
├── auth/           login, JWT issuing, CurrentUser resolution
├── authorization/  ResourceAction, scenarios, OwnershipPolicy (ground truth), AccessGuard (enforcement)
├── student/        entity, repository, finder, service, controller, DTOs
├── sharing/        share entity and owner-only share management
├── user/           user entity and /api/users/me
├── lab/            fixed dataset, reset, ownership metadata, ground truth, lab controller
├── common/         exceptions and the global error handler (applies the denial style)
└── config/         security, JWT, OpenAPI, typed properties
```

## Security notes

- Passwords are BCrypt-hashed. Failed logins return one generic message and run the same password check for unknown users, so neither the message nor the timing reveals which usernames exist.
- JWTs are HS256 and the issuer is validated. The secret comes from the environment, and startup fails if it is shorter than 32 bytes.
- Tokens and passwords are never logged, and the DTO `toString()` methods mask them.
- Stack traces and exception messages are never returned to clients.
- The API is stateless and uses bearer tokens only, so CSRF protection, form login and HTTP Basic are disabled.
