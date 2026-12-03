import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { download } from '../../api/client';
import { scanApi } from '../../api/endpoints';
import { ComparisonTable, PerActionTable, ScoreBars } from '../../components/Metrics';
import {
  Badge,
  Card,
  ErrorBanner,
  Loading,
  Notice,
  PageHeader,
  ProgressBar,
  Stat,
  Tabs,
  formatDate,
  formatDuration,
  isActive,
} from '../../components/ui';
import { useResource } from '../../hooks/useResource';
import TestCasesTable from './TestCasesTable';

export default function ScanDetailPage() {
  const { scanId } = useParams();
  const navigate = useNavigate();
  const [actionError, setActionError] = useState(null);
  const [view, setView] = useState(null);
  const { data: scan, error, loading, reload } = useResource(() => scanApi.get(scanId), [scanId], {
    pollMs: 1500,
    shouldPoll: (s) => isActive(s.status),
  });
  const finished = scan && !isActive(scan.status);
  const comparative = scan?.mode === 'COMPARATIVE';
  const comparison = useResource(
    () => (finished && comparative ? scanApi.comparison(scanId) : Promise.resolve(null)),
    [scanId, finished, comparative],
  );

  if (loading && !scan) return <Loading />;
  if (!scan) return <ErrorBanner error={error} />;

  const cancel = async () => {
    try {
      await scanApi.cancel(scanId);
      reload();
    } catch (err) {
      setActionError(err);
    }
  };

  const remove = async () => {
    if (!window.confirm('Delete this scan with its test cases and findings?')) return;
    try {
      await scanApi.remove(scanId);
      navigate('/scans');
    } catch (err) {
      setActionError(err);
    }
  };

  const report = (suffix, filename) => download(`/reports/scans/${scanId}${suffix}`, filename).catch(setActionError);

  const tabs = [
    ...(comparative ? [{ id: 'comparison', label: 'Comparison' }] : []),
    ...scan.runs.map((r) => ({ id: `run-${r.id}`, label: r.approach === 'BASELINE' ? 'Baseline run' : 'Ownership-aware run' })),
  ];
  const activeTab = view || tabs[0]?.id;
  const run = scan.runs.find((r) => `run-${r.id}` === activeTab);

  return (
    <>
      <PageHeader
        title={scan.name || `Scan #${scan.id}`}
        subtitle={
          <>
            <Link to={`/targets/${scan.targetId}`}>{scan.targetName}</Link> · {scan.mode.replaceAll('_', ' ').toLowerCase()} ·
            created {formatDate(scan.createdAt)}
            {scan.experimentId && (
              <>
                {' '}
                · part of <Link to={`/experiments/${scan.experimentId}`}>experiment #{scan.experimentId}</Link>
              </>
            )}
          </>
        }
        actions={
          <>
            {isActive(scan.status) ? (
              <button type="button" className="btn btn-danger" onClick={cancel}>
                Cancel scan
              </button>
            ) : (
              <>
                <button type="button" className="btn" onClick={() => report('.html', `secureapi-scan-${scanId}.html`)}>
                  HTML report
                </button>
                <button type="button" className="btn" onClick={() => report('.json', `secureapi-scan-${scanId}.json`)}>
                  JSON
                </button>
                <button
                  type="button"
                  className="btn"
                  onClick={() => report('/findings.csv', `secureapi-scan-${scanId}-findings.csv`)}
                >
                  Findings CSV
                </button>
                {!scan.experimentId && (
                  <button type="button" className="btn btn-danger" onClick={remove}>
                    Delete
                  </button>
                )}
              </>
            )}
          </>
        }
      />
      <ErrorBanner error={actionError || error} />

      <Card className="scan-status">
        <div className="scan-status-row">
          <Badge value={scan.status} />
          <span className="phase">{scan.phase}</span>
          <span className="muted">{scan.progress}%</span>
        </div>
        <ProgressBar value={scan.progress} />
        {scan.scenarioLabel && <p className="muted small">Scenario: {scan.scenarioLabel}</p>}
        {scan.errorMessage && <Notice tone="error">{scan.errorMessage}</Notice>}
      </Card>

      {tabs.length > 0 && <Tabs tabs={tabs} active={activeTab} onChange={setView} />}

      {activeTab === 'comparison' &&
        (comparison.data ? (
          <ComparisonView comparison={comparison.data} />
        ) : finished ? (
          <ErrorBanner error={comparison.error} />
        ) : (
          <Notice>The comparison is available when both runs have finished.</Notice>
        ))}

      {run && <RunView scanId={scan.id} run={run} finished={finished} />}
    </>
  );
}

function ComparisonView({ comparison }) {
  const b = comparison.baseline?.metrics;
  const a = comparison.ownershipAware?.metrics;
  return (
    <>
      {!(b?.groundTruthAvailable && a?.groundTruthAvailable) && (
        <Notice tone="warn">
          The target exposes no ground truth, so precision and recall cannot be computed. Findings and efficiency are
          still compared.
        </Notice>
      )}
      <div className="grid-2">
        <Card title="Detection quality">
          {comparison.scenario && <p className="muted">Scenario: {comparison.scenario}</p>}
          <ScoreBars baseline={b?.overall} aware={a?.overall} />
        </Card>
        <Card title="Ground truth">
          <div className="stats stats-compact">
            <Stat label="Vulnerable combinations" value={a?.groundTruthVulnerable ?? b?.groundTruthVulnerable} />
            <Stat label="Evaluated combinations" value={a?.universeSize ?? b?.universeSize} />
          </div>
        </Card>
      </div>
      <Card title="Baseline vs. ownership-aware">
        <ComparisonTable comparison={comparison} />
      </Card>
      <div className="grid-2">
        <Card title="Baseline — per operation">
          <PerActionTable metrics={b} />
        </Card>
        <Card title="Ownership-aware — per operation">
          <PerActionTable metrics={a} />
        </Card>
      </div>
    </>
  );
}

function RunView({ scanId, run, finished }) {
  const m = run.metrics;
  const summary = run.ownershipSummary;
  return (
    <>
      <div className="stats">
        <Stat label="Executed tests" value={run.executedTests} hint={`${run.generatedTests} generated`} />
        <Stat label="Pruned as legitimate" value={run.prunedTests} hint={`${run.candidateTests} candidates`} />
        <Stat label="Findings" value={run.findingCount} hint={`${run.inconclusiveTests} inconclusive · ${run.errorTests} errors`} />
        <Stat
          label="Scanner requests"
          value={run.scannerRequests}
          hint={`${run.discoveryRequests} discovery · ${run.testRequests} test · ${run.verificationRequests} verification`}
        />
        <Stat label="Duration" value={formatDuration(run.durationMs)} />
      </div>

      <div className="grid-2">
        <Card
          title="Evaluation against ground truth"
          actions={
            <Link to={`/findings?scanId=${scanId}&approach=${run.approach}`}>View {run.findingCount} findings</Link>
          }
        >
          {m?.groundTruthAvailable ? (
            <>
              <PerActionTable metrics={m} />
              <KeyList title="Missed (false negatives)" keys={m.falseNegativeKeys} />
              <KeyList title="Wrongly reported (false positives)" keys={m.falsePositiveKeys} />
            </>
          ) : (
            <p className="muted">{finished ? 'No ground truth for this run.' : 'Available when the run finishes.'}</p>
          )}
        </Card>
        <Card title="Run details">
          <dl className="details">
            <div>
              <dt>Status</dt>
              <dd>
                <Badge value={run.status} />
              </dd>
            </div>
            <div>
              <dt>Started</dt>
              <dd>{formatDate(run.startedAt)}</dd>
            </div>
            <div>
              <dt>Finished</dt>
              <dd>{formatDate(run.finishedAt)}</dd>
            </div>
            {summary && (
              <>
                <div>
                  <dt>Ownership graph</dt>
                  <dd>
                    {summary.objects} objects, {summary.objectsWithKnownOwner} with known owner, {summary.grants} grants
                  </dd>
                </div>
                <div>
                  <dt>Ownership sources</dt>
                  <dd>{(summary.enabledSources || []).join(', ')}</dd>
                </div>
                <div>
                  <dt>Owner decided by</dt>
                  <dd>
                    {Object.entries(summary.ownerSources || {})
                      .map(([k, v]) => `${k}: ${v}`)
                      .join(', ') || '—'}
                  </dd>
                </div>
              </>
            )}
          </dl>
          {[...(run.notes || []), ...(summary?.notes || [])].length > 0 && (
            <>
              <h3>Notes</h3>
              <ul className="plain-list small">
                {[...(run.notes || []), ...(summary?.notes || [])].map((n, i) => (
                  <li key={i}>{n}</li>
                ))}
              </ul>
            </>
          )}
        </Card>
      </div>

      <Card title="Test cases">
        <TestCasesTable scanId={scanId} runId={run.id} live={!finished} />
      </Card>
    </>
  );
}

function KeyList({ title, keys }) {
  if (!keys?.length) return null;
  return (
    <details className="key-list">
      <summary>
        {title}: {keys.length}
      </summary>
      <ul className="mono small">
        {keys.map((k) => (
          <li key={k}>{k}</li>
        ))}
      </ul>
    </details>
  );
}
