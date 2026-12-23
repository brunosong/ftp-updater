// 권한 변경 기록 표. 한 줄 = 누가 · 언제 · 어디서 · 어느 그룹을 · 어떻게. 최근 것이 위.
import { formatDateTime, permissionChangeLabel } from '../format.js';

export default function PermissionChangeTable({ changes }) {
  if (changes.length === 0) {
    return <p className="center-message">권한 변경 기록이 없습니다.</p>;
  }

  return (
    <table className="record-table">
      <thead>
        <tr>
          <th>시각</th>
          <th>바꾼 관리자</th>
          <th>그룹</th>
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
            <td>{change.groupName}</td>
            <td>{permissionChangeLabel(change.action)}</td>
            <td className="long-text">{targetText(change)}</td>
            <td>{change.clientIp || '-'}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** 사람이면 아이디, 폴더면 "경로 (보기·내려받기, 올리기)" 처럼 */
function targetText(change) {
  if (change.targetUsername !== null) {
    return change.targetUsername;
  }
  if (change.action === 'CHANGE_UPLOAD_MODE') {
    return '일반 ' + (change.allowNormal ? '됨' : '안 됨') + ', 트랜스코딩 ' + (change.allowTranscoding ? '됨' : '안 됨');
  }
  if (change.folderPath === null) {
    return '-';
  }
  if (change.canUpload === null) { // 폴더를 뺀 기록에는 할 수 있는 일이 없음
    return change.folderPath;
  }
  let abilities = '보기·내려받기';
  if (change.canUpload) {
    abilities += ', 올리기';
  }
  if (change.canChange) {
    abilities += ', 옮기기·삭제';
  }
  return change.folderPath + ' (' + abilities + ')';
}
