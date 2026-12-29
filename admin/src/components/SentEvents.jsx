// 보낼 곳의 [보낸 이벤트] 탭: 받는 쪽이 잘 받았다고(200번대) 답한 것들. 최근 것이 위.
import { useEffect, useState } from 'react';
import { getSentEvents } from '../api.js';
import { actionLabel, eventFileText, formatDateTime } from '../format.js';
import { useServerWork } from '../useServerWork.js';
import Panel, { countOf } from './Panel.jsx';

const PAGE_SIZE = 100;

export default function SentEvents({ targetId }) {
  const [events, setEvents] = useState([]);
  const [hasMore, setHasMore] = useState(false);
  const { loading, errorMessage, run } = useServerWork();

  // 탭이 열릴 때 한 번 실행
  useEffect(() => {
    run(() => load([]));
  }, []);

  /** 지금까지 불러온 것(loaded)의 마지막 줄 다음부터 불러와 아래에 붙입니다. 비어 있으면 처음부터 */
  async function load(loaded) {
    const last = loaded.length === 0 ? null : loaded[loaded.length - 1];
    const found = await getSentEvents(targetId, last, PAGE_SIZE);
    setEvents(loaded.concat(found));
    setHasMore(found.length === PAGE_SIZE);
  }

  return (
    <Panel title="보낸 이벤트" countText={countOf(events, hasMore)} description="시험 보내기는 여기 말고 [변경 기록]에 나옵니다."
           actions={<button className="secondary-button" disabled={loading} onClick={() => run(() => load([]))}>새로고침</button>}>
      {errorMessage && <p className="error-message">{errorMessage}</p>}
      {events.length === 0 && <p className="center-message">{loading ? '불러오는 중...' : '아직 보낸 이벤트가 없습니다.'}</p>}
      {events.length > 0 && (
        <table className="record-table">
          <thead>
            <tr>
              <th>보낸 시각</th>
              <th>작업</th>
              <th>파일</th>
              <th>답</th>
              <th>보내 본 횟수</th>
              <th>이벤트 번호</th>
            </tr>
          </thead>
          <tbody>
            {events.map((event) => (
              <tr key={event.id}>
                <td>{formatDateTime(event.sentAt)}</td>
                <td><span className={'action action-' + event.action}>{actionLabel(event.action)}</span></td>
                <td className="long-text">{eventFileText(event)}</td>
                <td>{event.httpStatus}</td>
                <td>{event.attemptCount}</td>
                <td className="sub-text">{event.eventId}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {hasMore && <button className="secondary-button more-button" disabled={loading} onClick={() => run(() => load(events))}>더 보기</button>}
    </Panel>
  );
}
