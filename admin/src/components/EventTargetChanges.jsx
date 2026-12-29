// 보낼 곳의 [변경 기록] 탭: 누가 언제 무엇을 바꿨는지. 시험 보내기, 다시 보내기, 버리기도 나옵니다.
//   targetId : 이 보낼 곳의 기록만. null 이면 모든 곳
import { useEffect, useState } from 'react';
import { getEventTargetChanges } from '../api.js';
import { eventTargetChangeLabel, formatDateTime } from '../format.js';
import { useServerWork } from '../useServerWork.js';
import Panel, { countOf } from './Panel.jsx';

const PAGE_SIZE = 100;

export default function EventTargetChanges({ targetId }) {
  const [changes, setChanges] = useState([]);
  const [hasMore, setHasMore] = useState(false);
  const { loading, errorMessage, run } = useServerWork();

  // 탭이 열릴 때 한 번 실행
  useEffect(() => {
    run(() => load([]));
  }, []);

  /** 지금까지 불러온 것(loaded)의 마지막 줄 다음부터 불러와 아래에 붙입니다. 비어 있으면 처음부터 */
  async function load(loaded) {
    const beforeId = loaded.length === 0 ? null : loaded[loaded.length - 1].id;
    const found = await getEventTargetChanges(targetId, beforeId, PAGE_SIZE);
    setChanges(loaded.concat(found));
    setHasMore(found.length === PAGE_SIZE);
  }

  return (
    <Panel title="변경 기록" countText={countOf(changes, hasMore)}
           actions={<button className="secondary-button" disabled={loading} onClick={() => run(() => load([]))}>새로고침</button>}>
      {errorMessage && <p className="error-message">{errorMessage}</p>}
      {changes.length === 0 && <p className="center-message">{loading ? '불러오는 중...' : '변경 기록이 없습니다.'}</p>}
      {changes.length > 0 && (
        <table className="record-table">
          <thead>
            <tr>
              <th>시각</th>
              <th>한 관리자</th>
              <th>보낼 곳</th>
              <th>한 일</th>
              <th>내용</th>
              <th>접속 IP</th>
            </tr>
          </thead>
          <tbody>
            {changes.map((change) => (
              <tr key={change.id}>
                <td>{formatDateTime(change.changedAt)}</td>
                <td>{change.changedByName} ({change.changedByUsername})</td>
                <td><a href={'#event-targets/' + change.targetId}>{change.targetName}</a></td>
                <td>{eventTargetChangeLabel(change.action)}</td>
                <td className="long-text many-lines">{change.detail || '-'}</td>
                <td>{change.clientIp}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {hasMore && <button className="secondary-button more-button" disabled={loading} onClick={() => run(() => load(changes))}>더 보기</button>}
    </Panel>
  );
}
