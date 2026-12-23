// 사용자 그룹 목록 화면. 이름을 누르면 상세 화면(pages/GroupDetailPage.jsx)으로 갑니다.
//   [사용자 그룹] 탭  표, [그룹 생성]                       (components/NamePanel.jsx)
//   [변경 기록] 탭 모든 그룹의 변경 기록. 지운 것도 나옴  (components/ChangeHistory.jsx)
import { useEffect, useState } from 'react';
import { createGroup, getGroups } from '../api.js';
import { formatDateTime } from '../format.js';
import { findMenuItem } from '../menu.js';
import { useServerWork } from '../useServerWork.js';
import ChangeHistory from '../components/ChangeHistory.jsx';
import NamePanel from '../components/NamePanel.jsx';
import PageHeader from '../components/PageHeader.jsx';
import Panel, { countOf } from '../components/Panel.jsx';
import Tabs from '../components/Tabs.jsx';

const PAGE_SIZE = 100;

const TABS = [
  { id: 'list', label: '사용자 그룹' },
  { id: 'changes', label: '변경 기록' },
];

export default function GroupsPage() {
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
    const found = await getGroups(afterName, PAGE_SIZE);
    setItems(loaded.concat(found));
    setHasMore(found.length === PAGE_SIZE);
  }

  /** 만들면 바로 상세 화면으로 가서 나머지를 정하게 합니다. */
  function handleCreate(name) {
    run(async () => {
      const created = await createGroup(name);
      window.location.hash = 'groups/' + created.id;
    });
  }

  return (
    <>
      <PageHeader menuItem={findMenuItem('groups')} />
      <Tabs tabs={TABS} current={tab} onChange={setTab} />
      {errorMessage && !creating && <p className="error-message">{errorMessage}</p>}

      {tab === 'list' && (
        <Panel title="사용자 그룹" countText={countOf(items, hasMore)} description="그룹은 사람을 묶은 것입니다. 그룹이 가진 폴더 권한을 그룹의 모든 사람이 씁니다."
               actions={<>
                 <button className="secondary-button" disabled={loading} onClick={() => run(() => load([]))}>새로고침</button>
                 <button onClick={() => setCreating(true)}>그룹 생성</button>
               </>}>
          {items.length === 0 && <p className="center-message">{loading ? '불러오는 중...' : '아직 없습니다. [그룹 생성]을 누르세요.'}</p>}
          {items.length > 0 && (
            <table className="record-table">
              <thead>
                <tr>
                  <th>그룹 이름</th>
                  <th>만든 시각</th>
                </tr>
              </thead>
              <tbody>
                {items.map((item) => (
                  <tr key={item.id}>
                    <td className="long-text"><a href={'#groups/' + item.id}>{item.name}</a></td>
                    <td>{formatDateTime(item.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          {hasMore && <button className="secondary-button more-button" disabled={loading} onClick={() => run(() => load(items))}>더 보기</button>}
        </Panel>
      )}
      {tab === 'changes' && <ChangeHistory kind="GROUP" groupId={null} permissionId={null} />}

      {creating && (
        <NamePanel title="그룹 생성" help="예: 영상팀. 만든 뒤 폴더 권한과 사용자를 넣습니다." saveLabel="그룹 생성" startName=""
                   saving={loading} errorMessage={errorMessage} onSave={handleCreate} onClose={() => setCreating(false)} />
      )}
    </>
  );
}
