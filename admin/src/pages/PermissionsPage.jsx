// 폴더 권한 화면: 그룹에 폴더 권한을 줍니다. 그룹을 만들고 사람을 넣는 일은 사용자 그룹 화면(pages/GroupsPage.jsx)에서 합니다.
//
//   [폴더 권한] 탭 왼쪽   : 그룹 목록, [더 보기]                    (components/GroupList.jsx)
//                  오른쪽 : 고른 그룹이 쓸 수 있는 폴더             (components/GroupFolders.jsx)
//                           올릴 때 쓸 수 있는 접속 (일반/트랜스코딩) (components/GroupUploadModes.jsx)
//   [변경 기록] 탭 폴더와 접속을 바꾼 기록                          (components/ChangeHistory.jsx)
//
// 고른 그룹(selectedGroup)은 App.jsx 가 기억합니다. 그래서 사용자 그룹 화면으로 가도 같은 그룹이 골라져 있습니다.
//
// 규칙: 기본은 막힘. 속한 그룹에 허용된 폴더(와 그 아래 폴더)만 쓸 수 있습니다. 관리자도 같습니다.
// 바꾸면 그 사람의 다음 요청부터 바로 적용됩니다. (다시 로그인하지 않아도 됨)
import { useEffect, useState } from 'react';
import {
  allowGroupFolder, changeGroupUploadModes, disallowGroupFolder, getGroupFolders, getGroups,
} from '../api.js';
import ChangeHistory from '../components/ChangeHistory.jsx';
import GroupList from '../components/GroupList.jsx';
import GroupUploadModes from '../components/GroupUploadModes.jsx';
import GroupFolders from '../components/GroupFolders.jsx';
import Tabs from '../components/Tabs.jsx';

const PAGE_SIZE = 100;

const TABS = [
  { id: 'folders', label: '폴더 권한' },
  { id: 'changes', label: '변경 기록' },
];

export default function PermissionsPage({ selectedGroup, onSelectGroup }) {
  const [groups, setGroups] = useState([]);
  const [hasMoreGroups, setHasMoreGroups] = useState(false);
  const [tab, setTab] = useState('folders'); // 지금 보는 탭 (TABS 의 id)
  const [folders, setFolders] = useState([]);
  const [hasMoreFolders, setHasMoreFolders] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    run(async () => {
      await loadGroups();
      if (selectedGroup !== null) {
        await loadFolders(selectedGroup);
      }
    });
  }, []);

  /** 서버를 부르는 일(work)을 합니다. 하는 동안 단추를 막고, 실패하면 오류를 보여주고 false 를 돌려줍니다. */
  async function run(work) {
    setLoading(true);
    setErrorMessage('');
    try {
      await work();
      return true;
    } catch (error) {
      setErrorMessage(error.message);
      return false;
    } finally {
      setLoading(false);
    }
  }

  // ───────── 불러오기 (처음부터) ─────────

  async function loadGroups() {
    const found = await getGroups(null, PAGE_SIZE);
    setGroups(found);
    setHasMoreGroups(found.length === PAGE_SIZE);
  }

  async function loadFolders(group) {
    const found = await getGroupFolders(group.id, null, PAGE_SIZE);
    setFolders(found);
    setHasMoreFolders(found.length === PAGE_SIZE);
  }

  // ───────── [더 보기]: 지금 표의 마지막 줄 다음부터 불러와 아래에 붙임 ─────────

  async function loadMoreGroups() {
    const found = await getGroups(groups[groups.length - 1].name, PAGE_SIZE);
    setGroups(groups.concat(found));
    setHasMoreGroups(found.length === PAGE_SIZE);
  }

  async function loadMoreFolders() {
    const found = await getGroupFolders(selectedGroup.id, folders[folders.length - 1].folderPath, PAGE_SIZE);
    setFolders(folders.concat(found));
    setHasMoreFolders(found.length === PAGE_SIZE);
  }

  // ───────── 그룹 고르기, 폴더, 접속 ─────────

  async function selectGroup(group) {
    await loadFolders(group);
    onSelectGroup(group);
  }

  async function handleAllowFolder(folderPath, canUpload, canChange) {
    return await run(async () => {
      await allowGroupFolder(selectedGroup.id, folderPath, canUpload, canChange);
      await loadFolders(selectedGroup);
    });
  }

  function handleDisallowFolder(folderPath) {
    if (!window.confirm('"' + folderPath + '" 을(를) 이 그룹에서 뺄까요? 이 그룹 사람들은 바로 쓸 수 없게 됩니다. (다른 그룹에서 허용했으면 그대로)')) {
      return;
    }
    run(async () => {
      await disallowGroupFolder(selectedGroup.id, folderPath);
      await loadFolders(selectedGroup);
    });
  }

  function handleChangeUploadModes(allowNormal, allowTranscoding) {
    run(async () => {
      const changed = await changeGroupUploadModes(selectedGroup.id, allowNormal, allowTranscoding);
      onSelectGroup(changed);
      setGroups(groups.map((group) => (group.id === changed.id ? changed : group)));
    });
  }

  if (tab === 'changes') {
    return (
      <>
        <Tabs tabs={TABS} current={tab} onChange={setTab} />
        <ChangeHistory kind="FOLDER" selectedGroup={selectedGroup} />
      </>
    );
  }

  return (
    <>
      <Tabs tabs={TABS} current={tab} onChange={setTab} />

      <p className="notice">
        기본은 막힘입니다. 속한 그룹에 허용된 폴더와 그 아래 폴더만 쓸 수 있고, 여러 그룹에 속하면 합쳐집니다. 관리자도 같습니다.
        바꾸면 다음 요청부터 바로 적용됩니다.
      </p>

      {errorMessage && <p className="error-message">{errorMessage}</p>}

      <div className="group-layout">
        <GroupList groups={groups} selectedGroupId={selectedGroup ? selectedGroup.id : null} loading={loading}
                   hasMore={hasMoreGroups} onLoadMore={() => run(loadMoreGroups)}
                   onSelect={(group) => run(() => selectGroup(group))} />

        {selectedGroup === null && (
          <section className="card group-detail">
            <p className="center-message">
              왼쪽에서 폴더 권한을 줄 그룹을 고르세요. 그룹은 <a href="#groups">사용자 그룹</a>에서 만듭니다.
            </p>
          </section>
        )}

        {selectedGroup !== null && (
          <section className="card group-detail">
            <div className="card-header">
              <h2>{selectedGroup.name} 의 폴더 권한</h2>
              <a href="#groups">이 그룹의 사람 보기</a>
            </div>

            <h3>쓸 수 있는 폴더</h3>
            {/* key: 다른 그룹을 고르면 입력 칸을 비움 */}
            <GroupFolders key={selectedGroup.id} folders={folders} loading={loading}
                          hasMore={hasMoreFolders} onLoadMore={() => run(loadMoreFolders)}
                          onAllow={handleAllowFolder} onDisallow={handleDisallowFolder} />

            <h3>올릴 때 쓸 수 있는 접속</h3>
            <GroupUploadModes group={selectedGroup} loading={loading} onChange={handleChangeUploadModes} />
          </section>
        )}
      </div>
    </>
  );
}
