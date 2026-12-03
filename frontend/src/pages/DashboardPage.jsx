import { Link } from 'react-router-dom';
import { dashboardApi } from '../api/endpoints';
import { ComparisonTable, ScoreBars } from '../components/Metrics';
import { Badge, Card, Empty, ErrorBanner, Loading, PageHeader, ProgressBar, Stat, formatDate } from '../components/ui';
import { useResource } from '../hooks/useResource';

export default function DashboardPage() {
  const { data, error, loading } = useResource(() => dashboardApi.get(), [], {
    pollMs: 5000,
    shouldPoll: (d) => d.activeScans > 0,
  });

  if (loading && !data) return <Loading />;

  return (
    <>
      <PageHeader
        title="Dashboard"
        subtitle="Broken Object Level Authorization detection: baseline vs. ownership-aware scanning"
        actions={
          <>
            <Link className="btn" to="/targets/new">
              Add target
            </Link>
            <Link className="btn btn-primary" to="/scans/new">
              New scan
            </Link>
          </>
        }
      />
      <ErrorBanner error={error} />
      {data && (
        <>
          <div className="stats">
            <Stat label="Targets" value={data.targets} />
            <Stat label="Scans" value={data.scans} hint={data.activeScans ? `${data.activeScans} active` : null} />
            <Stat label="Experiments" value={data.experiments} />
            <Stat label="Findings" value={data.findings} hint={`${data.openFindings} open`} />
          </div>

          <div className="grid-2">
            <Card title="Findings by severity">
              <Breakdown values={data.findingsBySeverity} order={['CRITICAL', 'HIGH', 'MEDIUM', 'LOW']} />
            </Card>
            <Card title="Findings by approach">
              <Breakdown values={data.findingsByApproach} order={['BASELINE', 'OWNERSHIP_AWARE']} />
            </Card>
          </div>

          <Card
            title="Latest comparison"
            actions={
              data.latestComparison && (
                <Link to={`/scans/${data.latestComparison.scanId}`}>Open scan #{data.latestComparison.scanId}</Link>
              )
            }
          >
            {data.latestComparison ? (
              <>
                {data.latestComparison.scenario && (
                  <p className="muted">Scenario: {data.latestComparison.scenario}</p>
                )}
                <ScoreBars
                  baseline={data.latestComparison.baseline?.metrics?.overall}
                  aware={data.latestComparison.ownershipAware?.metrics?.overall}
                />
                <ComparisonTable comparison={data.latestComparison} />
              </>
            ) : (
              <Empty>Run a COMPARATIVE scan to compare both approaches.</Empty>
            )}
          </Card>

          <Card title="Recent scans" actions={<Link to="/scans">All scans</Link>}>
            {data.recentScans.length ? (
              <table className="table">
                <thead>
                  <tr>
                    <th>Scan</th>
                    <th>Target</th>
                    <th>Mode</th>
                    <th>Status</th>
                    <th>Progress</th>
                    <th>Created</th>
                  </tr>
                </thead>
                <tbody>
                  {data.recentScans.map((s) => (
                    <tr key={s.id}>
                      <td>
                        <Link to={`/scans/${s.id}`}>{s.name || `Scan #${s.id}`}</Link>
                      </td>
                      <td>{s.targetName}</td>
                      <td>
                        <Badge value={s.mode} kind="neutral" />
                      </td>
                      <td>
                        <Badge value={s.status} />
                      </td>
                      <td className="progress-cell">
                        <ProgressBar value={s.progress} />
                      </td>
                      <td>{formatDate(s.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            ) : (
              <Empty>
                No scans yet. Start by <Link to="/targets/new">adding a target</Link>.
              </Empty>
            )}
          </Card>
        </>
      )}
    </>
  );
}

function Breakdown({ values = {}, order }) {
  const total = Object.values(values).reduce((a, b) => a + b, 0);
  if (!total) return <Empty>No findings.</Empty>;
  return (
    <div className="breakdown">
      {order.map((key) => (
        <div className="breakdown-row" key={key}>
          <Badge value={key} />
          <div className="bar-track">
            <div className="bar-fill bar-neutral" style={{ width: `${((values[key] || 0) / total) * 100}%` }} />
          </div>
          <span className="breakdown-count">{values[key] || 0}</span>
        </div>
      ))}
    </div>
  );
}
