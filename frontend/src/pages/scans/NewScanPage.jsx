import { useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { scanApi, targetApi } from '../../api/endpoints';
import ScanOptionsForm, { DEFAULT_OPTIONS, toRequestOptions } from '../../components/ScanOptionsForm';
import { Card, Empty, ErrorBanner, Field, Loading, Notice, PageHeader } from '../../components/ui';
import { useResource } from '../../hooks/useResource';

const MODES = [
  { id: 'COMPARATIVE', label: 'Comparative', hint: 'Runs both scanners on the same target state and compares them' },
  { id: 'OWNERSHIP_AWARE', label: 'Ownership-aware', hint: 'Proposed approach: ownership graph, pruning, verification' },
  { id: 'BASELINE', label: 'Baseline', hint: 'Conventional identifier manipulation judged by status code' },
];

export default function NewScanPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const targets = useResource(() => targetApi.list(), []);
  const [targetId, setTargetId] = useState(params.get('targetId') || '');
  const [name, setName] = useState('');
  const [mode, setMode] = useState('COMPARATIVE');
  const [options, setOptions] = useState(DEFAULT_OPTIONS);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!targetId && targets.data?.length === 1) setTargetId(String(targets.data[0].id));
  }, [targets.data, targetId]);

  const target = targets.data?.find((t) => String(t.id) === String(targetId));

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      const scan = await scanApi.create({
        targetId: Number(targetId),
        name: name.trim() || null,
        mode,
        options: toRequestOptions(options),
      });
      navigate(`/scans/${scan.id}`);
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  };

  if (targets.loading && !targets.data) return <Loading />;
  if (!targets.data?.length) {
    return (
      <>
        <PageHeader title="New scan" />
        <Empty>
          <Link to="/targets/new">Add a target</Link> before starting a scan.
        </Empty>
      </>
    );
  }

  return (
    <>
      <PageHeader title="New scan" subtitle="Scan configuration" />
      <form className="form" onSubmit={submit}>
        <ErrorBanner error={error || targets.error} />
        <Card title="Target and mode">
          <div className="form-grid">
            <Field label="Target">
              <select value={targetId} onChange={(e) => setTargetId(e.target.value)} required>
                <option value="">Select a target…</option>
                {targets.data.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.name} ({t.baseUrl})
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Scan name" hint="Optional">
              <input value={name} onChange={(e) => setName(e.target.value)} maxLength={120} />
            </Field>
          </div>
          {target && (target.endpointCount === 0 || target.accountCount < 2) && (
            <Notice tone="warn">
              This target is not ready: import its specification and add at least two test accounts on the{' '}
              <Link to={`/targets/${target.id}`}>target page</Link>.
            </Notice>
          )}
          <div className="mode-picker">
            {MODES.map((m) => (
              <label key={m.id} className={`mode ${mode === m.id ? 'mode-active' : ''}`}>
                <input type="radio" name="mode" value={m.id} checked={mode === m.id} onChange={() => setMode(m.id)} />
                <strong>{m.label}</strong>
                <span className="muted small">{m.hint}</span>
              </label>
            ))}
          </div>
        </Card>
        <Card title="Options">
          <ScanOptionsForm
            options={options}
            onChange={setOptions}
            showOwnership={mode !== 'BASELINE'}
            showBaseline={mode !== 'OWNERSHIP_AWARE'}
          />
        </Card>
        <div className="form-actions">
          <button className="btn btn-primary" disabled={busy || !targetId}>
            {busy ? 'Starting…' : 'Start scan'}
          </button>
        </div>
      </form>
    </>
  );
}
