// 대시보드의 "최근 그룹·권한 변경" 표. 자세한 칸은 사용자 그룹, 폴더 권한 화면의 [변경 기록] 탭(PermissionChangeTable.jsx)에 있습니다.
import { formatDateTime, permissionChangeLabel, permissionChangeSubject, permissionTargetText } from '../format.js';

export default function RecentPermissionChanges({ changes }) {
  if (changes.length === 0) {
    return <p className="center-message">그룹이나 폴더 권한을 바꾼 기록이 없습니다.</p>;
  }

  return (
    <table className="record-table">
      <thead>
        <tr>
          <th>시각</th>
          <th>그룹·권한</th>
          <th>한 일</th>
        </tr>
      </thead>
      <tbody>
        {changes.map((change) => (
          <tr key={change.id}>
            <td>
              {formatDateTime(change.changedAt)}
              <div className="sub-text">{change.changedByName}</div>
            </td>
            <td>{permissionChangeSubject(change)}</td>
            <td className="long-text">
              {permissionChangeLabel(change.action)}
              <div className="sub-text">{permissionTargetText(change)}</div>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
