import { formatDuration, num, pct } from './ui';

const ACTIONS = ['LIST', 'READ', 'CREATE', 'UPDATE', 'PATCH', 'DELETE'];

/** Side-by-side bars for precision, recall and F1 of both approaches. */
export function ScoreBars({ baseline, aware }) {
  const rows = [
    ['Precision', baseline?.precision, aware?.precision],
    ['Recall', baseline?.recall, aware?.recall],
    ['F1 score', baseline?.f1, aware?.f1],
  ];
  return (
    <div className="score-bars">
      <div className="legend">
        <span className="swatch swatch-baseline" /> Baseline
        <span className="swatch swatch-aware" /> Ownership-aware
      </div>
      {rows.map(([label, b, a]) => (
        <div className="score-row" key={label}>
          <div className="score-label">{label}</div>
          <div className="score-tracks">
            <Bar value={b} tone="baseline" />
            <Bar value={a} tone="aware" />
          </div>
        </div>
      ))}
    </div>
  );
}

function Bar({ value, tone }) {
  return (
    <div className="bar-track">
      <div className={`bar-fill bar-${tone}`} style={{ width: `${(value || 0) * 100}%` }} />
      <span className="bar-value">{num(value)}</span>
    </div>
  );
}

/** Baseline vs. ownership-aware comparison of a COMPARATIVE scan (ComparisonResponse). */
export function ComparisonTable({ comparison }) {
  const b = comparison.baseline;
  const a = comparison.ownershipAware;
  const bm = b?.metrics?.overall;
  const am = a?.metrics?.overall;
  const d = comparison.deltas || {};
  const rows = [
    ['True positives', bm?.truePositives, am?.truePositives, d.truePositives, 'higher'],
    ['False positives', bm?.falsePositives, am?.falsePositives, d.falsePositives, 'lower'],
    ['False negatives', bm?.falseNegatives, am?.falseNegatives, d.falseNegatives, 'lower'],
    ['True negatives', bm?.trueNegatives, am?.trueNegatives, null],
    ['Precision', num(bm?.precision), num(am?.precision), d.precision, 'higher'],
    ['Recall', num(bm?.recall), num(am?.recall), d.recall, 'higher'],
    ['F1 score', num(bm?.f1), num(am?.f1), d.f1, 'higher'],
    ['False-positive rate', num(bm?.falsePositiveRate), num(am?.falsePositiveRate), d.falsePositiveRate, 'lower'],
    ['Candidate tests', b?.candidateTests, a?.candidateTests, null],
    ['Pruned as legitimate', b?.prunedTests, a?.prunedTests, null],
    ['Executed tests', b?.executedTests, a?.executedTests, null],
    ['Test requests', b?.testRequests, a?.testRequests, d.testRequests, 'lower'],
    ['Scanner requests (total)', b?.scannerRequests, a?.scannerRequests, d.scannerRequests, 'lower'],
    ['Duration', formatDuration(b?.durationMs), formatDuration(a?.durationMs), null],
  ];
  return (
    <table className="table">
      <thead>
        <tr>
          <th>Metric</th>
          <th>Baseline</th>
          <th>Ownership-aware</th>
          <th>Δ (aware − baseline)</th>
        </tr>
      </thead>
      <tbody>
        {rows.map(([label, bv, av, delta, better]) => (
          <tr key={label}>
            <td>{label}</td>
            <td>{bv ?? '—'}</td>
            <td>{av ?? '—'}</td>
            <td>
              <Delta value={delta} better={better} />
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function Delta({ value, better }) {
  if (value == null) return <span className="muted">—</span>;
  const improved = better === 'higher' ? value > 0 : value < 0;
  const tone = value === 0 ? 'muted' : improved ? 'delta-good' : 'delta-bad';
  return (
    <span className={tone}>
      {value > 0 ? '+' : ''}
      {Number.isInteger(value) ? value : Number(value).toFixed(4)}
    </span>
  );
}

/** Per-REST-operation confusion matrices of one run (consistency across operations). */
export function PerActionTable({ metrics }) {
  const per = metrics?.perAction || {};
  const actions = ACTIONS.filter((a) => per[a]);
  if (!actions.length) return <p className="muted">No per-operation data.</p>;
  return (
    <table className="table compact">
      <thead>
        <tr>
          <th>Operation</th>
          <th>TP</th>
          <th>FP</th>
          <th>FN</th>
          <th>TN</th>
          <th>Precision</th>
          <th>Recall</th>
          <th>F1</th>
        </tr>
      </thead>
      <tbody>
        {actions.map((action) => {
          const m = per[action];
          return (
            <tr key={action}>
              <td>{action}</td>
              <td>{m.truePositives}</td>
              <td>{m.falsePositives}</td>
              <td>{m.falseNegatives}</td>
              <td>{m.trueNegatives}</td>
              <td>{num(m.precision)}</td>
              <td>{num(m.recall)}</td>
              <td>{num(m.f1)}</td>
            </tr>
          );
        })}
      </tbody>
    </table>
  );
}

export function MatrixSummary({ matrix }) {
  if (!matrix) return <span className="muted">—</span>;
  return (
    <span className="matrix-summary">
      TP {matrix.truePositives} · FP {matrix.falsePositives} · FN {matrix.falseNegatives} · P {pct(matrix.precision)} · R{' '}
      {pct(matrix.recall)} · F1 {num(matrix.f1)}
    </span>
  );
}
