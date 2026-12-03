import { useState } from 'react';
import { scanApi } from '../../api/endpoints';
import { Badge, Empty, ErrorBanner, Loading } from '../../components/ui';
import { useResource } from '../../hooks/useResource';

const PAGE_SIZE = 50;

export default function TestCasesTable({ scanId, runId, live }) {
  const [page, setPage] = useState(0);
  const [verdict, setVerdict] = useState('');
  const { data, error, loading } = useResource(() => scanApi.tests(scanId, runId, page, PAGE_SIZE), [scanId, runId, page], {
    pollMs: live ? 3000 : undefined,
  });

  if (loading && !data) return <Loading />;
  if (!data) return <ErrorBanner error={error} />;
  const rows = verdict ? data.content.filter((t) => t.verdict === verdict) : data.content;

  return (
    <>
      <div className="toolbar">
        <select value={verdict} onChange={(e) => setVerdict(e.target.value)}>
          <option value="">All verdicts (this page)</option>
          <option value="VULNERABLE">Vulnerable</option>
          <option value="NOT_VULNERABLE">Not vulnerable</option>
          <option value="INCONCLUSIVE">Inconclusive</option>
          <option value="ERROR">Error</option>
        </select>
        <span className="muted small">{data.totalElements} test cases</span>
      </div>
      {rows.length ? (
        <table className="table compact">
          <thead>
            <tr>
              <th>#</th>
              <th>Request</th>
              <th>Attacker → victim</th>
              <th>Identifier</th>
              <th>Response</th>
              <th>Verdict</th>
              <th>Reason</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((t) => (
              <tr key={t.id}>
                <td>{t.sequence}</td>
                <td className="mono small">{t.endpoint}</td>
                <td className="small">
                  {t.attacker} → {t.victim || '—'}
                </td>
                <td className="small">
                  <code>{t.value}</code>
                  <div className="muted">{t.identifier}</div>
                </td>
                <td className="small">
                  {t.statusCode > 0 ? t.statusCode : '—'} {t.responseClass && <span className="muted">{t.responseClass}</span>}
                </td>
                <td>
                  <Badge value={t.verdict} />
                  {t.confidence && <div className="muted small">{t.confidence}</div>}
                </td>
                <td className="small">
                  {t.reason}
                  {t.rationale && <div className="muted">{t.rationale}</div>}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : (
        <Empty>{live ? 'Waiting for test results…' : 'No test cases.'}</Empty>
      )}
      {data.totalPages > 1 && (
        <div className="pager">
          <button type="button" className="btn btn-small" disabled={page === 0} onClick={() => setPage(page - 1)}>
            Previous
          </button>
          <span className="muted small">
            Page {page + 1} of {data.totalPages}
          </span>
          <button
            type="button"
            className="btn btn-small"
            disabled={page + 1 >= data.totalPages}
            onClick={() => setPage(page + 1)}
          >
            Next
          </button>
        </div>
      )}
    </>
  );
}
