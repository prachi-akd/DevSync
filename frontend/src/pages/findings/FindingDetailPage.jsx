import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { findingApi } from '../../api/endpoints';
import { Badge, Card, ErrorBanner, Field, Loading, PageHeader, formatDate } from '../../components/ui';
import { useResource } from '../../hooks/useResource';

const REVIEW_STATUSES = ['OPEN', 'CONFIRMED', 'FALSE_POSITIVE', 'FIXED'];

export default function FindingDetailPage() {
  const { findingId } = useParams();
  const { data, error, loading, setData } = useResource(() => findingApi.get(findingId), [findingId]);
  const [review, setReview] = useState({ reviewStatus: 'OPEN', note: '' });
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState(null);
  const [saved, setSaved] = useState(false);

  useEffect(() => {
    if (data) setReview({ reviewStatus: data.summary.reviewStatus, note: data.reviewNote || '' });
  }, [data]);

  if (loading && !data) return <Loading />;
  if (!data) return <ErrorBanner error={error} />;

  const f = data.summary;

  const submit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setSaveError(null);
    setSaved(false);
    try {
      setData(await findingApi.review(findingId, { reviewStatus: review.reviewStatus, note: review.note.trim() || null }));
      setSaved(true);
    } catch (err) {
      setSaveError(err);
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <PageHeader
        title={f.title}
        subtitle={
          <>
            Finding #{f.id} · <Link to={`/scans/${f.scanId}`}>scan #{f.scanId}</Link> · {formatDate(f.createdAt)}
          </>
        }
      />
      <div className="badges-row">
        <Badge value={f.severity} />
        <Badge value={f.approach} />
        <Badge value={f.action} kind="neutral" />
        <span className="muted small">confidence {f.confidence?.toLowerCase()}</span>
        {f.groundTruth !== 'NOT_AVAILABLE' && <Badge value={f.groundTruth} />}
      </div>

      <div className="grid-2 grid-wide-left">
        <div>
          <Card title="Description">
            <p className="prose">{data.description}</p>
            <dl className="details">
              <div>
                <dt>Endpoint</dt>
                <dd className="mono">
                  {f.method} {f.path}
                </dd>
              </div>
              <div>
                <dt>Resource</dt>
                <dd className="mono">{data.resourcePath || '—'}</dd>
              </div>
              <div>
                <dt>Manipulated identifier</dt>
                <dd className="mono">
                  {data.identifier ? `${data.identifier} = ${data.identifierValue}` : '—'}
                </dd>
              </div>
              <div>
                <dt>Object</dt>
                <dd className="mono">{f.objectId || '—'}</dd>
              </div>
              <div>
                <dt>Attacker → victim</dt>
                <dd>
                  {f.attacker} → {f.victim || '—'}
                </dd>
              </div>
              {data.exposedObjectIds?.length > 0 && (
                <div>
                  <dt>Exposed objects</dt>
                  <dd className="mono">{data.exposedObjectIds.join(', ')}</dd>
                </div>
              )}
            </dl>
          </Card>

          <Card title="Evidence">
            <p className="muted small">Credentials and tokens are redacted by the scanner before evidence is stored.</p>
            <h3>Request</h3>
            <pre className="evidence">{data.requestEvidence || '—'}</pre>
            <h3>Response</h3>
            <pre className="evidence">{data.responseEvidence || '—'}</pre>
            {data.verificationMethod && (
              <>
                <h3>Verification · {data.verificationMethod}</h3>
                <pre className="evidence">{data.verificationEvidence || '—'}</pre>
              </>
            )}
          </Card>
        </div>

        <div>
          <Card title="Remediation">
            <p className="prose">{data.remediation}</p>
          </Card>
          <Card title="Review">
            <form className="form" onSubmit={submit}>
              <ErrorBanner error={saveError} />
              <Field label="Status">
                <select value={review.reviewStatus} onChange={(e) => setReview({ ...review, reviewStatus: e.target.value })}>
                  {REVIEW_STATUSES.map((s) => (
                    <option key={s} value={s}>
                      {s.replaceAll('_', ' ').toLowerCase()}
                    </option>
                  ))}
                </select>
              </Field>
              <Field label="Note">
                <textarea rows={4} maxLength={1000} value={review.note} onChange={(e) => setReview({ ...review, note: e.target.value })} />
              </Field>
              <div className="form-actions">
                {saved && <span className="text-ok small">Saved</span>}
                <button className="btn btn-primary" disabled={saving}>
                  {saving ? 'Saving…' : 'Save review'}
                </button>
              </div>
            </form>
          </Card>
        </div>
      </div>
    </>
  );
}
