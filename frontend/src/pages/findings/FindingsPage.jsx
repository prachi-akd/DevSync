import { Link, useSearchParams } from 'react-router-dom';
import { findingApi } from '../../api/endpoints';
import { Badge, Card, Empty, ErrorBanner, Loading, PageHeader, formatDate } from '../../components/ui';
import { useResource } from '../../hooks/useResource';

const FILTERS = [
  { key: 'approach', label: 'Approach', options: ['BASELINE', 'OWNERSHIP_AWARE'] },
  { key: 'severity', label: 'Severity', options: ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW'] },
  { key: 'reviewStatus', label: 'Review', options: ['OPEN', 'CONFIRMED', 'FALSE_POSITIVE', 'FIXED'] },
];

export default function FindingsPage() {
  const [params, setParams] = useSearchParams();
  const filters = {
    scanId: params.get('scanId') || '',
    approach: params.get('approach') || '',
    severity: params.get('severity') || '',
    reviewStatus: params.get('reviewStatus') || '',
  };
  const key = JSON.stringify(filters);
  const { data, error, loading } = useResource(() => findingApi.list(filters), [key]);

  const update = (name, value) => {
    const next = { ...filters, [name]: value };
    setParams(Object.fromEntries(Object.entries(next).filter(([, v]) => v)));
  };

  return (
    <>
      <PageHeader title="Findings" subtitle="Broken Object Level Authorization vulnerabilities reported by the scanners" />
      <div className="toolbar">
        {filters.scanId && (
          <span className="chip">
            Scan #{filters.scanId}
            <button type="button" onClick={() => update('scanId', '')} aria-label="Clear scan filter">
              ×
            </button>
          </span>
        )}
        {FILTERS.map((f) => (
          <select key={f.key} value={filters[f.key]} onChange={(e) => update(f.key, e.target.value)}>
            <option value="">{f.label}: all</option>
            {f.options.map((o) => (
              <option key={o} value={o}>
                {o.replaceAll('_', ' ').toLowerCase()}
              </option>
            ))}
          </select>
        ))}
      </div>
      <ErrorBanner error={error} />
      {loading && !data ? (
        <Loading />
      ) : (
        <Card>
          {data?.length ? (
            <table className="table">
              <thead>
                <tr>
                  <th>Severity</th>
                  <th>Finding</th>
                  <th>Endpoint</th>
                  <th>Attacker → victim</th>
                  <th>Approach</th>
                  <th>Ground truth</th>
                  <th>Review</th>
                  <th>Found</th>
                </tr>
              </thead>
              <tbody>
                {data.map((f) => (
                  <tr key={f.id}>
                    <td>
                      <Badge value={f.severity} />
                    </td>
                    <td>
                      <Link to={`/findings/${f.id}`}>{f.title}</Link>
                      <div className="muted small">
                        scan <Link to={`/scans/${f.scanId}`}>#{f.scanId}</Link> · confidence {f.confidence?.toLowerCase()}
                      </div>
                    </td>
                    <td className="mono small">
                      {f.method} {f.path}
                      {f.objectId && <div className="muted">object {f.objectId}</div>}
                    </td>
                    <td className="small">
                      {f.attacker} → {f.victim || '—'}
                    </td>
                    <td>
                      <Badge value={f.approach} />
                    </td>
                    <td>
                      {f.groundTruth === 'NOT_AVAILABLE' ? <span className="muted">n/a</span> : <Badge value={f.groundTruth} />}
                    </td>
                    <td>
                      <Badge value={f.reviewStatus} />
                    </td>
                    <td className="small">{formatDate(f.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : (
            <Empty>No findings match these filters.</Empty>
          )}
        </Card>
      )}
    </>
  );
}
