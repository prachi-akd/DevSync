import { Link } from 'react-router-dom';
import { targetApi } from '../../api/endpoints';
import { Card, Empty, ErrorBanner, Loading, PageHeader, formatDate } from '../../components/ui';
import { useResource } from '../../hooks/useResource';

export default function TargetsPage() {
  const { data, error, loading } = useResource(() => targetApi.list(), []);

  return (
    <>
      <PageHeader
        title="Targets"
        subtitle="APIs you are authorized to test"
        actions={
          <Link className="btn btn-primary" to="/targets/new">
            Add target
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
                  <th>Name</th>
                  <th>Base URL</th>
                  <th>Endpoints</th>
                  <th>Accounts</th>
                  <th>Lab integration</th>
                  <th>Updated</th>
                </tr>
              </thead>
              <tbody>
                {data.map((t) => (
                  <tr key={t.id}>
                    <td>
                      <Link to={`/targets/${t.id}`}>{t.name}</Link>
                    </td>
                    <td className="mono">{t.baseUrl}</td>
                    <td>{t.endpointCount}</td>
                    <td>{t.accountCount}</td>
                    <td>{t.groundTruthPath ? 'Ground truth' : '—'}</td>
                    <td>{formatDate(t.updatedAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : (
            <Empty>No targets yet.</Empty>
          )}
        </Card>
      )}
    </>
  );
}
