import { useState } from 'react';
import { accountApi } from '../../api/endpoints';
import { Badge, Card, Empty, ErrorBanner, Field, Loading, Notice, formatDate } from '../../components/ui';
import { useResource } from '../../hooks/useResource';

const NEW_ACCOUNT = { label: '', role: 'TEST_USER', authType: 'CREDENTIALS', username: '', password: '', token: '' };

/**
 * Target accounts. Secrets are write-only: the API reports only whether a password or token is stored,
 * and the form clears them after every save.
 */
export default function AccountsPanel({ target, onChange }) {
  const { data, error, loading, reload } = useResource(() => accountApi.list(target.id), [target.id]);
  const [form, setForm] = useState(NEW_ACCOUNT);
  const [editingId, setEditingId] = useState(null);
  const [busy, setBusy] = useState(false);
  const [actionError, setActionError] = useState(null);

  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setActionError(null);
    const body = {
      label: form.label.trim(),
      role: form.role,
      authType: form.authType,
      username: form.authType === 'CREDENTIALS' ? form.username.trim() : null,
      password: form.authType === 'CREDENTIALS' && form.password ? form.password : null,
      token: form.authType === 'STATIC_TOKEN' && form.token ? form.token.trim() : null,
    };
    try {
      if (editingId) await accountApi.update(target.id, editingId, body);
      else await accountApi.create(target.id, body);
      setForm(NEW_ACCOUNT);
      setEditingId(null);
      await reload();
      onChange?.();
    } catch (err) {
      setActionError(err);
      setForm((f) => ({ ...f, password: '', token: '' }));
    } finally {
      setBusy(false);
    }
  };

  const edit = (account) => {
    setEditingId(account.id);
    setForm({ ...NEW_ACCOUNT, label: account.label, role: account.role, authType: account.authType, username: account.username || '' });
  };

  const verify = async (account) => {
    setActionError(null);
    try {
      await accountApi.verify(target.id, account.id);
    } catch (err) {
      setActionError(err);
    }
    reload();
  };

  const remove = async (account) => {
    if (!window.confirm(`Delete account "${account.label}"?`)) return;
    try {
      await accountApi.remove(target.id, account.id);
      await reload();
      onChange?.();
    } catch (err) {
      setActionError(err);
    }
  };

  const testUsers = data?.filter((a) => a.role === 'TEST_USER').length ?? 0;

  return (
    <div className="grid-2 grid-wide-left">
      <Card title="Accounts">
        <ErrorBanner error={actionError || error} />
        {testUsers < 2 && data && (
          <Notice tone="warn">BOLA testing needs at least two TEST_USER accounts: one acts as attacker, one as victim.</Notice>
        )}
        {loading && !data ? (
          <Loading />
        ) : data?.length ? (
          <table className="table compact">
            <thead>
              <tr>
                <th>Label</th>
                <th>Role</th>
                <th>Auth</th>
                <th>Secret</th>
                <th>Identity</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {data.map((a) => (
                <tr key={a.id}>
                  <td>
                    {a.label}
                    {a.id === target.controlAccountId && <div className="muted small">control account of target</div>}
                  </td>
                  <td>
                    <Badge value={a.role} kind={a.role === 'CONTROL' ? 'warn' : 'neutral'} />
                  </td>
                  <td className="small">
                    {a.authType === 'CREDENTIALS' ? `login as ${a.username}` : 'static token'}
                  </td>
                  <td className="small">{a.hasPassword || a.hasToken ? 'stored (encrypted)' : 'missing'}</td>
                  <td className="small">
                    {a.lastVerificationError ? (
                      <span className="text-bad">{a.lastVerificationError}</span>
                    ) : a.resolvedIdentity ? (
                      <>
                        id <code>{a.resolvedIdentity}</code>
                        <div className="muted">{formatDate(a.lastVerifiedAt)}</div>
                      </>
                    ) : (
                      <span className="muted">not verified</span>
                    )}
                  </td>
                  <td className="row-actions">
                    <button type="button" className="btn btn-small" onClick={() => verify(a)}>
                      Verify
                    </button>
                    <button type="button" className="btn btn-small" onClick={() => edit(a)}>
                      Edit
                    </button>
                    <button type="button" className="btn btn-small btn-danger" onClick={() => remove(a)}>
                      Delete
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        ) : (
          <Empty>No accounts yet.</Empty>
        )}
      </Card>

      <Card title={editingId ? 'Edit account' : 'Add account'}>
        <form onSubmit={submit} className="form">
          <Field label="Label" hint="Shown in findings, e.g. alice">
            <input value={form.label} onChange={set('label')} required maxLength={60} />
          </Field>
          <Field label="Role">
            <select value={form.role} onChange={set('role')}>
              <option value="TEST_USER">TEST_USER — attacker / victim</option>
              <option value="CONTROL">CONTROL — lab administration only</option>
            </select>
          </Field>
          <Field label="Authentication">
            <select value={form.authType} onChange={set('authType')}>
              <option value="CREDENTIALS">Username and password (login endpoint)</option>
              <option value="STATIC_TOKEN">Static bearer token</option>
            </select>
          </Field>
          {form.authType === 'CREDENTIALS' ? (
            <>
              <Field label="Username">
                <input value={form.username} onChange={set('username')} required autoComplete="off" />
              </Field>
              <Field label="Password" hint={editingId ? 'Leave empty to keep the stored password' : 'Stored encrypted, never shown again'}>
                <input
                  type="password"
                  value={form.password}
                  onChange={set('password')}
                  required={!editingId}
                  autoComplete="new-password"
                />
              </Field>
            </>
          ) : (
            <Field label="Bearer token" hint={editingId ? 'Leave empty to keep the stored token' : 'Stored encrypted, never shown again'}>
              <textarea
                className="mono secret-input"
                rows={3}
                value={form.token}
                onChange={set('token')}
                required={!editingId}
                autoComplete="off"
                spellCheck={false}
              />
            </Field>
          )}
          <div className="form-actions">
            {editingId && (
              <button
                type="button"
                className="btn btn-ghost"
                onClick={() => {
                  setEditingId(null);
                  setForm(NEW_ACCOUNT);
                }}
              >
                Cancel
              </button>
            )}
            <button className="btn btn-primary" disabled={busy}>
              {busy ? 'Saving…' : editingId ? 'Save account' : 'Add account'}
            </button>
          </div>
        </form>
      </Card>
    </div>
  );
}
