import { useState } from 'react';
import { Link } from 'react-router-dom';
import { download, fetchText } from '../api/client';
import { experimentApi, scanApi } from '../api/endpoints';
import { Badge, Card, Empty, ErrorBanner, Loading, PageHeader, formatDate, isActive } from '../components/ui';
import { useResource } from '../hooks/useResource';

export default function ReportsPage() {
  const scans = useResource(() => scanApi.list(), []);
  const experiments = useResource(() => experimentApi.list(), []);
  const [preview, setPreview] = useState(null);
  const [error, setError] = useState(null);

  const get = (path, filename) => download(path, filename).catch(setError);

  const show = async (path, title) => {
    setError(null);
    try {
      setPreview({ title, html: await fetchText(path) });
    } catch (err) {
      setError(err);
    }
  };

  const finishedScans = (scans.data || []).filter((s) => !isActive(s.status) && !s.experimentId);
  const finishedExperiments = (experiments.data || []).filter((e) => !isActive(e.status));

  return (
    <>
      <PageHeader title="Reports" subtitle="HTML, JSON and CSV exports. Evidence in reports is redacted." />
      <ErrorBanner error={error || scans.error || experiments.error} />

      <Card title="Experiment reports">
        {experiments.loading && !experiments.data ? (
          <Loading />
        ) : finishedExperiments.length ? (
          <table className="table compact">
            <thead>
              <tr>
                <th>Experiment</th>
                <th>Status</th>
                <th>Finished</th>
                <th>Exports</th>
              </tr>
            </thead>
            <tbody>
              {finishedExperiments.map((e) => {
                const base = `/reports/experiments/${e.id}`;
                const file = `secureapi-experiment-${e.id}`;
                return (
                  <tr key={e.id}>
                    <td>
                      <Link to={`/experiments/${e.id}`}>{e.name || `Experiment #${e.id}`}</Link>
                    </td>
                    <td>
                      <Badge value={e.status} />
                    </td>
                    <td>{formatDate(e.finishedAt)}</td>
                    <td className="row-actions">
                      <button type="button" className="btn btn-small" onClick={() => show(`${base}.html`, e.name || `Experiment #${e.id}`)}>
                        Preview
                      </button>
                      <button type="button" className="btn btn-small" onClick={() => get(`${base}.html`, `${file}.html`)}>
                        HTML
                      </button>
                      <button type="button" className="btn btn-small" onClick={() => get(`${base}.csv`, `${file}.csv`)}>
                        CSV
                      </button>
                      <button type="button" className="btn btn-small" onClick={() => get(`${base}.json`, `${file}.json`)}>
                        JSON
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        ) : (
          <Empty>No finished experiments.</Empty>
        )}
      </Card>

      <Card title="Scan reports">
        {scans.loading && !scans.data ? (
          <Loading />
        ) : finishedScans.length ? (
          <table className="table compact">
            <thead>
              <tr>
                <th>Scan</th>
                <th>Target</th>
                <th>Status</th>
                <th>Finished</th>
                <th>Exports</th>
              </tr>
            </thead>
            <tbody>
              {finishedScans.map((s) => {
                const base = `/reports/scans/${s.id}`;
                const file = `secureapi-scan-${s.id}`;
                return (
                  <tr key={s.id}>
                    <td>
                      <Link to={`/scans/${s.id}`}>{s.name || `Scan #${s.id}`}</Link>
                    </td>
                    <td>{s.targetName}</td>
                    <td>
                      <Badge value={s.status} />
                    </td>
                    <td>{formatDate(s.finishedAt)}</td>
                    <td className="row-actions">
                      <button type="button" className="btn btn-small" onClick={() => show(`${base}.html`, s.name || `Scan #${s.id}`)}>
                        Preview
                      </button>
                      <button type="button" className="btn btn-small" onClick={() => get(`${base}.html`, `${file}.html`)}>
                        HTML
                      </button>
                      <button type="button" className="btn btn-small" onClick={() => get(`${base}.json`, `${file}.json`)}>
                        JSON
                      </button>
                      <button
                        type="button"
                        className="btn btn-small"
                        onClick={() => get(`${base}/findings.csv`, `${file}-findings.csv`)}
                      >
                        Findings CSV
                      </button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        ) : (
          <Empty>No finished stand-alone scans. Scans of an experiment are included in its report.</Empty>
        )}
      </Card>

      {preview && (
        <Card
          title={`Preview — ${preview.title}`}
          actions={
            <button type="button" className="btn btn-small" onClick={() => setPreview(null)}>
              Close
            </button>
          }
        >
          {/* Empty sandbox: the report renders without scripts, forms or same-origin access. */}
          <iframe className="report-frame" title="Report preview" sandbox="" srcDoc={preview.html} />
        </Card>
      )}
    </>
  );
}
