import { Link } from 'react-router-dom';
import { experimentApi } from '../../api/endpoints';
import { Badge, Card, Empty, ErrorBanner, Loading, PageHeader, ProgressBar, formatDate, isActive, num } from '../../components/ui';
import { useResource } from '../../hooks/useResource';

export default function ExperimentsPage() {
  const { data, error, loading } = useResource(() => experimentApi.list(), [], {
    pollMs: 3000,
    shouldPoll: (list) => list.some((e) => isActive(e.status)),
  });

  return (
    <>
      <PageHeader
        title="Research evaluation"
        subtitle="Experiments run a comparative scan per target scenario and aggregate precision, recall, F1 and cost"
        actions={
          <Link className="btn btn-primary" to="/experiments/new">
            New experiment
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
                  <th>Experiment</th>
                  <th>Target</th>
                  <th>Scenarios</th>
                  <th>Status</th>
                  <th>Micro F1 (baseline / aware)</th>
                  <th>Created</th>
                </tr>
              </thead>
              <tbody>
                {data.map((e) => (
                  <tr key={e.id}>
                    <td>
                      <Link to={`/experiments/${e.id}`}>{e.name || `Experiment #${e.id}`}</Link>
                    </td>
                    <td>{e.targetName}</td>
                    <td>{e.scenarios.length}</td>
                    <td>
                      <Badge value={e.status} />
                      {isActive(e.status) && <ProgressBar value={e.progress} />}
                    </td>
                    <td>
                      {num(e.results?.totals?.BASELINE?.micro?.f1)} / {num(e.results?.totals?.OWNERSHIP_AWARE?.micro?.f1)}
                    </td>
                    <td>{formatDate(e.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : (
            <Empty>No experiments yet.</Empty>
          )}
        </Card>
      )}
    </>
  );
}
