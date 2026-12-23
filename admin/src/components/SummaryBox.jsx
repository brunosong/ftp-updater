// 상세 화면의 [요약] 상자. rows 는 [{ label: 이름, value: 보여줄 것 }]
import Panel from './Panel.jsx';

export default function SummaryBox({ rows }) {
  return (
    <Panel title="요약">
      <dl className="summary-box">
        {rows.map((row) => (
          <div key={row.label}>
            <dt>{row.label}</dt>
            <dd>{row.value}</dd>
          </div>
        ))}
      </dl>
    </Panel>
  );
}
