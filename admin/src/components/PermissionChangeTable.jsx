// 그룹·권한 변경 기록 표. 한 줄 = 누가 · 언제 · 어디서 · 어느 그룹이나 폴더 권한을 · 어떻게. 최근 것이 위.
import { formatDateTime, permissionChangeLabel, permissionTargetText } from '../format.js';

export default function PermissionChangeTable({ changes }) {
  if (changes.length === 0) {
    return <p className="center-message">변경 기록이 없습니다.</p>;
  }

  return (
    <table className="record-table">
      <thead>
        <tr>
          <th>시각</th>
          <th>바꾼 관리자</th>
          <th>그룹</th>
          <th>폴더 권한</th>
          <th>한 일</th>
          <th>대상</th>
          <th>접속 IP</th>
        </tr>
      </thead>
      <tbody>
        {changes.map((change) => (
          <tr key={change.id}>
            <td>{formatDateTime(change.changedAt)}</td>
            <td>{change.changedByName} ({change.changedByUsername})</td>
            <td>{change.groupName || '-'}</td>
            <td>{change.permissionName || '-'}</td>
            <td>{permissionChangeLabel(change.action)}</td>
            <td className="long-text">{permissionTargetText(change)}</td>
            <td>{change.clientIp || '-'}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
