// 기록 표. 한 줄 = 기록 한 건 (누가 · 언제 · 무엇을 · 어디에 · 어떻게)
import { actionLabel, formatDateTime, formatFileSize } from '../format.js';

export default function RecordTable({ records }) {
  if (records.length === 0) {
    return <p className="center-message">조건에 맞는 기록이 없습니다.</p>;
  }

  return (
    <table className="record-table">
      <thead>
        <tr>
          <th>시각</th>
          <th>작업</th>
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
            <td>{record.displayName} ({record.username})</td>
            <td>{record.fileName}</td>
            <td>{record.folderPath}</td>
            <td className="number">{formatFileSize(record.fileSize)}</td>
            <td>{record.clientIp}</td>
            <td>{record.clientVersion || '-'}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
