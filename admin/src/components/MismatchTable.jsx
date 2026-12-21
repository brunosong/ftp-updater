// 점검에서 찾은 어긋난 곳 표. 한 줄 = 저장소와 목록(DB)이 다른 파일 하나
//
//   기록 없이 생김   : 저장소에는 있는데 목록에 없음 (이 프로그램을 거치지 않고 넣음)
//   기록 없이 사라짐 : 목록에는 있는데 저장소에 없음 (이 프로그램을 거치지 않고 지움)
//   기록 없이 바뀜   : 둘 다 있는데 크기가 다름     (이 프로그램을 거치지 않고 바꿈)
//   쓸 수 없는 이름  : 저장소의 이름이 이 프로그램의 이름 규칙에 맞지 않아 목록에 넣을 수 없음
import { formatDateTime, formatFileSize, mismatchKindLabel } from '../format.js';

export default function MismatchTable({ mismatches }) {
  if (mismatches.length === 0) {
    return <p className="center-message">찾은 어긋난 곳이 없습니다.</p>;
  }

  return (
    <table className="record-table">
      <thead>
        <tr>
          <th>찾은 시각</th>
          <th>모양</th>
          <th>폴더</th>
          <th>파일 이름</th>
          <th>저장소 크기</th>
          <th>목록 크기</th>
        </tr>
      </thead>
      <tbody>
        {mismatches.map((mismatch) => (
          <tr key={mismatch.id}>
            <td>{formatDateTime(mismatch.foundAt)}</td>
            <td>
              <span className={'mismatch mismatch-' + mismatch.kind}>{mismatchKindLabel(mismatch.kind)}</span>
            </td>
            <td>{mismatch.folderPath || '-'}</td>
            <td className="long-text">{mismatch.fileName}</td>
            <td className="number">{sizeText(mismatch.storageSize)}</td>
            <td className="number">{sizeText(mismatch.listSize)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/** 크기가 없으면(그쪽에 파일이 없음) "없음" */
function sizeText(size) {
  if (size === null) {
    return '없음';
  }
  return formatFileSize(size);
}
