// 사용자 그룹 상세 화면. 주소는 #groups/번호
//   제목 오른쪽 : [이름 바꾸기], [그룹 삭제]
//   [폴더 권한] 탭 : 그룹이 가진 권한. 체크하고 [삭제], [권한 추가]
//   [사용자] 탭    : 그룹의 사람. 체크하고 [삭제], [사용자 추가]
//   [변경 기록] 탭 : 이 그룹의 기록만                     (components/ChangeHistory.jsx)
// 바꾸면 그 사람들의 다음 요청부터 바로 적용됩니다. (다시 로그인하지 않아도 됨)
import { useEffect, useState } from 'react';
import {
  addGroupMember, deleteGroup, getGroup, getGroupMembers, getPermissions, getPermissionsOfGroup, getUsers, grantPermission,
  removeGroupMember, renameGroup, revokePermission,
} from '../api.js';
import { formatDateTime, uploadModesText } from '../format.js';
import { findMenuItem } from '../menu.js';
import { useServerWork } from '../useServerWork.js';
import AddPanel, { PAGE_SIZE } from '../components/AddPanel.jsx';
import ChangeHistory from '../components/ChangeHistory.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';
import NamePanel from '../components/NamePanel.jsx';
import PageHeader from '../components/PageHeader.jsx';
import Panel, { countOf } from '../components/Panel.jsx';
import SelectTable from '../components/SelectTable.jsx';
import SummaryBox from '../components/SummaryBox.jsx';
import Tabs from '../components/Tabs.jsx';
import UserStatus from '../components/UserStatus.jsx';

const PERMISSIONS_SIZE = 200; // 한 그룹이 가진 권한은 많아야 수십 개라 한 번에 불러옵니다

const TABS = [
  { id: 'permissions', label: '폴더 권한' },
  { id: 'members', label: '사용자' },
  { id: 'changes', label: '변경 기록' },
];

const PERMISSION_COLUMNS = [
  { label: '권한 이름', show: (permission) => <a href={'#permissions/' + permission.id}>{permission.name}</a> },
  { label: '올릴 때 쓸 수 있는 접속', show: uploadModesText },
];

const USER_COLUMNS = [
  { label: '아이디', show: (user) => <a href={'#users/' + user.username}>{user.username}</a> },
  { label: '이름', show: (user) => user.displayName },
  { label: '상태', show: (user) => <UserStatus enabled={user.enabled} /> },
];

export default function GroupDetailPage({ groupId }) {
  const [group, setGroup] = useState(null); // null 이면 아직 불러오지 못함
  const [tab, setTab] = useState('permissions');
  const [permissions, setPermissions] = useState([]);
  const [selectedPermissionIds, setSelectedPermissionIds] = useState([]);
  const [members, setMembers] = useState([]);
  const [hasMoreMembers, setHasMoreMembers] = useState(false);
  const [selectedUsernames, setSelectedUsernames] = useState([]);
  const [openPanel, setOpenPanel] = useState(null); // 오른쪽에 연 칸: 'rename', 'add-permissions', 'add-members', 없으면 null
  const [question, setQuestion] = useState(null);   // 한 번 더 묻는 창 (ConfirmDialog.jsx)
  const { loading, errorMessage, run } = useServerWork();

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    run(async () => {
      setGroup(await getGroup(groupId));
      await loadPermissions();
      await loadMembers([]);
    });
  }, []);

  async function loadPermissions() {
    setPermissions(await getPermissionsOfGroup(groupId, PERMISSIONS_SIZE));
    setSelectedPermissionIds([]);
  }

  /** 지금까지 불러온 것(loaded)의 마지막 사람 다음부터 불러와 아래에 붙입니다. 비어 있으면 처음부터 */
  async function loadMembers(loaded) {
    const afterUsername = loaded.length === 0 ? null : loaded[loaded.length - 1].username;
    const found = await getGroupMembers(groupId, afterUsername, PAGE_SIZE);
    setMembers(loaded.concat(found));
    setHasMoreMembers(found.length === PAGE_SIZE);
    setSelectedUsernames([]);
  }

  // ───────── 그룹 ─────────

  function handleRename(newName) {
    run(async () => {
      setGroup(await renameGroup(groupId, newName));
      setOpenPanel(null);
    });
  }

  function askDelete() {
    setQuestion({
      title: '그룹 삭제',
      message: '그룹 "' + group.name + '" 을(를) 삭제할까요? 사람이 남아 있으면 삭제할 수 없습니다. 폴더 권한은 삭제되지 않고 이 그룹에서만 빠집니다.',
      confirmLabel: '삭제',
      onConfirm: () => run(async () => {
        await deleteGroup(groupId);
        window.location.hash = 'groups';
      }),
    });
  }

  // ───────── 폴더 권한 ─────────

  /** 고른 권한들을 하나씩 줍니다. 하나마다 변경 기록이 남습니다. 중간에 실패해도 준 것까지는 표에 보입니다. */
  async function handleAddPermissions(permissionIds) {
    return await run(async () => {
      try {
        for (const permissionId of permissionIds) {
          await grantPermission(groupId, permissionId);
        }
      } finally {
        await loadPermissions();
      }
    });
  }

  function askRemovePermissions() {
    setQuestion({
      title: '그룹에서 폴더 권한 삭제',
      message: '폴더 권한 ' + selectedPermissionIds.length + '개를 이 그룹에서 삭제할까요? 권한 자체는 남습니다. 이 그룹 사람들은 그 폴더를 바로 쓸 수 없게 됩니다. (다른 권한이나 그룹으로 받았으면 그대로)',
      confirmLabel: '삭제',
      onConfirm: () => run(async () => {
        try {
          for (const permissionId of selectedPermissionIds) {
            await revokePermission(groupId, permissionId);
          }
        } finally {
          await loadPermissions();
        }
      }),
    });
  }

  // ───────── 사용자 ─────────

  async function handleAddMembers(usernames) {
    return await run(async () => {
      try {
        for (const username of usernames) {
          await addGroupMember(groupId, username);
        }
      } finally {
        await loadMembers([]);
      }
    });
  }

  function askRemoveMembers() {
    setQuestion({
      title: '그룹에서 사용자 삭제',
      message: '사용자 ' + selectedUsernames.length + '명을 이 그룹에서 삭제할까요? 계정은 남습니다. 이 그룹이 가진 폴더를 바로 쓸 수 없게 됩니다. (다른 그룹으로 받았으면 그대로)',
      confirmLabel: '삭제',
      onConfirm: () => run(async () => {
        try {
          for (const username of selectedUsernames) {
            await removeGroupMember(groupId, username);
          }
        } finally {
          await loadMembers([]);
        }
      }),
    });
  }

  if (group === null) {
    return (
      <>
        <PageHeader menuItem={findMenuItem('groups')} />
        <p className={errorMessage ? 'error-message' : 'center-message'}>{errorMessage || '불러오는 중...'}</p>
      </>
    );
  }

  return (
    <>
      <PageHeader menuItem={findMenuItem('groups')} name={group.name}>
        <button className="secondary-button" disabled={loading} onClick={() => setOpenPanel('rename')}>이름 바꾸기</button>
        <button className="danger-button" disabled={loading} onClick={askDelete}>그룹 삭제</button>
      </PageHeader>
      {errorMessage && openPanel === null && <p className="error-message">{errorMessage}</p>}

      <SummaryBox rows={[
        { label: '그룹 이름', value: group.name },
        { label: '사용자', value: countOf(members, hasMoreMembers) + '명' },
        { label: '폴더 권한', value: permissions.length + '개' },
        { label: '만든 시각', value: formatDateTime(group.createdAt) },
      ]} />

      <Tabs tabs={TABS} current={tab} onChange={setTab} />

      {tab === 'permissions' && (
        <Panel title="폴더 권한" countText={countOf(permissions, false)} description="여러 권한을 가지면 합쳐집니다."
               actions={<>
                 <button className="secondary-button" disabled={loading || selectedPermissionIds.length === 0} onClick={askRemovePermissions}>삭제</button>
                 <button onClick={() => setOpenPanel('add-permissions')}>권한 추가</button>
               </>}>
          <SelectTable items={permissions} keyName="id" columns={PERMISSION_COLUMNS}
                       selectedKeys={selectedPermissionIds} onSelect={setSelectedPermissionIds}
                       emptyText="가진 폴더 권한이 없습니다. 이 그룹으로는 아무 폴더도 쓸 수 없습니다." />
        </Panel>
      )}

      {tab === 'members' && (
        <Panel title="사용자" countText={countOf(members, hasMoreMembers)} description="한 사람이 여러 그룹에 속할 수 있습니다."
               actions={<>
                 <button className="secondary-button" disabled={loading || selectedUsernames.length === 0} onClick={askRemoveMembers}>삭제</button>
                 <button onClick={() => setOpenPanel('add-members')}>사용자 추가</button>
               </>}>
          <SelectTable items={members} keyName="username" columns={USER_COLUMNS}
                       selectedKeys={selectedUsernames} onSelect={setSelectedUsernames} emptyText="아직 사용자가 없습니다." />
          {hasMoreMembers && <button className="secondary-button more-button" disabled={loading} onClick={() => run(() => loadMembers(members))}>더 보기</button>}
        </Panel>
      )}

      {tab === 'changes' && <ChangeHistory kind="GROUP" groupId={groupId} permissionId={null} />}

      {openPanel === 'rename' && (
        <NamePanel title="그룹 이름 바꾸기" help="사용자와 폴더 권한은 그대로입니다." saveLabel="저장" startName={group.name}
                   saving={loading} errorMessage={errorMessage} onSave={handleRename} onClose={() => setOpenPanel(null)} />
      )}
      {openPanel === 'add-permissions' && (
        <AddPanel title={group.name + ' 에 폴더 권한 추가'} addLabel="권한 추가" keyName="id" columns={PERMISSION_COLUMNS}
                  loadPage={(last) => getPermissions(last ? last.name : null, PAGE_SIZE)}
                  existingKeys={permissions.map((permission) => permission.id)}
                  saving={loading} errorMessage={errorMessage} onAdd={handleAddPermissions} onClose={() => setOpenPanel(null)} />
      )}
      {openPanel === 'add-members' && (
        <AddPanel title={group.name + ' 에 사용자 추가'} addLabel="사용자 추가" keyName="username" columns={USER_COLUMNS}
                  searchLabel="아이디 (이 글자부터)"
                  loadPage={(last, searchText) => getUsers(last ? '' : searchText, last ? last.username : null, PAGE_SIZE)}
                  existingKeys={members.map((member) => member.username)}
                  saving={loading} errorMessage={errorMessage} onAdd={handleAddMembers} onClose={() => setOpenPanel(null)} />
      )}
      <ConfirmDialog question={question} onClose={() => setQuestion(null)} />
    </>
  );
}
