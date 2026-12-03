# SecureAPI architecture

## System context

```
┌─────────────────┐     HTTPS /api      ┌──────────────────────┐
│  React console  │ ───────────────────▶│  secureapi-scanner   │
│  (Nginx static) │◀─────────────────── │  :8080               │
└─────────────────┘                     └──────────┬───────────┘
                                                   │ HTTP only
                                                   ▼
                                        ┌──────────────────────┐
                                        │ secureapi-target-api │
                                        │ :8081 (lab / SUT)    │
                                        └──────────────────────┘
```

The React UI talks only to the scanner. The target is reached solely by the scanner over HTTP, never
by the browser. In AWS, Nginx terminates TLS for the console + `/api`; the target binds to localhost
(or a private VPC address) and is not published.

## Scanner request pipeline (one approach)

1. **Control session** — authenticate the CONTROL account; optional lab reset / scenario read.
2. **Test sessions** — login each `TEST_USER`; resolve identity (`/api/users/me`).
3. **Harvest** — for every testable LIST endpoint × account, record observed objects (id, uuid, owner).
4. **Ownership graph** (ownership-aware only) — merge:
   - `SPECIFICATION` — `x-secureapi-ownership` / schema heuristics for field names
   - `RESPONSE` — owner field values and who could see which object
   - `TARGET_METADATA` — `/api/lab/ownership` (authoritative)
   - `USER_PROVIDED` — researcher declarations (highest precedence)
5. **Generate tests**
   - Baseline: victim identifiers (and neighbours / UUID variants) replayed as every other attacker;
     no LIST tests; no pruning.
   - Ownership-aware: skip `LEGITIMATE` (attacker, object, action) triples; include LIST exposure tests
     and CREATE with foreign `ownerId`.
6. **Execute** — schema-valid payloads with a canary string; mutating tests optionally reset the lab
   first so they cannot contaminate each other.
7. **Judge**
   - Baseline: status-code (and soft-denial) verdict → `LOW` confidence.
   - Ownership-aware: `VulnerabilityVerifier` (owner re-read, canary presence, LIST foreign objects,
     CREATE owner match) → `HIGH` / `MEDIUM`.
8. **Evaluate** — if ground truth is available, map findings onto the evaluation universe and compute
   TP/FP/FN/TN, precision, recall, F1, FPR and requests-per-TP.

Request purposes (`DISCOVERY`, `TEST`, `VERIFICATION`, `CONTROL`) are ledgered separately so lab
control traffic does not inflate scanner efficiency metrics.

## Target API (lab)

Authorization is parameterized by `ScenarioPreset` × `DenialStyle`. Intended (correct) rules live in
`OwnershipPolicy` and are published as ground truth independently of the active scenario. That
separation is what makes automated precision/recall scoring possible.

## Persistence (scanner)

JPA entities: users, targets, accounts (encrypted secrets), specs/endpoints, ownership declarations,
scans / scan runs / test-case records, findings, experiments. Default store is an H2 file database
(`./data`); production uses MySQL 8 via the `mysql` profile.

## Frontend

Single-page app with routes for auth, dashboard, targets (accounts / spec / declarations), scans
(progress, comparison, test cases), findings, experiments and reports. Vite proxies `/api` in
development to mirror the Nginx same-origin layout.
