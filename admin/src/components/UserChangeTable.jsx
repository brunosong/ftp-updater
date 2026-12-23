// 한 사람의 계정 변경 기록 표. 한 줄 = 누가 · 언제 · 어디서 · 무엇을 했는지. 최근 것이 위.
import { formatDateTime, userChangeLabel } from '../format.js';

export default function UserChangeTable({ changes }) {
  if (changes.length === 0) {
    return <p className="center-message">변경 기록이 없습니다. (이 기능이 생기기 전에 만든 계정)</p>;
  }

  return (
    <table className="record-table">
      <thead>
        <tr>
          <th>시각</th>
          <th>바꾼 관리자</th>
          <th>한 일</th>
          <th>접속 IP</th>
        </tr>
      </thead>
      <tbody>
        {changes.map((change) => (
          <tr key={change.id}>
            <td>{formatDateTime(change.changedAt)}</td>
            <td>{change.changedByName} ({change.changedByUsername})</td>
            <td>{userChangeLabel(change.action)}</td>
            <td>{change.clientIp}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
