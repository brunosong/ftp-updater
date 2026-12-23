// 줄마다 체크 칸이 있는 표. 체크한 줄에 할 일은 표 위의 단추가 합니다.
//   items        : 줄들
//   keyName      : 줄을 구별하는 칸 이름 (예: 'id', 'username')
//   columns      : [{ label: 칸 제목, show: (줄) => 보여줄 것 }]
//   selectedKeys : 체크한 줄의 keyName 값들. 바뀌면 onSelect(새 값들)을 부릅니다.
export default function SelectTable({ items, keyName, columns, selectedKeys, onSelect, emptyText }) {
  if (items.length === 0) {
    return <p className="center-message">{emptyText}</p>;
  }

  const allSelected = selectedKeys.length === items.length;

  function toggle(key) {
    if (selectedKeys.includes(key)) {
      onSelect(selectedKeys.filter((other) => other !== key));
    } else {
      onSelect(selectedKeys.concat([key]));
    }
  }

  return (
    <table className="record-table">
      <thead>
        <tr>
          <th className="check-cell">
            <input type="checkbox" aria-label="모두 선택" checked={allSelected}
                   onChange={() => onSelect(allSelected ? [] : items.map((item) => item[keyName]))} />
          </th>
          {columns.map((column) => <th key={column.label}>{column.label}</th>)}
        </tr>
      </thead>
      <tbody>
        {items.map((item) => {
          const key = item[keyName];
          return (
            <tr key={key} className={selectedKeys.includes(key) ? 'selected-row' : ''}>
              <td className="check-cell">
                <input type="checkbox" aria-label={key + ' 선택'} checked={selectedKeys.includes(key)} onChange={() => toggle(key)} />
              </td>
              {columns.map((column) => <td key={column.label} className="long-text">{column.show(item)}</td>)}
            </tr>
          );
        })}
      </tbody>
    </table>
  );
}
