import { Checkbox, Field } from './ui';

export const OWNERSHIP_SOURCES = [
  { id: 'SPECIFICATION', label: 'OpenAPI specification', hint: 'x-secureapi-ownership extension and schema field names' },
  { id: 'RESPONSE', label: 'Observed responses', hint: 'owner fields and per-account listings' },
  { id: 'TARGET_METADATA', label: 'Target ownership metadata', hint: 'authoritative ownership endpoint of the target' },
  { id: 'USER_PROVIDED', label: 'User declarations', hint: 'ownership declared on the target page' },
];

export const DEFAULT_OPTIONS = {
  ownershipSources: OWNERSHIP_SOURCES.map((s) => s.id),
  trustObservedAccess: true,
  testUuidVariants: true,
  neighborEnumeration: true,
  includeMutatingTests: true,
  resetBeforeRun: true,
  isolateMutatingTests: true,
  requestDelayMs: 0,
  maxRequests: '',
};

export function toRequestOptions(options) {
  return { ...options, maxRequests: options.maxRequests ? Number(options.maxRequests) : null, requestDelayMs: Number(options.requestDelayMs) || 0 };
}

export default function ScanOptionsForm({ options, onChange, showOwnership = true, showBaseline = true }) {
  const set = (key) => (value) => onChange({ ...options, [key]: value });

  const toggleSource = (id, on) => {
    const next = on ? [...options.ownershipSources, id] : options.ownershipSources.filter((s) => s !== id);
    onChange({ ...options, ownershipSources: next });
  };

  return (
    <div className="options">
      {showOwnership && (
        <fieldset>
          <legend>Ownership-aware scanner</legend>
          <p className="muted small">
            Ownership sources used to build the ownership graph. Disable some to run an ablation study.
          </p>
          {OWNERSHIP_SOURCES.map((s) => (
            <Checkbox
              key={s.id}
              label={s.label}
              hint={s.hint}
              checked={options.ownershipSources.includes(s.id)}
              onChange={(on) => toggleSource(s.id, on)}
            />
          ))}
          {options.ownershipSources.length === 0 && <p className="field-hint">No source selected: all sources are used.</p>}
          <Checkbox
            label="Trust observed access"
            hint="Objects another account can list are treated as shared, unless authoritative ownership says otherwise"
            checked={options.trustObservedAccess}
            onChange={set('trustObservedAccess')}
          />
        </fieldset>
      )}
      {showBaseline && (
        <fieldset>
          <legend>Baseline scanner</legend>
          <Checkbox
            label="Neighbour enumeration"
            hint="Also try integer identifiers adjacent to observed ones"
            checked={options.neighborEnumeration}
            onChange={set('neighborEnumeration')}
          />
        </fieldset>
      )}
      <fieldset>
        <legend>Execution</legend>
        <Checkbox
          label="Test UUID identifiers"
          hint="For string identifiers, also test each object's UUID form"
          checked={options.testUuidVariants}
          onChange={set('testUuidVariants')}
        />
        <Checkbox
          label="Include mutating tests (POST / PUT / PATCH / DELETE)"
          hint="These modify data on the target"
          checked={options.includeMutatingTests}
          onChange={set('includeMutatingTests')}
        />
        <Checkbox
          label="Reset the target before each run"
          hint="Requires a reset path on the target"
          checked={options.resetBeforeRun}
          onChange={set('resetBeforeRun')}
        />
        <Checkbox
          label="Isolate mutating tests"
          hint="Reset before every mutating test so tests cannot influence each other"
          checked={options.isolateMutatingTests}
          onChange={set('isolateMutatingTests')}
        />
        <div className="form-grid">
          <Field label="Delay between requests (ms)">
            <input
              type="number"
              min={0}
              max={5000}
              value={options.requestDelayMs}
              onChange={(e) => set('requestDelayMs')(e.target.value)}
            />
          </Field>
          <Field label="Request budget" hint="Empty: server default">
            <input
              type="number"
              min={10}
              max={100000}
              value={options.maxRequests}
              onChange={(e) => set('maxRequests')(e.target.value)}
            />
          </Field>
        </div>
      </fieldset>
    </div>
  );
}
