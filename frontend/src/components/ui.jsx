import { errorMessage } from '../api/client';

export const ACTIVE_STATUSES = ['QUEUED', 'RUNNING'];

export function isActive(status) {
  return ACTIVE_STATUSES.includes(status);
}

export function Badge({ value, kind }) {
  if (value == null) return <span className="muted">—</span>;
  const tone = kind || toneFor(value);
  return <span className={`badge badge-${tone}`}>{String(value).replaceAll('_', ' ')}</span>;
}

function toneFor(value) {
  switch (value) {
    case 'COMPLETED':
    case 'NOT_VULNERABLE':
    case 'TRUE_POSITIVE':
    case 'CONFIRMED':
    case 'FIXED':
    case 'LOW':
      return 'ok';
    case 'RUNNING':
    case 'QUEUED':
    case 'OWNERSHIP_AWARE':
      return 'info';
    case 'PARTIAL':
    case 'INCONCLUSIVE':
    case 'MEDIUM':
    case 'OPEN':
    case 'BASELINE':
      return 'warn';
    case 'FAILED':
    case 'ERROR':
    case 'VULNERABLE':
    case 'FALSE_POSITIVE':
    case 'HIGH':
    case 'CRITICAL':
      return 'bad';
    default:
      return 'neutral';
  }
}

export function ErrorBanner({ error }) {
  if (!error) return null;
  const text = typeof error === 'string' ? error : errorMessage(error);
  return (
    <div className="alert alert-error" role="alert">
      {text}
    </div>
  );
}

export function Notice({ children, tone = 'info' }) {
  return <div className={`alert alert-${tone}`}>{children}</div>;
}

export function Loading({ label = 'Loading…' }) {
  return <div className="loading">{label}</div>;
}

export function Empty({ children }) {
  return <div className="empty">{children}</div>;
}

export function Card({ title, actions, children, className = '' }) {
  return (
    <section className={`card ${className}`}>
      {(title || actions) && (
        <header className="card-header">
          {title && <h2>{title}</h2>}
          {actions && <div className="card-actions">{actions}</div>}
        </header>
      )}
      {children}
    </section>
  );
}

export function PageHeader({ title, subtitle, actions }) {
  return (
    <div className="page-header">
      <div>
        <h1>{title}</h1>
        {subtitle && <p className="muted">{subtitle}</p>}
      </div>
      {actions && <div className="page-actions">{actions}</div>}
    </div>
  );
}

export function Stat({ label, value, hint }) {
  return (
    <div className="stat">
      <div className="stat-value">{value ?? '—'}</div>
      <div className="stat-label">{label}</div>
      {hint && <div className="stat-hint">{hint}</div>}
    </div>
  );
}

export function ProgressBar({ value }) {
  const pct = Math.max(0, Math.min(100, value || 0));
  return (
    <div className="progress" aria-valuenow={pct} aria-valuemin={0} aria-valuemax={100} role="progressbar">
      <div className="progress-fill" style={{ width: `${pct}%` }} />
    </div>
  );
}

export function Field({ label, hint, children }) {
  return (
    <label className="field">
      <span className="field-label">{label}</span>
      {children}
      {hint && <span className="field-hint">{hint}</span>}
    </label>
  );
}

export function Checkbox({ label, checked, onChange, hint }) {
  return (
    <label className="checkbox">
      <input type="checkbox" checked={Boolean(checked)} onChange={(e) => onChange(e.target.checked)} />
      <span>
        {label}
        {hint && <span className="field-hint">{hint}</span>}
      </span>
    </label>
  );
}

export function Tabs({ tabs, active, onChange }) {
  return (
    <div className="tabs" role="tablist">
      {tabs.map((t) => (
        <button
          key={t.id}
          role="tab"
          type="button"
          aria-selected={active === t.id}
          className={`tab ${active === t.id ? 'tab-active' : ''}`}
          onClick={() => onChange(t.id)}
        >
          {t.label}
        </button>
      ))}
    </div>
  );
}

export function formatDate(value) {
  if (!value) return '—';
  return new Date(value).toLocaleString();
}

export function formatDuration(ms) {
  if (ms == null) return '—';
  if (ms < 1000) return `${ms} ms`;
  const s = ms / 1000;
  return s < 60 ? `${s.toFixed(1)} s` : `${Math.floor(s / 60)} min ${Math.round(s % 60)} s`;
}

export function pct(value) {
  return value == null ? '—' : `${(value * 100).toFixed(1)}%`;
}

export function num(value, digits = 3) {
  return value == null ? '—' : Number(value).toFixed(digits);
}
