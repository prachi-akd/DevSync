import { useState } from 'react';
import { accountApi, declarationApi } from '../../api/endpoints';
import { Card, Empty, ErrorBanner, Field, Loading } from '../../components/ui';
import { useResource } from '../../hooks/useResource';

const NEW_DECLARATION = { resourcePath: '', objectId: '', ownerAccountId: '', grants: [], note: '' };

/**
 * User-provided ownership: the highest-precedence source of the ownership graph. Declares who owns an
 * object and which other accounts were legitimately granted access, so shared objects are not reported.
 */
export default function DeclarationsPanel({ targetId }) {
  const declarations = useResource(() => declarationApi.list(targetId), [targetId]);
  const accounts = useResource(() => accountApi.list(targetId), [targetId]);
  const [form, setForm] = useState(NEW_DECLARATION);
  const [editingId, setEditingId] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  const testUsers = (accounts.data || []).filter((a) => a.role === 'TEST_USER');
  const label = (id) => accounts.data?.find((a) => a.id === id)?.label || `#${id}`;

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    const body = {
      resourcePath: form.resourcePath.trim(),
      objectId: form.objectId.trim(),
      ownerAccountId: form.ownerAccountId ? Number(form.ownerAccountId) : null,
      grants: form.grants.filter((g) => g.accountId).map((g) => ({ accountId: Number(g.accountId), permission: g.permission })),
      note: form.note.trim() || null,
    };
    try {
      if (editingId) await declarationApi.update(targetId, editingId, body);
      else await declarationApi.create(targetId, body);
      setForm(NEW_DECLARATION);
      setEditingId(null);
      declarations.reload();
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  };

  const remove = async (d) => {
    if (!window.confirm(`Delete the declaration for ${d.resourcePath} ${d.objectId}?`)) return;
    try {
      await declarationApi.remove(targetId, d.id);
      declarations.reload();
    } catch (err) {
      setError(err);
    }
  };

  const edit = (d) => {
    setEditingId(d.id);
    setForm({
      resourcePath: d.resourcePath,
      objectId: d.objectId,
      ownerAccountId: d.ownerAccountId ?? '',
      grants: d.grants.map((g) => ({ accountId: g.accountId, permission: g.permission })),
      note: d.note || '',
    });
  };

  const setGrant = (index, patch) =>
    setForm({ ...form, grants: form.grants.map((g, i) => (i === index ? { ...g, ...patch } : g)) });

  return (
    <div className="grid-2 grid-wide-left">
      <Card title="Ownership declarations">
        <p className="muted">
          Precedence of ownership sources: specification &lt; observed responses &lt; target metadata &lt; these
          declarations.
        </p>
        <ErrorBanner error={error || declarations.error} />
        {declarations.loading && !declarations.data ? (
          <Loading />
        ) : declarations.data?.length ? (
          <table className="table compact">
            <thead>
              <tr>
                <th>Resource</th>
                <th>Object</th>
                <th>Owner</th>
                <th>Grants</th>
                <th>Note</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {declarations.data.map((d) => (
                <tr key={d.id}>
                  <td className="mono">{d.resourcePath}</td>
                  <td className="mono">{d.objectId}</td>
                  <td>{d.ownerAccountId ? label(d.ownerAccountId) : <span className="muted">unknown</span>}</td>
                  <td className="small">
                    {d.grants.length
                      ? d.grants.map((g) => `${label(g.accountId)}: ${g.permission}`).join(', ')
                      : '—'}
                  </td>
                  <td className="small">{d.note}</td>
                  <td className="row-actions">
                    <button type="button" className="btn btn-small" onClick={() => edit(d)}>
                      Edit
                    </button>
                    <button type="button" className="btn btn-small btn-danger" onClick={() => remove(d)}>
                      Delete
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        ) : (
          <Empty>No declarations. They are optional when the target exposes ownership metadata.</Empty>
        )}
      </Card>

      <Card title={editingId ? 'Edit declaration' : 'Declare ownership'}>
        <form className="form" onSubmit={submit}>
          <Field label="Resource collection path" hint="e.g. /api/students">
            <input value={form.resourcePath} onChange={(e) => setForm({ ...form, resourcePath: e.target.value })} required />
          </Field>
          <Field label="Object identifier" hint="Numeric id or UUID">
            <input value={form.objectId} onChange={(e) => setForm({ ...form, objectId: e.target.value })} required />
          </Field>
          <Field label="Owner">
            <select value={form.ownerAccountId} onChange={(e) => setForm({ ...form, ownerAccountId: e.target.value })}>
              <option value="">Unknown</option>
              {testUsers.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.label}
                </option>
              ))}
            </select>
          </Field>
          <div className="field">
            <span className="field-label">Legitimate access grants</span>
            {form.grants.map((g, i) => (
              <div className="inline-row" key={i}>
                <select value={g.accountId} onChange={(e) => setGrant(i, { accountId: e.target.value })}>
                  <option value="">Account…</option>
                  {testUsers.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.label}
                    </option>
                  ))}
                </select>
                <select value={g.permission} onChange={(e) => setGrant(i, { permission: e.target.value })}>
                  <option value="READ">READ</option>
                  <option value="WRITE">WRITE</option>
                  <option value="FULL">FULL</option>
                </select>
                <button
                  type="button"
                  className="btn btn-small btn-ghost"
                  onClick={() => setForm({ ...form, grants: form.grants.filter((_, j) => j !== i) })}
                >
                  Remove
                </button>
              </div>
            ))}
            <button
              type="button"
              className="btn btn-small"
              onClick={() => setForm({ ...form, grants: [...form.grants, { accountId: '', permission: 'READ' }] })}
            >
              Add grant
            </button>
          </div>
          <Field label="Note">
            <input value={form.note} onChange={(e) => setForm({ ...form, note: e.target.value })} maxLength={500} />
          </Field>
          <div className="form-actions">
            {editingId && (
              <button
                type="button"
                className="btn btn-ghost"
                onClick={() => {
                  setEditingId(null);
                  setForm(NEW_DECLARATION);
                }}
              >
                Cancel
              </button>
            )}
            <button className="btn btn-primary" disabled={busy}>
              {busy ? 'Saving…' : editingId ? 'Save declaration' : 'Add declaration'}
            </button>
          </div>
        </form>
      </Card>
    </div>
  );
}
