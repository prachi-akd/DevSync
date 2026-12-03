import { Link } from 'react-router-dom';
import { scanApi } from '../../api/endpoints';
import { MatrixSummary } from '../../components/Metrics';
import { Badge, Card, Empty, ErrorBanner, Loading, PageHeader, ProgressBar, formatDate, isActive } from '../../components/ui';
import { useResource } from '../../hooks/useResource';

export default function ScansPage() {
  const { data, error, loading } = useResource(() => scanApi.list(), [], {
    pollMs: 3000,
    shouldPoll: (scans) => scans.some((s) => isActive(s.status)),
  });

  return (
    <>
      <PageHeader
        title="Scan history"
        actions={
          <Link className="btn btn-primary" to="/scans/new">
            New scan
          </Link>
        }
      />
      <ErrorBanner error={error} />
      {loading && !data ? (
        <Loading />
      ) : (
        <Card>
          {data?.length ? (
            <table className="table">
              <thead>
                <tr>
                  <th>Scan</th>
                  <th>Target</th>
                  <th>Mode</th>
                  <th>Status</th>
                  <th>Results</th>
                  <th>Created</th>
                </tr>
              </thead>
              <tbody>
                {data.map((s) => (
                  <tr key={s.id}>
                    <td>
                      <Link to={`/scans/${s.id}`}>{s.name || `Scan #${s.id}`}</Link>
                      {s.experimentId && (
                        <div className="small">
                          <Link to={`/experiments/${s.experimentId}`}>experiment #{s.experimentId}</Link>
                        </div>
                      )}
                    </td>
                    <td>{s.targetName}</td>
                    <td>
                      <Badge value={s.mode} kind="neutral" />
                    </td>
                    <td>
                      <Badge value={s.status} />
                      {isActive(s.status) && <ProgressBar value={s.progress} />}
                    </td>
                    <td className="small">
                      {s.runs.map((r) => (
                        <div key={r.id}>
                          <strong>{r.approach === 'BASELINE' ? 'Baseline' : 'Aware'}:</strong>{' '}
                          {r.metrics?.groundTruthAvailable ? (
                            <MatrixSummary matrix={r.metrics.overall} />
                          ) : (
                            `${r.findingCount} findings`
                          )}
                        </div>
                      ))}
                    </td>
                    <td>{formatDate(s.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : (
            <Empty>No scans yet.</Empty>
          )}
        </Card>
      )}
    </>
  );
}
