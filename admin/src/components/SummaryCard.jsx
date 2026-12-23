// 대시보드 위쪽의 숫자 카드 하나. 누르면 그 화면으로 갑니다.
//   value 가 null 이면 아직 불러오는 중이거나 불러오지 못한 것이라 "-" 로 보여줍니다.
//   warning 이 true 면 눈에 띄는 색으로 보여줍니다.
export default function SummaryCard({ title, value, note, menuId, warning }) {
  return (
    <a className={warning ? 'summary-card warning' : 'summary-card'} href={'#' + menuId}>
      <span className="summary-title">{title}</span>
      <strong>{value === null ? '-' : value}</strong>
      <span className="summary-note">{note}</span>
    </a>
  );
}
