// 이벤트를 보낼 곳 목록 화면. 이름을 누르면 상세 화면(pages/EventTargetDetailPage.jsx)으로 갑니다.
//   [보낼 곳] 탭   표, [보낼 곳 추가]          (components/EventTargetForm.jsx)
//   [변경 기록] 탭 모든 보낼 곳의 변경 기록    (components/EventTargetChanges.jsx)
import { useEffect, useState } from 'react';
import { createEventTarget, getEventTargets } from '../api.js';
import { eventActionsText, unsentCountText } from '../format.js';
import { findMenuItem } from '../menu.js';
import { useServerWork } from '../useServerWork.js';
import EventTargetChanges from '../components/EventTargetChanges.jsx';
import EventTargetForm from '../components/EventTargetForm.jsx';
import EventTargetStatus from '../components/EventTargetStatus.jsx';
import PageHeader from '../components/PageHeader.jsx';
import Panel, { countOf } from '../components/Panel.jsx';
import Tabs from '../components/Tabs.jsx';

const PAGE_SIZE = 100;

const TABS = [
  { id: 'list', label: '보낼 곳' },
  { id: 'changes', label: '변경 기록' },
];

export default function EventTargetsPage() {
  const [tab, setTab] = useState('list'); // 지금 보는 탭 (TABS 의 id)
  const [items, setItems] = useState([]);
  const [hasMore, setHasMore] = useState(false);
  const [creating, setCreating] = useState(false); // 만드는 칸을 열었는지
  const { loading, errorMessage, run } = useServerWork();

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    run(() => load([]));
  }, []);

  /** 지금까지 불러온 것(loaded)의 마지막 줄 다음부터 불러와 아래에 붙입니다. 비어 있으면 처음부터 */
  async function load(loaded) {
    const afterName = loaded.length === 0 ? null : loaded[loaded.length - 1].name;
    const found = await getEventTargets(afterName, PAGE_SIZE);
    setItems(loaded.concat(found));
    setHasMore(found.length === PAGE_SIZE);
  }

  /** 꺼진 채로 만들어집니다. 바로 상세 화면으로 가서 시험해 보고 켜게 합니다. */
  function handleCreate(settings) {
    run(async () => {
      const created = await createEventTarget(settings);
      window.location.hash = 'event-targets/' + created.id;
    });
  }

  return (
    <>
      <PageHeader menuItem={findMenuItem('event-targets')} />
      <Tabs tabs={TABS} current={tab} onChange={setTab} />
      {errorMessage && !creating && <p className="error-message">{errorMessage}</p>}

      {tab === 'list' && (
        <Panel title="보낼 곳" countText={countOf(items, hasMore)} description="파일을 올리고, 옮기고, 지우면 여기 있는 곳마다 한 번씩 알립니다."
               actions={<>
                 <button className="secondary-button" disabled={loading} onClick={() => run(() => load([]))}>새로고침</button>
                 <button onClick={() => setCreating(true)}>보낼 곳 추가</button>
               </>}>
          {items.length === 0 && <p className="center-message">{loading ? '불러오는 중...' : '아직 없습니다. [보낼 곳 추가]를 누르세요.'}</p>}
          {items.length > 0 && (
            <table className="record-table">
              <thead>
                <tr>
                  <th>이름</th>
                  <th>상태</th>
                  <th>알릴 작업</th>
                  <th>폴더</th>
                  <th>주소</th>
                  <th className="number">기다림</th>
                  <th className="number">멈춤</th>
                </tr>
              </thead>
              <tbody>
                {items.map((item) => (
                  <tr key={item.id}>
                    <td className="long-text"><a href={'#event-targets/' + item.id}>{item.name}</a></td>
                    <td><EventTargetStatus enabled={item.enabled} /></td>
                    <td>{eventActionsText(item)}</td>
                    <td className="long-text">{item.folderPath}</td>
                    <td className="long-text">{item.url}</td>
                    <td className="number">{unsentCountText(item.counts.waiting)}</td>
                    <td className={item.counts.stopped > 0 ? 'number stopped-count' : 'number'}>{unsentCountText(item.counts.stopped)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          {hasMore && <button className="secondary-button more-button" disabled={loading} onClick={() => run(() => load(items))}>더 보기</button>}
        </Panel>
      )}
      {tab === 'changes' && <EventTargetChanges targetId={null} />}

      {creating && (
        <EventTargetForm settings={null} saving={loading} errorMessage={errorMessage}
                         onSave={handleCreate} onClose={() => setCreating(false)} />
      )}
    </>
  );
}
