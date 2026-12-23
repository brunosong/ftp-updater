// 폴더 권한 목록 화면. 이름을 누르면 상세 화면(pages/PermissionDetailPage.jsx)으로 갑니다.
//   [폴더 권한] 탭  표, [권한 생성]                       (components/NamePanel.jsx)
//   [변경 기록] 탭 모든 권한의 변경 기록. 지운 것도 나옴  (components/ChangeHistory.jsx)
import { useEffect, useState } from 'react';
import { createPermission, getPermissions } from '../api.js';
import { formatDateTime, uploadModesText } from '../format.js';
import { findMenuItem } from '../menu.js';
import { useServerWork } from '../useServerWork.js';
import ChangeHistory from '../components/ChangeHistory.jsx';
import NamePanel from '../components/NamePanel.jsx';
import PageHeader from '../components/PageHeader.jsx';
import Panel, { countOf } from '../components/Panel.jsx';
import Tabs from '../components/Tabs.jsx';

const PAGE_SIZE = 100;

const TABS = [
  { id: 'list', label: '폴더 권한' },
  { id: 'changes', label: '변경 기록' },
];

export default function PermissionsPage() {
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
    const found = await getPermissions(afterName, PAGE_SIZE);
    setItems(loaded.concat(found));
    setHasMore(found.length === PAGE_SIZE);
  }

  /** 만들면 바로 상세 화면으로 가서 나머지를 정하게 합니다. */
  function handleCreate(name) {
    run(async () => {
      const created = await createPermission(name);
      window.location.hash = 'permissions/' + created.id;
    });
  }

  return (
    <>
      <PageHeader menuItem={findMenuItem('permissions')} />
      <Tabs tabs={TABS} current={tab} onChange={setTab} />
      {errorMessage && !creating && <p className="error-message">{errorMessage}</p>}

      {tab === 'list' && (
        <Panel title="폴더 권한" countText={countOf(items, hasMore)} description="기본은 막힘입니다. 권한을 만들어 그룹에 주면 그 그룹 사람들이 쓸 수 있습니다. 관리자도 같습니다."
               actions={<>
                 <button className="secondary-button" disabled={loading} onClick={() => run(() => load([]))}>새로고침</button>
                 <button onClick={() => setCreating(true)}>권한 생성</button>
               </>}>
          {items.length === 0 && <p className="center-message">{loading ? '불러오는 중...' : '아직 없습니다. [권한 생성]을 누르세요.'}</p>}
          {items.length > 0 && (
            <table className="record-table">
              <thead>
                <tr>
                  <th>권한 이름</th>
                  <th>올릴 때 쓸 수 있는 접속</th>
                  <th>만든 시각</th>
                </tr>
              </thead>
              <tbody>
                {items.map((item) => (
                  <tr key={item.id}>
                    <td className="long-text"><a href={'#permissions/' + item.id}>{item.name}</a></td>
                    <td>{uploadModesText(item)}</td>
                    <td>{formatDateTime(item.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
          {hasMore && <button className="secondary-button more-button" disabled={loading} onClick={() => run(() => load(items))}>더 보기</button>}
        </Panel>
      )}
      {tab === 'changes' && <ChangeHistory kind="FOLDER" groupId={null} permissionId={null} />}

      {creating && (
        <NamePanel title="권한 생성" help="예: 영상 올리기. 만든 뒤 폴더를 넣고 그룹에 줍니다." saveLabel="권한 생성" startName=""
                   saving={loading} errorMessage={errorMessage} onSave={handleCreate} onClose={() => setCreating(false)} />
      )}
    </>
  );
}
