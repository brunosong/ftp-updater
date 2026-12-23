// 화면 위쪽의 탭. tabs 는 [{ id, label }], 누르면 onChange(id)를 부릅니다.
export default function Tabs({ tabs, current, onChange }) {
  return (
    <div className="tabs">
      {tabs.map((tab) => (
        <button key={tab.id} className={tab.id === current ? 'tab current' : 'tab'} onClick={() => onChange(tab.id)}>
          {tab.label}
        </button>
      ))}
    </div>
  );
}
