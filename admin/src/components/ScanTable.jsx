// 저장소 점검 작업 표. 한 줄 = 작업 하나 (누가 · 언제 · 무엇을 · 얼마나)
// 줄의 [어긋난 곳 보기]를 누르면 onSelect(작업)를 부릅니다. 고른 줄은 색으로 표시합니다.
import { formatCount, formatDateTime, scanKindLabel, scanPhaseLabel, scanStatusLabel } from '../format.js';

export default function ScanTable({ scans, selectedScanId, onSelect }) {
  if (scans.length === 0) {
    return <p className="center-message">아직 저장소 점검을 한 적이 없습니다.</p>;
  }

  return (
    <table className="record-table">
      <thead>
        <tr>
          <th>번호</th>
          <th>종류</th>
          <th>범위</th>
          <th>시작한 사람</th>
          <th>시작 시각</th>
          <th>상태</th>
          <th>지금 보는 곳</th>
          <th>본 파일</th>
          <th>목록에 넣음</th>
          <th>어긋난 곳</th>
          <th>끝난 시각</th>
          <th></th>
        </tr>
      </thead>
      <tbody>
        {scans.map((scan) => (
          <tr key={scan.id} className={scan.id === selectedScanId ? 'selected-row' : ''}>
            <td>{scan.id}</td>
            <td>{scanKindLabel(scan.kind)}</td>
            <td>{scan.folderPath === null ? '저장소 전체' : scan.folderPath}</td>
            <td>{scan.startedBy}</td>
            <td>{formatDateTime(scan.startedAt)}</td>
            <td>
              <span className={'scan-status scan-status-' + scan.status}>{scanStatusLabel(scan.status)}</span>
              {scan.lastError && <div className="scan-error">{scan.lastError}</div>}
            </td>
            <td>{positionText(scan)}</td>
            <td className="number">{formatCount(scan.scannedCount)}</td>
            <td className="number">{scan.kind === 'IMPORT' ? formatCount(scan.importedCount) : '-'}</td>
            <td className="number">{formatCount(scan.mismatchCount)}</td>
            <td>{scan.finishedAt ? formatDateTime(scan.finishedAt) : '-'}</td>
            <td>
              <button className="link-button" onClick={() => onSelect(scan)}>어긋난 곳 보기</button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** 진행 중이면 "단계: 지금 보는 곳", 끝났으면 "-" */
function positionText(scan) {
  if (scan.status === 'DONE' || scan.status === 'FAILED') {
    return '-';
  }
  return scanPhaseLabel(scan.phase) + ': ' + (scan.currentPosition || '처음');
}
