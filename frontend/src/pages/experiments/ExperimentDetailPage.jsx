import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { download } from '../../api/client';
import { experimentApi } from '../../api/endpoints';
import { ScoreBars } from '../../components/Metrics';
import {
  Badge,
  Card,
  Empty,
  ErrorBanner,
  Loading,
  Notice,
  PageHeader,
  ProgressBar,
  formatDate,
  formatDuration,
  isActive,
  num,
} from '../../components/ui';
import { useResource } from '../../hooks/useResource';

export default function ExperimentDetailPage() {
  const { experimentId } = useParams();
  const navigate = useNavigate();
  const [actionError, setActionError] = useState(null);
  const { data: exp, error, loading, reload } = useResource(() => experimentApi.get(experimentId), [experimentId], {
    pollMs: 2000,
    shouldPoll: (e) => isActive(e.status),
  });

  if (loading && !exp) return <Loading />;
  if (!exp) return <ErrorBanner error={error} />;

  const totals = exp.results?.totals || {};
  const b = totals.BASELINE;
  const a = totals.OWNERSHIP_AWARE;
  const report = (ext) =>
    download(`/reports/experiments/${experimentId}.${ext}`, `secureapi-experiment-${experimentId}.${ext}`).catch(
      setActionError,
    );

  const cancel = async () => {
    try {
      await experimentApi.cancel(experimentId);
      reload();
    } catch (err) {
      setActionError(err);
    }
  };

  const remove = async () => {
    if (!window.confirm('Delete this experiment and all of its scans?')) return;
    try {
      await experimentApi.remove(experimentId);
      navigate('/experiments');
    } catch (err) {
      setActionError(err);
    }
  };

  return (
    <>
      <PageHeader
        title={exp.name || `Experiment #${exp.id}`}
        subtitle={
          <>
            <Link to={`/targets/${exp.targetId}`}>{exp.targetName}</Link> · {exp.scenarios.length} scenarios · created{' '}
            {formatDate(exp.createdAt)}
          </>
        }
        actions={
          isActive(exp.status) ? (
            <button type="button" className="btn btn-danger" onClick={cancel}>
              Cancel
            </button>
          ) : (
            <>
              <button type="button" className="btn" onClick={() => report('html')}>
                HTML report
              </button>
              <button type="button" className="btn" onClick={() => report('csv')}>
                CSV
              </button>
              <button type="button" className="btn" onClick={() => report('json')}>
                JSON
              </button>
              <button type="button" className="btn btn-danger" onClick={remove}>
                Delete
              </button>
            </>
          )
        }
      />
      <ErrorBanner error={actionError || error} />
      <Card className="scan-status">
        <div className="scan-status-row">
          <Badge value={exp.status} />
          <span className="phase">{exp.phase}</span>
          <span className="muted">{exp.progress}%</span>
        </div>
        <ProgressBar value={exp.progress} />
        {exp.errorMessage && <Notice tone="error">{exp.errorMessage}</Notice>}
      </Card>

      {b && a ? (
        <>
          <div className="grid-2">
            <Card title="Micro-averaged detection quality">
              <ScoreBars baseline={b.micro} aware={a.micro} />
            </Card>
            <Card title="Aggregate results">
              <table className="table compact">
                <thead>
                  <tr>
                    <th>Metric</th>
                    <th>Baseline</th>
                    <th>Ownership-aware</th>
                  </tr>
                </thead>
                <tbody>
                  {[
                    ['Scenarios evaluated', b.scenarios, a.scenarios],
                    ['True positives', b.micro.truePositives, a.micro.truePositives],
                    ['False positives', b.micro.falsePositives, a.micro.falsePositives],
                    ['False negatives', b.micro.falseNegatives, a.micro.falseNegatives],
                    ['Micro precision', num(b.micro.precision), num(a.micro.precision)],
                    ['Micro recall', num(b.micro.recall), num(a.micro.recall)],
                    ['Micro F1', num(b.micro.f1), num(a.micro.f1)],
                    ['Macro precision', num(b.macroPrecision), num(a.macroPrecision)],
                    ['Macro recall', num(b.macroRecall), num(a.macroRecall)],
                    ['Macro F1', num(b.macroF1), num(a.macroF1)],
                    ['Tests pruned as legitimate', b.prunedTests, a.prunedTests],
                    ['Test requests', b.testRequests, a.testRequests],
                    ['Scanner requests', b.scannerRequests, a.scannerRequests],
                    ['Duration', formatDuration(b.durationMs), formatDuration(a.durationMs)],
                  ].map(([label, bv, av]) => (
                    <tr key={label}>
                      <td>{label}</td>
                      <td>{bv}</td>
                      <td>{av}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </Card>
          </div>
        </>
      ) : (
        !isActive(exp.status) && <Notice tone="warn">No aggregated results.</Notice>
      )}

      <Card title="Per-scenario results">
        {exp.results?.scenarios?.length ? (
          <table className="table compact">
            <thead>
              <tr>
                <th>Scenario</th>
                <th>Status</th>
                <th>Baseline TP / FP / FN</th>
                <th>Baseline F1</th>
                <th>Aware TP / FP / FN</th>
                <th>Aware F1</th>
                <th>Requests (B / A)</th>
              </tr>
            </thead>
            <tbody>
              {exp.results.scenarios.map((s) => (
                <tr key={s.label}>
                  <td>
                    {s.scanId ? <Link to={`/scans/${s.scanId}`}>{s.label}</Link> : s.label}
                    {s.scenario && <div className="muted small">{s.scenario}</div>}
                  </td>
                  <td>
                    <Badge value={s.status} />
                  </td>
                  <td>{counts(s.baseline)}</td>
                  <td>{num(s.baseline?.metrics?.f1)}</td>
                  <td>{counts(s.ownershipAware)}</td>
                  <td>{num(s.ownershipAware?.metrics?.f1)}</td>
                  <td>
                    {s.baseline?.scannerRequests ?? '—'} / {s.ownershipAware?.scannerRequests ?? '—'}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        ) : (
          <Empty>{isActive(exp.status) ? 'Scenarios will appear as they complete.' : 'No scenario results.'}</Empty>
        )}
      </Card>
    </>
  );
}

function counts(run) {
  const m = run?.metrics;
  return m ? `${m.truePositives} / ${m.falsePositives} / ${m.falseNegatives}` : '—';
}
