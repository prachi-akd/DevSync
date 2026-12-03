import { useMemo, useState } from 'react';
import { specApi } from '../../api/endpoints';
import { Badge, Card, Empty, ErrorBanner, Field, Loading, Notice, Tabs, formatDate } from '../../components/ui';
import { useResource } from '../../hooks/useResource';

const SOURCES = [
  { id: 'fetch', label: 'Fetch from URL' },
  { id: 'upload', label: 'Upload file' },
  { id: 'paste', label: 'Paste' },
];

export default function SpecPanel({ targetId, onChange }) {
  const spec = useResource(() => specApi.latest(targetId).catch((e) => (e.status === 404 ? null : Promise.reject(e))), [
    targetId,
  ]);
  const endpoints = useResource(() => specApi.endpoints(targetId), [targetId]);
  const [source, setSource] = useState('fetch');
  const [url, setUrl] = useState('/v3/api-docs');
  const [file, setFile] = useState(null);
  const [content, setContent] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [filter, setFilter] = useState('');

  const runImport = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      let summary;
      if (source === 'fetch') summary = await specApi.fetch(targetId, url.trim());
      else if (source === 'upload') summary = await specApi.upload(targetId, file);
      else summary = await specApi.importContent(targetId, content, 'pasted specification');
      spec.setData(summary);
      await endpoints.reload();
      onChange?.();
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  };

  const toggle = async (endpoint) => {
    try {
      const updated = await specApi.setExcluded(targetId, endpoint.id, !endpoint.excluded);
      endpoints.setData(endpoints.data.map((e) => (e.id === updated.id ? updated : e)));
    } catch (err) {
      setError(err);
    }
  };

  const visible = useMemo(() => {
    const q = filter.toLowerCase();
    return (endpoints.data || []).filter(
      (e) => !q || `${e.method} ${e.path} ${e.operationId} ${e.action}`.toLowerCase().includes(q),
    );
  }, [endpoints.data, filter]);

  return (
    <>
      <Card title="Import OpenAPI / Swagger specification">
        <Tabs tabs={SOURCES} active={source} onChange={setSource} />
        <form onSubmit={runImport} className="form">
          <ErrorBanner error={error} />
          {source === 'fetch' && (
            <Field label="Specification URL" hint="Absolute URL, or a path relative to the target base URL">
              <input value={url} onChange={(e) => setUrl(e.target.value)} required />
            </Field>
          )}
          {source === 'upload' && (
            <Field label="Specification file" hint="JSON or YAML, up to 5 MB">
              <input type="file" accept=".json,.yaml,.yml" onChange={(e) => setFile(e.target.files[0])} required />
            </Field>
          )}
          {source === 'paste' && (
            <Field label="Specification content">
              <textarea
                className="mono"
                rows={12}
                value={content}
                onChange={(e) => setContent(e.target.value)}
                required
                placeholder='{"openapi": "3.0.1", ...}'
              />
            </Field>
          )}
          <div className="form-actions">
            <button className="btn btn-primary" disabled={busy}>
              {busy ? 'Importing…' : 'Import specification'}
            </button>
          </div>
        </form>
        {spec.data && (
          <div className="spec-summary">
            <strong>
              {spec.data.title} {spec.data.version}
            </strong>{' '}
            <Badge value={spec.data.format} kind="neutral" /> · {spec.data.endpointCount} endpoints,{' '}
            {spec.data.testableCount} testable · imported {formatDate(spec.data.importedAt)}
            {spec.data.warnings?.length > 0 && (
              <Notice tone="warn">
                <ul className="plain-list">
                  {spec.data.warnings.map((w) => (
                    <li key={w}>{w}</li>
                  ))}
                </ul>
              </Notice>
            )}
          </div>
        )}
      </Card>

      <Card
        title="Discovered endpoints"
        actions={<input className="search" placeholder="Filter…" value={filter} onChange={(e) => setFilter(e.target.value)} />}
      >
        {endpoints.loading && !endpoints.data ? (
          <Loading />
        ) : visible.length ? (
          <table className="table compact">
            <thead>
              <tr>
                <th>Endpoint</th>
                <th>Operation</th>
                <th>Identifiers</th>
                <th>Ownership hints</th>
                <th>Status</th>
                <th>Scan</th>
              </tr>
            </thead>
            <tbody>
              {visible.map((e) => (
                <tr key={e.id} className={e.scannable ? '' : 'row-dim'}>
                  <td className="mono">
                    <span className={`method method-${e.method}`}>{e.method}</span> {e.path}
                    <div className="muted small">{e.operationId}</div>
                  </td>
                  <td>
                    <Badge value={e.action} kind="neutral" />
                  </td>
                  <td className="small">
                    {e.identifiers?.length
                      ? e.identifiers.map((i) => (
                          <div key={`${i.location}-${i.name}`}>
                            {i.name} <span className="muted">({i.location.toLowerCase()}, {i.type.toLowerCase()})</span>
                          </div>
                        ))
                      : '—'}
                  </td>
                  <td className="small">
                    {e.ownerField ? (
                      <>
                        owner <code>{e.ownerField}</code>
                        {e.uuidField && (
                          <>
                            , uuid <code>{e.uuidField}</code>
                          </>
                        )}
                        <div className="muted">{e.hintSource?.replaceAll('_', ' ').toLowerCase()}</div>
                      </>
                    ) : (
                      '—'
                    )}
                  </td>
                  <td className="small">
                    {e.excluded ? (
                      <span className="muted">Excluded{e.excludedReason ? `: ${e.excludedReason}` : ''}</span>
                    ) : e.testable ? (
                      'Testable'
                    ) : (
                      <span className="muted">{e.notTestableReason || 'Not testable'}</span>
                    )}
                  </td>
                  <td>
                    <label className="switch" title={e.excluded ? 'Include in scans' : 'Exclude from scans'}>
                      <input type="checkbox" checked={!e.excluded} onChange={() => toggle(e)} />
                      <span />
                    </label>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        ) : (
          <Empty>No endpoints. Import a specification first.</Empty>
        )}
      </Card>
    </>
  );
}
