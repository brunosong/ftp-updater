// 사용자 상세 화면. 주소는 #users/아이디
//   제목 오른쪽 : [비밀번호 초기화], [관리자로 정하기/빼기], [비활성화/다시 활성화]
//   [그룹] 탭           : 속한 그룹. 체크하고 [삭제], [그룹에 추가]
//   [계정 변경 기록] 탭 : 이 계정을 누가 언제 바꿨는지      (components/UserChangeHistory.jsx)
//
// 계정을 지우는 기능은 없습니다. 지우면 파일 기록의 "누가"가 누구였는지 알 수 없어서 비활성화만 합니다.
// 내 계정은 비활성화하거나 관리자에서 뺄 수 없어서 단추를 보여주지 않습니다. (진짜로 막는 곳은 서버)
import { useEffect, useState } from 'react';
import {
  addGroupMember, changeAdmin, disableUser, enableUser, getGroups, getGroupsOfUser, getUser, removeGroupMember, resetPassword,
} from '../api.js';
import { formatDateTime } from '../format.js';
import { findMenuItem } from '../menu.js';
import { useServerWork } from '../useServerWork.js';
import AddPanel, { PAGE_SIZE } from '../components/AddPanel.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';
import IssuedPassword from '../components/IssuedPassword.jsx';
import PageHeader from '../components/PageHeader.jsx';
import Panel, { countOf } from '../components/Panel.jsx';
import SelectTable from '../components/SelectTable.jsx';
import SummaryBox from '../components/SummaryBox.jsx';
import Tabs from '../components/Tabs.jsx';
import UserChangeHistory from '../components/UserChangeHistory.jsx';
import UserStatus from '../components/UserStatus.jsx';

const USER_GROUPS_SIZE = 200; // 한 사람이 속한 그룹은 많아야 수십 개라 한 번에 불러옵니다

const TABS = [
  { id: 'groups', label: '그룹' },
  { id: 'changes', label: '계정 변경 기록' },
];

const GROUP_COLUMNS = [
  { label: '그룹 이름', show: (group) => <a href={'#groups/' + group.id}>{group.name}</a> },
  { label: '만든 시각', show: (group) => formatDateTime(group.createdAt) },
];

export default function UserDetailPage({ username, myUsername }) {
  const [user, setUser] = useState(null); // null 이면 아직 불러오지 못함
  const [tab, setTab] = useState('groups');
  const [groups, setGroups] = useState([]);
  const [selectedGroupIds, setSelectedGroupIds] = useState([]);
  const [adding, setAdding] = useState(false);                // 그룹을 고르는 칸을 열었는지
  const [issuedPassword, setIssuedPassword] = useState(null); // 방금 초기화한 임시 비밀번호 { user, temporaryPassword }
  const [changeCount, setChangeCount] = useState(0);          // 계정을 바꾼 횟수. 바꾸면 변경 기록을 다시 불러오게 함
  const [question, setQuestion] = useState(null);             // 한 번 더 묻는 창 (ConfirmDialog.jsx)
  const { loading, errorMessage, run } = useServerWork();

  const isMe = username === myUsername;

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    run(async () => {
      setUser(await getUser(username));
      await loadGroups();
    });
  }, []);

  async function loadGroups() {
    setGroups(await getGroupsOfUser(username, USER_GROUPS_SIZE));
    setSelectedGroupIds([]);
  }

  // ───────── 계정 바꾸기 ─────────

  /** 계정을 바꾸는 일(change)을 하고, 서버가 돌려준 새 값으로 화면을 바꿉니다. */
  function changeUser(change) {
    run(async () => {
      setUser(await change());
      setChangeCount(changeCount + 1);
    });
  }

  function askDisable() {
    setQuestion({
      title: '사용자 비활성화',
      message: username + ' 계정을 비활성화할까요? 지금 로그인해 있어도 바로 막힙니다.',
      confirmLabel: '비활성화',
      onConfirm: () => changeUser(() => disableUser(user.id)),
    });
  }

  /** 일반이면 관리자로, 관리자면 일반으로 */
  function askChangeAdmin() {
    const message = user.admin
      ? username + ' 을(를) 관리자에서 뺄까요? 관리자 콘솔을 바로 쓸 수 없게 됩니다.'
      : username + ' 을(를) 관리자로 정할까요? 모든 기록을 보고 계정과 권한을 바꿀 수 있게 됩니다.';
    setQuestion({
      title: user.admin ? '관리자에서 빼기' : '관리자로 정하기',
      message: message + ' (본인은 다시 로그인해야 합니다)',
      confirmLabel: user.admin ? '빼기' : '정하기',
      onConfirm: () => changeUser(() => changeAdmin(user.id, !user.admin)),
    });
  }

  function askResetPassword() {
    setQuestion({
      title: '비밀번호 초기화',
      message: isMe
        ? '내 비밀번호를 초기화할까요? 새 비밀번호를 적어 둔 뒤 다시 로그인해야 합니다.'
        : username + ' 의 비밀번호를 초기화할까요? 예전 비밀번호와 지금 로그인은 바로 막힙니다.',
      confirmLabel: '초기화',
      onConfirm: () => run(async () => {
        setIssuedPassword(await resetPassword(user.id));
        if (!isMe) { // 내 것을 바꿨으면 지금 로그인이 이미 막혀서 더 부를 수 없음
          setChangeCount(changeCount + 1);
        }
      }),
    });
  }

  // ───────── 그룹 ─────────

  /** 고른 그룹들에 하나씩 넣습니다. 하나마다 변경 기록이 남습니다. 중간에 실패해도 넣은 것까지는 표에 보입니다. */
  async function handleAddGroups(groupIds) {
    return await run(async () => {
      try {
        for (const groupId of groupIds) {
          await addGroupMember(groupId, username);
        }
      } finally {
        await loadGroups();
      }
    });
  }

  function askRemoveGroups() {
    setQuestion({
      title: '그룹에서 사용자 삭제',
      message: username + ' 을(를) 그룹 ' + selectedGroupIds.length + '개에서 삭제할까요? 계정과 그룹은 남습니다. 그 그룹이 가진 폴더를 바로 쓸 수 없게 됩니다. (다른 그룹으로 받았으면 그대로)',
      confirmLabel: '삭제',
      onConfirm: () => run(async () => {
        try {
          for (const groupId of selectedGroupIds) {
            await removeGroupMember(groupId, username);
          }
        } finally {
          await loadGroups();
        }
      }),
    });
  }

  if (user === null) {
    return (
      <>
        <PageHeader menuItem={findMenuItem('users')} />
        <p className={errorMessage ? 'error-message' : 'center-message'}>{errorMessage || '불러오는 중...'}</p>
      </>
    );
  }

  return (
    <>
      <PageHeader menuItem={findMenuItem('users')} name={user.username}>
        <button className="secondary-button" disabled={loading} onClick={askResetPassword}>비밀번호 초기화</button>
        {!isMe && (
          <button className="secondary-button" disabled={loading} onClick={askChangeAdmin}>
            {user.admin ? '관리자에서 빼기' : '관리자로 정하기'}
          </button>
        )}
        {!isMe && user.enabled && <button className="danger-button" disabled={loading} onClick={askDisable}>비활성화</button>}
        {!user.enabled && (
          <button disabled={loading} onClick={() => changeUser(() => enableUser(user.id))}>다시 활성화</button>
        )}
      </PageHeader>
      {errorMessage && !adding && <p className="error-message">{errorMessage}</p>}
      {issuedPassword && <IssuedPassword issued={issuedPassword} onClose={() => setIssuedPassword(null)} />}

      <SummaryBox rows={[
        { label: '이름', value: user.displayName },
        { label: '구분', value: user.admin ? <span className="admin-badge">관리자</span> : '일반' },
        { label: '상태', value: <UserStatus enabled={user.enabled} /> },
        { label: '마지막 로그인', value: user.lastLoginAt ? formatDateTime(user.lastLoginAt) : '없음' },
        { label: '만든 시각', value: formatDateTime(user.createdAt) },
      ]} />

      <Tabs tabs={TABS} current={tab} onChange={setTab} />

      {tab === 'groups' && (
        <Panel title="속한 그룹" countText={countOf(groups, false)} description="그룹이 가진 폴더 권한을 모두 합쳐서 씁니다."
               actions={<>
                 <button className="secondary-button" disabled={loading || selectedGroupIds.length === 0} onClick={askRemoveGroups}>삭제</button>
                 <button onClick={() => setAdding(true)}>그룹에 추가</button>
               </>}>
          <SelectTable items={groups} keyName="id" columns={GROUP_COLUMNS}
                       selectedKeys={selectedGroupIds} onSelect={setSelectedGroupIds}
                       emptyText="속한 그룹이 없습니다. 아무 폴더도 쓸 수 없습니다." />
        </Panel>
      )}

      {/* key: 계정을 바꾸면 처음부터 다시 불러옴 */}
      {tab === 'changes' && <UserChangeHistory key={changeCount} userId={user.id} />}

      {adding && (
        <AddPanel title={user.username + ' 을(를) 넣을 그룹'} addLabel="그룹에 추가" keyName="id" columns={GROUP_COLUMNS}
                  loadPage={(last) => getGroups(last ? last.name : null, PAGE_SIZE)}
                  existingKeys={groups.map((group) => group.id)}
                  saving={loading} errorMessage={errorMessage} onAdd={handleAddGroups} onClose={() => setAdding(false)} />
      )}
      <ConfirmDialog question={question} onClose={() => setQuestion(null)} />
    </>
  );
}
