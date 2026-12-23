// 기록 표. 한 줄 = 기록 한 건 (누가 · 언제 · 무엇을 · 어디에 · 어떻게)
// 옮김 기록은 폴더 칸에 "원래 폴더 → 옮겨 간 폴더" 로 보여줍니다.
// 파일 이름을 누르면 onSelectFile(기록)을 부릅니다. (그 파일 하나의 이력 보기)
import { actionLabel, formatDateTime, formatFileSize, uploadModeLabel } from '../format.js';

export default function RecordTable({ records, onSelectFile }) {
  if (records.length === 0) {
    return <p className="center-message">조건에 맞는 기록이 없습니다.</p>;
  }

  return (
    <table className="record-table">
      <thead>
        <tr>
          <th>시각</th>
          <th>작업</th>
          <th>접속</th>
          <th>한 사람</th>
          <th>파일 이름</th>
          <th>폴더</th>
          <th>크기</th>
          <th>접속 IP</th>
          <th>프로그램 버전</th>
        </tr>
      </thead>
      <tbody>
        {records.map((record) => (
          <tr key={record.id}>
            <td>{formatDateTime(record.recordedAt)}</td>
            <td>
              <span className={'action action-' + record.action}>{actionLabel(record.action)}</span>
            </td>
            <td>{uploadModeLabel(record.uploadMode) || '-'}</td>
            <td>{record.displayName} ({record.username})</td>
            <td>
              <button className="file-link" onClick={() => onSelectFile(record)}>{record.fileName}</button>
            </td>
            <td>{folderText(record)}</td>
            <td className="number">{formatFileSize(record.fileSize)}</td>
            <td>{record.clientIp}</td>
            <td>{record.clientVersion || '-'}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** 폴더 칸 글자. 옮김이면 "/a → /b", 아니면 폴더 그대로 */
function folderText(record) {
  if (record.action === 'MOVE') {
    return record.fromFolderPath + ' → ' + record.folderPath;
  }
  return record.folderPath;
}
