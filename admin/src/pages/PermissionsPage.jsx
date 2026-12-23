// 폴더 권한 화면: 누가 어느 폴더에서 무엇을 할 수 있는지 정합니다. 사람마다가 아니라 그룹에 정합니다.
//
//   왼쪽    : 그룹 목록, 새 그룹 칸, [더 보기]                    (components/GroupList.jsx)
//   오른쪽  : 고른 그룹. 탭 넷
//             [폴더]      쓸 수 있는 폴더 표                      (components/GroupFolders.jsx)
//             [사람]      그룹의 사람 표                          (components/GroupMembers.jsx)
//             [접속]      올릴 때 쓸 수 있는 접속 (일반/트랜스코딩) (components/GroupUploadModes.jsx)
//             [변경 기록] 이 그룹의 폴더 권한 변경 기록                (components/PermissionChangeTable.jsx)
//
// 모든 그룹의 변경 기록은 폴더 권한 변경 기록 화면(pages/PermissionChangesPage.jsx)에 있습니다.
//
// 규칙: 기본은 막힘. 속한 그룹에 허용된 폴더(와 그 아래 폴더)만 쓸 수 있습니다. 관리자도 같습니다.
// 바꾸면 그 사람의 다음 요청부터 바로 적용됩니다. (다시 로그인하지 않아도 됨)
import { useEffect, useState } from 'react';
import {
  addGroupMember, allowGroupFolder, changeGroupUploadModes, createGroup, deleteGroup, disallowGroupFolder,
  getGroupFolders, getGroupMembers, getGroups, getPermissionChanges, removeGroupMember,
} from '../api.js';
import GroupList from '../components/GroupList.jsx';
import GroupUploadModes from '../components/GroupUploadModes.jsx';
import GroupFolders from '../components/GroupFolders.jsx';
import GroupMembers from '../components/GroupMembers.jsx';
import PermissionChangeTable from '../components/PermissionChangeTable.jsx';

const PAGE_SIZE = 100;

const TABS = [
  { id: 'folders', label: '폴더' },
  { id: 'members', label: '사람' },
  { id: 'upload-modes', label: '접속' },
  { id: 'changes', label: '변경 기록' },
];

export default function PermissionsPage() {
  const [groups, setGroups] = useState([]);
  const [hasMoreGroups, setHasMoreGroups] = useState(false);
  const [selectedGroup, setSelectedGroup] = useState(null);
  const [tab, setTab] = useState('folders'); // 지금 보는 탭 (TABS 의 id)
  const [folders, setFolders] = useState([]);
  const [hasMoreFolders, setHasMoreFolders] = useState(false);
  const [members, setMembers] = useState([]);
  const [hasMoreMembers, setHasMoreMembers] = useState(false);
  const [changes, setChanges] = useState([]);
  const [hasMoreChanges, setHasMoreChanges] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    run(loadGroups);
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

  async function loadMembers(group) {
    const found = await getGroupMembers(group.id, null, PAGE_SIZE);
    setMembers(found);
    setHasMoreMembers(found.length === PAGE_SIZE);
  }

  async function loadChanges(group) {
    const found = await getPermissionChanges(group.id, null, PAGE_SIZE);
    setChanges(found);
    setHasMoreChanges(found.length === PAGE_SIZE);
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

  async function loadMoreMembers() {
    const found = await getGroupMembers(selectedGroup.id, members[members.length - 1].username, PAGE_SIZE);
    setMembers(members.concat(found));
    setHasMoreMembers(found.length === PAGE_SIZE);
  }

  async function loadMoreChanges() {
    const found = await getPermissionChanges(selectedGroup.id, changes[changes.length - 1].id, PAGE_SIZE);
    setChanges(changes.concat(found));
    setHasMoreChanges(found.length === PAGE_SIZE);
  }

  // ───────── 그룹 ─────────

  /** 그룹을 고릅니다. null 이면 아무것도 고르지 않음 */
  async function selectGroup(group) {
    if (group !== null) {
      await loadFolders(group);
      await loadMembers(group);
      await loadChanges(group);
    }
    setSelectedGroup(group);
  }

  async function handleCreateGroup(name) {
    return await run(async () => {
      const created = await createGroup(name);
      await loadGroups();
      await selectGroup(created);
    });
  }

  function handleDeleteGroup() {
    if (!window.confirm('그룹 "' + selectedGroup.name + '" 을(를) 지울까요? 허용한 폴더도 함께 지워집니다.')) {
      return;
    }
    run(async () => {
      await deleteGroup(selectedGroup.id);
      await loadGroups();
      await selectGroup(null);
    });
  }

  // ───────── 접속, 폴더, 사람 ─────────

  function handleChangeUploadModes(allowNormal, allowTranscoding) {
    run(async () => {
      const changed = await changeGroupUploadModes(selectedGroup.id, allowNormal, allowTranscoding);
      setSelectedGroup(changed);
      setGroups(groups.map((group) => (group.id === changed.id ? changed : group)));
      await loadChanges(changed);
    });
  }

  async function handleAllowFolder(folderPath, canUpload, canChange) {
    return await run(async () => {
      await allowGroupFolder(selectedGroup.id, folderPath, canUpload, canChange);
      await loadFolders(selectedGroup);
      await loadChanges(selectedGroup);
    });
  }

  function handleDisallowFolder(folderPath) {
    if (!window.confirm('"' + folderPath + '" 을(를) 이 그룹에서 뺄까요? 이 그룹 사람들은 바로 쓸 수 없게 됩니다. (다른 그룹에서 허용했으면 그대로)')) {
      return;
    }
    run(async () => {
      await disallowGroupFolder(selectedGroup.id, folderPath);
      await loadFolders(selectedGroup);
      await loadChanges(selectedGroup);
    });
  }

  async function handleAddMember(username) {
    return await run(async () => {
      await addGroupMember(selectedGroup.id, username);
      await loadMembers(selectedGroup);
      await loadChanges(selectedGroup);
    });
  }

  function handleRemoveMember(username) {
    if (!window.confirm(username + ' 을(를) 이 그룹에서 뺄까요?')) {
      return;
    }
    run(async () => {
      await removeGroupMember(selectedGroup.id, username);
      await loadMembers(selectedGroup);
      await loadChanges(selectedGroup);
    });
  }

  return (
    <>
      <p className="notice">
        기본은 막힘입니다. 속한 그룹에 허용된 폴더와 그 아래 폴더만 쓸 수 있고, 여러 그룹에 속하면 합쳐집니다. 관리자도 같습니다.
        바꾸면 다음 요청부터 바로 적용됩니다.
      </p>

      {errorMessage && <p className="error-message">{errorMessage}</p>}

      <div className="permission-layout">
        <GroupList groups={groups} selectedGroupId={selectedGroup ? selectedGroup.id : null} loading={loading}
                   hasMore={hasMoreGroups} onLoadMore={() => run(loadMoreGroups)}
                   onSelect={(group) => run(() => selectGroup(group))} onCreate={handleCreateGroup} />

        {selectedGroup === null && (
          <section className="card permission-detail">
            <p className="center-message">왼쪽에서 그룹을 고르거나 새로 만드세요.</p>
          </section>
        )}

        {selectedGroup !== null && (
          <section className="card permission-detail">
            <div className="card-header">
              <h2>{selectedGroup.name}</h2>
              <button className="danger-button" disabled={loading} onClick={handleDeleteGroup}>그룹 지우기</button>
            </div>

            <div className="tabs">
              {TABS.map((item) => (
                <button key={item.id} className={item.id === tab ? 'tab current' : 'tab'} onClick={() => setTab(item.id)}>
                  {item.label}
                </button>
              ))}
            </div>

            {/* key: 다른 그룹을 고르면 입력 칸을 비움 */}
            {tab === 'folders' && (
              <GroupFolders key={selectedGroup.id} folders={folders} loading={loading}
                            hasMore={hasMoreFolders} onLoadMore={() => run(loadMoreFolders)}
                            onAllow={handleAllowFolder} onDisallow={handleDisallowFolder} />
            )}
            {tab === 'members' && (
              <GroupMembers key={selectedGroup.id} members={members} loading={loading}
                            hasMore={hasMoreMembers} onLoadMore={() => run(loadMoreMembers)}
                            onAdd={handleAddMember} onRemove={handleRemoveMember} />
            )}
            {tab === 'upload-modes' && (
              <GroupUploadModes group={selectedGroup} loading={loading} onChange={handleChangeUploadModes} />
            )}
            {tab === 'changes' && (
              <>
                <PermissionChangeTable changes={changes} />
                <footer className="bottom-bar">
                  <span>{loading ? '불러오는 중...' : changes.length + '건 표시'}</span>
                  {hasMoreChanges && (
                    <button className="secondary-button" onClick={() => run(loadMoreChanges)} disabled={loading}>더 보기</button>
                  )}
                </footer>
              </>
            )}
          </section>
        )}
      </div>
    </>
  );
}
