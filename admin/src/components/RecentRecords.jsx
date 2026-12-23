// 대시보드의 "최근 파일 작업" 표. 자세한 칸은 파일 기록 화면(RecordTable.jsx)에 있습니다.
import { actionLabel, formatDateTime } from '../format.js';

export default function RecentRecords({ records }) {
  if (records.length === 0) {
    return <p className="center-message">최근 7일 동안 파일 작업이 없습니다.</p>;
  }

  return (
    <table className="record-table">
      <thead>
        <tr>
          <th>시각</th>
          <th>작업</th>
          <th>한 사람</th>
          <th>파일</th>
        </tr>
      </thead>
      <tbody>
        {records.map((record) => (
          <tr key={record.id}>
            <td>{formatDateTime(record.recordedAt)}</td>
            <td><span className={'action action-' + record.action}>{actionLabel(record.action)}</span></td>
            <td>{record.displayName}</td>
            <td className="long-text">
              {record.fileName}
              <div className="sub-text">{record.folderPath}</div>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
