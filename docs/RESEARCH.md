# Research evaluation method

## Hypotheses the framework is built to test

1. An ownership-aware scanner detects BOLA across LIST / READ / CREATE / UPDATE / PATCH / DELETE more
   consistently than conventional identifier manipulation.
2. Distinguishing legitimate shared access from unauthorized access reduces false positives.
3. Pruning legitimate (attacker, object, action) combinations and verifying effects improves
   efficiency (requests per true positive) without sacrificing recall on the lab universe.

## Lab ground truth

The target exposes `GET /api/lab/ground-truth` (ADMIN / CONTROL). It reports, for every non-admin user
× student × object-level action:

- `legitimate` — allowed by `OwnershipPolicy` (owner, share, or admin)
- `permitted` — what the *active scenario* actually allows
- `vulnerable` — `permitted && !legitimate`

Plus list-exposure and foreign-owner CREATE expectations. Shares (bob READ on 102, alice WRITE on 202)
are the primary false-positive traps for a status-only baseline.

## Evaluation universe and keys

When ground truth is present, the evaluator builds a universe of keys that the scanner could
reasonably cover given the configured accounts and scannable endpoints:

| Action family | Key |
|---|---|
| READ / UPDATE / PATCH / DELETE | `(username, canonicalObjectId, action)` |
| LIST / CREATE | `(username, action)` |

Findings whose keys fall outside the universe (or that disagree with ground truth) count as **FP**.
Missed vulnerable keys are **FN**. Metrics: precision, recall, F1, accuracy, FPR, per-action
breakdown, scanner request counts, duration, requests per TP.

## Approaches compared

| | Baseline | Ownership-aware |
|---|---|---|
| Test selection | All cross-account identifier replays | Skip `LEGITIMATE` decisions from the ownership graph |
| LIST | Not tested (no identifier) | One collection probe per attacker |
| Verdict | Any effective 2xx success | Confirmed unauthorized effect |
| Soft denial (2xx error body) | Treated as success → FP risk | Classified as soft denial → not vulnerable |

## Ablation (scan options)

- `ownershipSources` — drop `TARGET_METADATA` / `USER_PROVIDED` / `RESPONSE` / `SPECIFICATION` to
  measure contribution of each source.
- `trustObservedAccess` — when false, never treat “seen in listing” as a grant.
- `neighborEnumeration` / `testUuidVariants` — baseline aggressiveness knobs.
- `isolateMutatingTests` — reset before each mutating probe for independence.

## Experiments

`POST /api/experiments` accepts a list of scenario payloads. For each scenario the runner:

1. Applies the scenario via the CONTROL account.
2. Runs a COMPARATIVE scan.
3. Aggregates per-approach metrics across scenarios (mean F1, total requests, …).

CSV export supports thesis tables. Lab presets are catalogued in `LabScenarioCatalog` so the UI can
offer the ten `ScenarioPreset` values without hardcoding them only in the target.

## Reproducing a thesis table locally

```bash
# Start target + scanner, then:
./scripts/lab-demo.sh SECURE FORBIDDEN
./scripts/lab-demo.sh MIXED FORBIDDEN
./scripts/lab-demo.sh FULLY_VULNERABLE OK_WITH_ERROR_BODY
# Or use Experiments in the UI for a batch sweep and CSV download.
```

Record the printed TP/FP/FN/F1/requests columns for baseline vs ownership-aware.
