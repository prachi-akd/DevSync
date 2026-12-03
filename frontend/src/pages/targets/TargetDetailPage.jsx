import { useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { scanApi, targetApi } from '../../api/endpoints';
import { Badge, Card, Empty, ErrorBanner, Loading, PageHeader, Tabs, formatDate } from '../../components/ui';
import { useResource } from '../../hooks/useResource';
import AccountsPanel from './AccountsPanel';
import DeclarationsPanel from './DeclarationsPanel';
import SpecPanel from './SpecPanel';

const TABS = [
  { id: 'overview', label: 'Overview' },
  { id: 'spec', label: 'OpenAPI import & endpoints' },
  { id: 'accounts', label: 'Accounts' },
  { id: 'ownership', label: 'Ownership declarations' },
];

export default function TargetDetailPage() {
  const { targetId } = useParams();
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const tab = params.get('tab') || 'overview';
  const [actionError, setActionError] = useState(null);
  const { data: target, error, loading, reload } = useResource(() => targetApi.get(targetId), [targetId]);

  if (loading && !target) return <Loading />;
  if (!target) return <ErrorBanner error={error} />;

  const remove = async () => {
    if (!window.confirm(`Delete target "${target.name}" with all its scans and findings?`)) return;
    try {
      await targetApi.remove(targetId);
      navigate('/targets');
    } catch (err) {
      setActionError(err);
    }
  };

  return (
    <>
      <PageHeader
        title={target.name}
        subtitle={<span className="mono">{target.baseUrl}</span>}
        actions={
          <>
            <Link className="btn" to={`/targets/${targetId}/edit`}>
              Edit configuration
            </Link>
            <button type="button" className="btn btn-danger" onClick={remove}>
              Delete
            </button>
            <Link className="btn btn-primary" to={`/scans/new?targetId=${targetId}`}>
              Scan this target
            </Link>
          </>
        }
      />
      <ErrorBanner error={actionError || error} />
      <Tabs tabs={TABS} active={tab} onChange={(id) => setParams({ tab: id })} />
      {tab === 'overview' && <Overview target={target} />}
      {tab === 'spec' && <SpecPanel targetId={targetId} onChange={reload} />}
      {tab === 'accounts' && <AccountsPanel target={target} onChange={reload} />}
      {tab === 'ownership' && <DeclarationsPanel targetId={targetId} />}
    </>
  );
}

function Overview({ target }) {
  const { data: scans } = useResource(() => scanApi.list(target.id), [target.id]);
  const rows = [
    ['Description', target.description],
    ['Testing authorization confirmed', target.authorizationConfirmed ? 'Yes' : 'No'],
    ['Login path', target.loginPath],
    ['Token JSON path', target.tokenJsonPath],
    ['Identity path', target.identityPath],
    ['Reset path', target.resetPath],
    ['Ground-truth path', target.groundTruthPath],
    ['Ownership metadata path', target.ownershipMetadataPath],
    ['Scenario path', target.scenarioPath],
    ['Control account', target.controlAccountId ? `#${target.controlAccountId}` : null],
  ];
  return (
    <div className="grid-2">
      <Card title="Configuration">
        <dl className="details">
          {rows.map(([k, v]) => (
            <div key={k}>
              <dt>{k}</dt>
              <dd className={v ? '' : 'muted'}>{v || 'not set'}</dd>
            </div>
          ))}
        </dl>
      </Card>
      <Card title="Readiness">
        <ul className="checklist">
          <Check ok={target.authorizationConfirmed}>Testing authorization confirmed</Check>
          <Check ok={target.endpointCount > 0}>Specification imported ({target.endpointCount} endpoints)</Check>
          <Check ok={target.accountCount >= 2}>At least two test accounts ({target.accountCount} accounts)</Check>
          <Check ok={Boolean(target.groundTruthPath)} optional>
            Ground truth available (needed for precision / recall)
          </Check>
        </ul>
        <h3>Scans</h3>
        {scans?.length ? (
          <ul className="plain-list">
            {scans.map((s) => (
              <li key={s.id}>
                <Link to={`/scans/${s.id}`}>{s.name || `Scan #${s.id}`}</Link> <Badge value={s.status} />{' '}
                <span className="muted">{formatDate(s.createdAt)}</span>
              </li>
            ))}
          </ul>
        ) : (
          <Empty>No scans for this target.</Empty>
        )}
      </Card>
    </div>
  );
}

function Check({ ok, optional, children }) {
  return (
    <li className={ok ? 'check-ok' : optional ? 'check-optional' : 'check-missing'}>
      <span>{ok ? '✓' : optional ? '○' : '✗'}</span> {children}
    </li>
  );
}
