import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { experimentApi, targetApi } from '../../api/endpoints';
import ScanOptionsForm, { DEFAULT_OPTIONS, toRequestOptions } from '../../components/ScanOptionsForm';
import { Card, Checkbox, Empty, ErrorBanner, Field, Loading, Notice, PageHeader } from '../../components/ui';
import { useResource } from '../../hooks/useResource';

const DEFAULT_RESTORE = '{"preset":"SECURE","denialStyle":"FORBIDDEN"}';

export default function NewExperimentPage() {
  const navigate = useNavigate();
  const targets = useResource(() => targetApi.list(), []);
  const [targetId, setTargetId] = useState('');
  const [name, setName] = useState('');
  const [scenarios, setScenarios] = useState([]);
  const [custom, setCustom] = useState({ label: '', payload: '' });
  const [restore, setRestore] = useState(DEFAULT_RESTORE);
  const [options, setOptions] = useState(DEFAULT_OPTIONS);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  const labTargets = (targets.data || []).filter((t) => t.scenarioPath);

  useEffect(() => {
    if (!targetId && labTargets.length === 1) setTargetId(String(labTargets[0].id));
  }, [labTargets, targetId]);

  const loadTemplate = async () => {
    setError(null);
    try {
      const template = await experimentApi.template();
      setScenarios(template.map((s) => ({ ...s, selected: true })));
    } catch (err) {
      setError(err);
    }
  };

  const addCustom = () => {
    try {
      const payload = JSON.parse(custom.payload);
      setScenarios([...scenarios, { label: custom.label.trim(), payload, selected: true }]);
      setCustom({ label: '', payload: '' });
      setError(null);
    } catch {
      setError('The scenario payload must be valid JSON');
    }
  };

  const submit = async (e) => {
    e.preventDefault();
    let restoreScenario = null;
    if (restore.trim()) {
      try {
        restoreScenario = JSON.parse(restore);
      } catch {
        setError('The restore scenario must be valid JSON');
        return;
      }
    }
    setBusy(true);
    setError(null);
    try {
      const experiment = await experimentApi.create({
        targetId: Number(targetId),
        name: name.trim() || null,
        scenarios: scenarios.filter((s) => s.selected).map(({ label, payload }) => ({ label, payload })),
        options: toRequestOptions(options),
        restoreScenario,
      });
      navigate(`/experiments/${experiment.id}`);
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  };

  if (targets.loading && !targets.data) return <Loading />;

  const selected = scenarios.filter((s) => s.selected).length;

  return (
    <>
      <PageHeader
        title="New experiment"
        subtitle="Each scenario reconfigures the controlled target, then runs baseline and ownership-aware scans on identical state"
      />
      <form className="form" onSubmit={submit}>
        <ErrorBanner error={error || targets.error} />
        <Card title="Target">
          {labTargets.length ? (
            <div className="form-grid">
              <Field label="Controlled target" hint="Only targets with a scenario path can run experiments">
                <select value={targetId} onChange={(e) => setTargetId(e.target.value)} required>
                  <option value="">Select…</option>
                  {labTargets.map((t) => (
                    <option key={t.id} value={t.id}>
                      {t.name}
                    </option>
                  ))}
                </select>
              </Field>
              <Field label="Experiment name" hint="Optional">
                <input value={name} onChange={(e) => setName(e.target.value)} maxLength={120} />
              </Field>
            </div>
          ) : (
            <Empty>No target has a scenario path. Configure the SecureAPI lab target first.</Empty>
          )}
        </Card>

        <Card
          title={`Scenarios (${selected} selected)`}
          actions={
            <button type="button" className="btn" onClick={loadTemplate}>
              Load SecureAPI lab scenarios
            </button>
          }
        >
          {scenarios.length ? (
            <div className="scenario-list">
              {scenarios.map((s, i) => (
                <Checkbox
                  key={`${s.label}-${i}`}
                  label={s.label}
                  hint={JSON.stringify(s.payload)}
                  checked={s.selected}
                  onChange={(on) => setScenarios(scenarios.map((x, j) => (j === i ? { ...x, selected: on } : x)))}
                />
              ))}
            </div>
          ) : (
            <Notice>Load the lab scenario set or add custom scenarios below.</Notice>
          )}
          <div className="inline-row">
            <input placeholder="Label" value={custom.label} onChange={(e) => setCustom({ ...custom, label: e.target.value })} />
            <input
              className="mono grow"
              placeholder='{"preset":"VULNERABLE_READ","denialStyle":"NOT_FOUND"}'
              value={custom.payload}
              onChange={(e) => setCustom({ ...custom, payload: e.target.value })}
            />
            <button type="button" className="btn" disabled={!custom.label.trim() || !custom.payload.trim()} onClick={addCustom}>
              Add scenario
            </button>
          </div>
          <Field label="Restore scenario after the experiment" hint="JSON sent to the scenario endpoint at the end; empty to skip">
            <input className="mono" value={restore} onChange={(e) => setRestore(e.target.value)} />
          </Field>
        </Card>

        <Card title="Scan options (applied to every scenario)">
          <ScanOptionsForm options={options} onChange={setOptions} />
        </Card>

        <div className="form-actions">
          <button className="btn btn-primary" disabled={busy || !targetId || !selected}>
            {busy ? 'Queuing…' : `Run ${selected} scenario${selected === 1 ? '' : 's'}`}
          </button>
        </div>
      </form>
    </>
  );
}
