// 사용자 그룹 화면: 사람을 묶고(예: 영상팀), 그 그룹이 가질 폴더 권한을 고릅니다.
// 폴더 권한을 만들고 고치는 일은 폴더 권한 화면(pages/PermissionsPage.jsx)에서 합니다.
//
//   [그룹] 탭      왼쪽   : 그룹 목록, 새 그룹 칸, [더 보기]   (components/NameList.jsx)
//                  오른쪽 : 고른 그룹. 안에 탭이 둘
//                           [폴더 권한] 그룹이 가진 권한, [폴더 권한 선택]  (components/GroupPermissions.jsx, PermissionPicker.jsx)
//                           [사람]      그룹의 사람, [사용자 선택]          (components/GroupMembers.jsx, UserPicker.jsx)
//   [변경 기록] 탭 그룹을 만들고 이름을 바꾸고 지운 것, 사람과 권한을 넣고 뺀 것 (components/ChangeHistory.jsx)
//
// 고른 그룹(selectedGroup)은 App.jsx 가 기억합니다. 그래서 다른 화면에 갔다 와도 그대로입니다.
import { useEffect, useState } from 'react';
import {
  addGroupMember, createGroup, deleteGroup, getGroupMembers, getGroups, getPermissionsOfGroup, grantPermission,
  removeGroupMember, renameGroup, revokePermission,
} from '../api.js';
import ChangeHistory from '../components/ChangeHistory.jsx';
import GroupMembers from '../components/GroupMembers.jsx';
import GroupPermissions from '../components/GroupPermissions.jsx';
import NameList from '../components/NameList.jsx';
import Tabs from '../components/Tabs.jsx';

const PAGE_SIZE = 100;
const GROUP_PERMISSIONS_SIZE = 200; // 한 그룹이 가진 권한은 많아야 수십 개라 한 번에 불러옵니다

const TABS = [
  { id: 'groups', label: '그룹' },
  { id: 'changes', label: '변경 기록' },
];

// 고른 그룹 안의 탭
const DETAIL_TABS = [
  { id: 'permissions', label: '폴더 권한' },
  { id: 'members', label: '사람' },
];

export default function GroupsPage({ selectedGroup, onSelectGroup, onSelectPermission }) {
  const [tab, setTab] = useState('groups'); // 지금 보는 탭 (TABS 의 id)
  const [detailTab, setDetailTab] = useState('permissions'); // 고른 그룹에서 보는 탭 (DETAIL_TABS 의 id). 다른 그룹을 골라도 그대로
  const [groups, setGroups] = useState([]);
  const [hasMoreGroups, setHasMoreGroups] = useState(false);
  const [members, setMembers] = useState([]);
  const [hasMoreMembers, setHasMoreMembers] = useState(false);
  const [permissions, setPermissions] = useState([]); // 고른 그룹이 가진 폴더 권한
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    run(async () => {
      await loadGroups();
      if (selectedGroup !== null) {
        await loadMembers(selectedGroup);
        await loadPermissions(selectedGroup);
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

  // ───────── 불러오기 ─────────

  async function loadGroups() {
    const found = await getGroups(null, PAGE_SIZE);
    setGroups(found);
    setHasMoreGroups(found.length === PAGE_SIZE);
  }

  async function loadMembers(group) {
    const found = await getGroupMembers(group.id, null, PAGE_SIZE);
    setMembers(found);
    setHasMoreMembers(found.length === PAGE_SIZE);
  }

  async function loadPermissions(group) {
    setPermissions(await getPermissionsOfGroup(group.id, GROUP_PERMISSIONS_SIZE));
  }

  /** [더 보기]: 지금 목록의 마지막 줄 다음부터 불러와 아래에 붙입니다. */
  async function loadMoreGroups() {
    const found = await getGroups(groups[groups.length - 1].name, PAGE_SIZE);
    setGroups(groups.concat(found));
    setHasMoreGroups(found.length === PAGE_SIZE);
  }

  async function loadMoreMembers() {
    const found = await getGroupMembers(selectedGroup.id, members[members.length - 1].username, PAGE_SIZE);
    setMembers(members.concat(found));
    setHasMoreMembers(found.length === PAGE_SIZE);
  }

  // ───────── 그룹 ─────────

  async function selectGroup(group) {
    await loadMembers(group);
    await loadPermissions(group);
    onSelectGroup(group);
  }

  async function handleCreateGroup(name) {
    return await run(async () => {
      const created = await createGroup(name);
      await loadGroups();
      await selectGroup(created);
    });
  }

  function handleRenameGroup() {
    const newName = window.prompt('그룹의 새 이름을 적어 주세요. 사람과 폴더 권한은 그대로입니다.', selectedGroup.name);
    if (newName === null) { // [취소]
      return;
    }
    run(async () => {
      onSelectGroup(await renameGroup(selectedGroup.id, newName.trim()));
      await loadGroups(); // 이름순이라 자리가 바뀔 수 있음
    });
  }

  function handleDeleteGroup() {
    if (!window.confirm('그룹 "' + selectedGroup.name + '" 을(를) 지울까요? 폴더 권한은 지워지지 않고 이 그룹에서만 빠집니다.')) {
      return;
    }
    run(async () => {
      await deleteGroup(selectedGroup.id);
      onSelectGroup(null);
      await loadGroups();
    });
  }

  // ───────── 사람 ─────────

  function handleAddMember(username) {
    run(async () => {
      await addGroupMember(selectedGroup.id, username);
      await loadMembers(selectedGroup);
    });
  }

  function handleRemoveMember(username) {
    if (!window.confirm(username + ' 을(를) 이 그룹에서 뺄까요? 이 그룹에 준 폴더를 바로 쓸 수 없게 됩니다. (다른 그룹에서 받았으면 그대로)')) {
      return;
    }
    run(async () => {
      await removeGroupMember(selectedGroup.id, username);
      await loadMembers(selectedGroup);
    });
  }

  // ───────── 폴더 권한 ─────────

  function handleGrant(permission) {
    run(async () => {
      await grantPermission(selectedGroup.id, permission.id);
      await loadPermissions(selectedGroup);
    });
  }

  function handleRevoke(permission) {
    if (!window.confirm('이 그룹에서 폴더 권한 "' + permission.name + '" 을(를) 뺄까요? 이 그룹 사람들은 그 폴더를 바로 쓸 수 없게 됩니다. (다른 권한으로 받았으면 그대로)')) {
      return;
    }
    run(async () => {
      await revokePermission(selectedGroup.id, permission.id);
      await loadPermissions(selectedGroup);
    });
  }

  if (tab === 'changes') {
    return (
      <>
        <Tabs tabs={TABS} current={tab} onChange={setTab} />
        <ChangeHistory kind="GROUP" selectedItem={selectedGroup} />
      </>
    );
  }

  return (
    <>
      <Tabs tabs={TABS} current={tab} onChange={setTab} />

      {errorMessage && <p className="error-message">{errorMessage}</p>}

      <div className="group-layout">
        <NameList items={groups} selectedId={selectedGroup ? selectedGroup.id : null} loading={loading}
                  newLabel="새 그룹 (예: 영상팀)" emptyText="그룹이 없습니다."
                  hasMore={hasMoreGroups} onLoadMore={() => run(loadMoreGroups)}
                  onSelect={(group) => run(() => selectGroup(group))} onCreate={handleCreateGroup} />

        {selectedGroup === null && (
          <section className="card group-detail">
            <p className="center-message">왼쪽에서 그룹을 고르거나 새로 만드세요.</p>
          </section>
        )}

        {selectedGroup !== null && (
          <section className="card group-detail">
            <div className="card-header">
              <h2>{selectedGroup.name}</h2>
              <div className="card-actions">
                <button className="secondary-button" disabled={loading} onClick={handleRenameGroup}>이름 바꾸기</button>
                <button className="danger-button" disabled={loading} onClick={handleDeleteGroup}>그룹 지우기</button>
              </div>
            </div>

            <Tabs tabs={DETAIL_TABS} current={detailTab} onChange={setDetailTab} />
            {/* key: 다른 그룹을 고르면 열어 둔 칸을 닫음 */}
            {detailTab === 'permissions' && (
              <GroupPermissions key={selectedGroup.id} groupName={selectedGroup.name} permissions={permissions}
                                loading={loading} onGrant={handleGrant} onRevoke={handleRevoke}
                                onOpenPermission={onSelectPermission} />
            )}
            {detailTab === 'members' && (
              <GroupMembers key={selectedGroup.id} groupName={selectedGroup.name} members={members} loading={loading}
                            hasMore={hasMoreMembers} onLoadMore={() => run(loadMoreMembers)}
                            onAdd={handleAddMember} onRemove={handleRemoveMember} />
            )}
          </section>
        )}
      </div>
    </>
  );
}
