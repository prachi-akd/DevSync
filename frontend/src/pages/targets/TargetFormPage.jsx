import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { accountApi, targetApi } from '../../api/endpoints';
import { Card, Checkbox, ErrorBanner, Field, Loading, Notice, PageHeader } from '../../components/ui';

const EMPTY = {
  name: '',
  baseUrl: '',
  description: '',
  authorizationConfirmed: false,
  loginPath: '',
  loginUsernameField: '',
  loginPasswordField: '',
  tokenJsonPath: '',
  identityPath: '',
  identityIdField: '',
  resetPath: '',
  groundTruthPath: '',
  ownershipMetadataPath: '',
  scenarioPath: '',
  controlAccountId: null,
};

/** Settings of the bundled secureapi-target-api lab. */
const LAB_PRESET = {
  name: 'SecureAPI lab target',
  baseUrl: 'http://localhost:8081',
  description: 'Intentionally vulnerable student-records API (controlled testing environment)',
  loginPath: '/api/auth/login',
  loginUsernameField: 'username',
  loginPasswordField: 'password',
  tokenJsonPath: 'accessToken',
  identityPath: '/api/users/me',
  identityIdField: 'id',
  resetPath: '/api/lab/reset',
  groundTruthPath: '/api/lab/ground-truth',
  ownershipMetadataPath: '/api/lab/ownership',
  scenarioPath: '/api/lab/scenario',
};

export default function TargetFormPage() {
  const { targetId } = useParams();
  const editing = Boolean(targetId);
  const navigate = useNavigate();
  const [form, setForm] = useState(EMPTY);
  const [controlAccounts, setControlAccounts] = useState([]);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(editing);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!editing) return;
    Promise.all([targetApi.get(targetId), accountApi.list(targetId)])
      .then(([target, accounts]) => {
        setForm(Object.fromEntries(Object.keys(EMPTY).map((k) => [k, target[k] ?? EMPTY[k]])));
        setControlAccounts(accounts.filter((a) => a.role === 'CONTROL'));
      })
      .catch(setError)
      .finally(() => setLoading(false));
  }, [editing, targetId]);

  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    const body = Object.fromEntries(
      Object.entries(form).map(([k, v]) => [k, typeof v === 'string' ? v.trim() || null : v]),
    );
    try {
      const saved = editing ? await targetApi.update(targetId, body) : await targetApi.create(body);
      navigate(`/targets/${saved.id}`);
    } catch (err) {
      setError(err);
    } finally {
      setBusy(false);
    }
  };

  if (loading) return <Loading />;

  return (
    <>
      <PageHeader
        title={editing ? `Edit ${form.name}` : 'Add target'}
        subtitle="Target configuration and authentication settings"
        actions={
          !editing && (
            <button type="button" className="btn" onClick={() => setForm({ ...form, ...LAB_PRESET })}>
              Fill in the SecureAPI lab
            </button>
          )
        }
      />
      <form onSubmit={submit} className="form">
        <ErrorBanner error={error} />
        <Card title="Target">
          <div className="form-grid">
            <Field label="Name">
              <input value={form.name} onChange={set('name')} required maxLength={120} />
            </Field>
            <Field label="Base URL" hint="e.g. https://api.example.org">
              <input value={form.baseUrl} onChange={set('baseUrl')} required placeholder="http://localhost:8081" />
            </Field>
          </div>
          <Field label="Description">
            <textarea value={form.description || ''} onChange={set('description')} rows={2} maxLength={1000} />
          </Field>
          <Checkbox
            label="I own this API or have written permission to perform authorization testing against it."
            hint="Scans send cross-account requests and may modify data. They are refused without this confirmation."
            checked={form.authorizationConfirmed}
            onChange={(v) => setForm({ ...form, authorizationConfirmed: v })}
          />
        </Card>

        <Card title="Authentication">
          <p className="muted">
            How the scanner obtains a bearer token for credential-based accounts. Leave the login path empty if every
            account uses a static token.
          </p>
          <div className="form-grid">
            <Field label="Login path">
              <input value={form.loginPath || ''} onChange={set('loginPath')} placeholder="/api/auth/login" />
            </Field>
            <Field label="Token JSON path" hint="Field of the login response holding the token">
              <input value={form.tokenJsonPath || ''} onChange={set('tokenJsonPath')} placeholder="accessToken" />
            </Field>
            <Field label="Username field">
              <input value={form.loginUsernameField || ''} onChange={set('loginUsernameField')} placeholder="username" />
            </Field>
            <Field label="Password field">
              <input value={form.loginPasswordField || ''} onChange={set('loginPasswordField')} placeholder="password" />
            </Field>
            <Field label="Identity path" hint="Returns the current user; resolves each account's identity">
              <input value={form.identityPath || ''} onChange={set('identityPath')} placeholder="/api/users/me" />
            </Field>
            <Field label="Identity id field">
              <input value={form.identityIdField || ''} onChange={set('identityIdField')} placeholder="id" />
            </Field>
          </div>
        </Card>

        <Card title="Controlled-environment integration (optional)">
          <p className="muted">
            Lab endpoints used for reproducible evaluation. They are called with the control account and are never
            scanned.
          </p>
          <div className="form-grid">
            <Field label="Reset path">
              <input value={form.resetPath || ''} onChange={set('resetPath')} placeholder="/api/lab/reset" />
            </Field>
            <Field label="Ground-truth path">
              <input value={form.groundTruthPath || ''} onChange={set('groundTruthPath')} />
            </Field>
            <Field label="Ownership metadata path">
              <input value={form.ownershipMetadataPath || ''} onChange={set('ownershipMetadataPath')} />
            </Field>
            <Field label="Scenario path">
              <input value={form.scenarioPath || ''} onChange={set('scenarioPath')} />
            </Field>
            {editing && (
              <Field label="Control account" hint="Privileged account for the lab endpoints">
                <select
                  value={form.controlAccountId ?? ''}
                  onChange={(e) => setForm({ ...form, controlAccountId: e.target.value ? Number(e.target.value) : null })}
                >
                  <option value="">None</option>
                  {controlAccounts.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.label}
                    </option>
                  ))}
                </select>
              </Field>
            )}
          </div>
          {!editing && (
            <Notice>Add a CONTROL account after creating the target, then select it here by editing the target.</Notice>
          )}
        </Card>

        <div className="form-actions">
          <Link className="btn btn-ghost" to={editing ? `/targets/${targetId}` : '/targets'}>
            Cancel
          </Link>
          <button className="btn btn-primary" disabled={busy}>
            {busy ? 'Saving…' : editing ? 'Save changes' : 'Create target'}
          </button>
        </div>
      </form>
    </>
  );
}
