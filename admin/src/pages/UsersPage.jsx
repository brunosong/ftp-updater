// 사용자 화면: 이 프로그램에 로그인할 수 있는 사람(계정)을 관리합니다.
//
//   맨 위   : 아이디 찾기 칸, [새 계정]
//             [새 계정]을 누르면 새 계정 칸                       (components/NewUserForm.jsx)
//   가운데  : 임시 비밀번호 알림 (계정을 만들거나 초기화한 직후 한 번만)
//             사용자 표, [더 보기]                                (components/UserTable.jsx)
//   오른쪽  : [그룹]을 누르면 그 사람이 속할 그룹을 고르는 칸이 열림 (components/UserGroups.jsx)
//             [변경 기록]을 누르면 그 사람의 계정 변경 기록이 열림 (components/UserChangeTable.jsx)
//
// 계정을 지우는 기능은 없습니다. 지우면 파일 기록의 "누가"가 누구였는지 알 수 없어서 비활성화만 합니다.
// 비활성화하면 그 사람이 지금 로그인해 있어도 바로 막힙니다.
import { useEffect, useState } from 'react';
import { changeAdmin, createUser, disableUser, enableUser, getUserChanges, getUsers, resetPassword } from '../api.js';
import NewUserForm from '../components/NewUserForm.jsx';
import UserGroups from '../components/UserGroups.jsx';
import UserTable from '../components/UserTable.jsx';
import UserChangeTable from '../components/UserChangeTable.jsx';

const PAGE_SIZE = 100;

export default function UsersPage({ user }) {
  const [users, setUsers] = useState([]);
  const [hasMoreUsers, setHasMoreUsers] = useState(false);
  const [fromUsername, setFromUsername] = useState('');        // 아이디 찾기 칸
  const [showNewUser, setShowNewUser] = useState(false);       // 새 계정 칸을 열었는지
  const [issuedPassword, setIssuedPassword] = useState(null);  // 방금 만든 임시 비밀번호 { user, temporaryPassword, isNew }
  const [selectedUser, setSelectedUser] = useState(null);      // 변경 기록을 보고 있는 사람
  const [groupUser, setGroupUser] = useState(null);            // 그룹을 고르고 있는 사람
  const [changes, setChanges] = useState([]);
  const [hasMoreChanges, setHasMoreChanges] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    run(loadFirstUsers);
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

  // ───────── 목록 ─────────

  async function loadFirstUsers() {
    const found = await getUsers(fromUsername.trim(), null, PAGE_SIZE);
    setUsers(found);
    setHasMoreUsers(found.length === PAGE_SIZE);
  }

  /** [더 보기]: 지금 표의 마지막 사람 다음부터 불러와 아래에 붙입니다. */
  async function loadMoreUsers() {
    const lastUser = users[users.length - 1];
    const found = await getUsers('', lastUser.username, PAGE_SIZE);
    setUsers(users.concat(found));
    setHasMoreUsers(found.length === PAGE_SIZE);
  }

  function handleSearch(event) {
    event.preventDefault(); // 페이지가 새로고침되지 않게
    run(loadFirstUsers);
  }

  /** 표에서 이 사람의 줄만 서버가 준 새 값으로 바꿉니다. */
  function replaceUser(changedUser) {
    setUsers(users.map((item) => (item.id === changedUser.id ? changedUser : item)));
  }

  // ───────── 계정 바꾸기 ─────────

  /** 새 계정 칸의 [추가]. 성공하면 true (칸을 비우라고 알려줌) */
  async function handleCreate(username, displayName, admin) {
    setIssuedPassword(null);
    return await run(async () => {
      const created = await createUser(username, displayName, admin);
      setIssuedPassword({ ...created, isNew: true });
      setShowNewUser(false);
      await loadFirstUsers();
    });
  }

  function handleDisable(target) {
    if (!window.confirm(nameOf(target) + ' 계정을 비활성화할까요? 지금 로그인해 있어도 바로 막힙니다.')) {
      return;
    }
    run(async () => {
      replaceUser(await disableUser(target.id));
      await refreshChanges(target);
    });
  }

  function handleEnable(target) {
    run(async () => {
      replaceUser(await enableUser(target.id));
      await refreshChanges(target);
    });
  }

  /** 일반이면 관리자로, 관리자면 일반으로 */
  function handleChangeAdmin(target) {
    const question = target.admin
      ? nameOf(target) + ' 을(를) 관리자에서 뺄까요? 관리자 페이지를 바로 쓸 수 없게 됩니다.'
      : nameOf(target) + ' 을(를) 관리자로 정할까요? 모든 기록을 보고 계정과 권한을 바꿀 수 있게 됩니다.';
    if (!window.confirm(question + ' (본인은 다시 로그인해야 합니다)')) {
      return;
    }
    run(async () => {
      replaceUser(await changeAdmin(target.id, !target.admin));
      await refreshChanges(target);
    });
  }

  function handleResetPassword(target) {
    let question = nameOf(target) + ' 의 비밀번호를 초기화할까요? 예전 비밀번호와 지금 로그인은 바로 막힙니다.';
    if (target.username === user.username) {
      question = '내 비밀번호를 초기화할까요? 새 비밀번호를 적어 둔 뒤 다시 로그인해야 합니다.';
    }
    if (!window.confirm(question)) {
      return;
    }
    setIssuedPassword(null);
    run(async () => {
      setIssuedPassword(await resetPassword(target.id));
      if (target.username !== user.username) { // 내 것을 바꿨으면 지금 로그인이 이미 막혀서 더 부를 수 없음
        await refreshChanges(target);
      }
    });
  }

  // ───────── 변경 기록 ─────────

  async function loadFirstChanges(target) {
    const found = await getUserChanges(target.id, null, PAGE_SIZE);
    setSelectedUser(target);
    setGroupUser(null);
    setChanges(found);
    setHasMoreChanges(found.length === PAGE_SIZE);
  }

  /** [그룹]: 그 사람이 속할 그룹을 고르는 칸을 엽니다. */
  function showGroups(target) {
    setSelectedUser(null);
    setGroupUser(target);
  }

  /** 방금 바꾼 사람의 기록을 보고 있었으면 다시 불러옵니다. */
  async function refreshChanges(target) {
    if (selectedUser !== null && selectedUser.id === target.id) {
      await loadFirstChanges(target);
    }
  }

  async function loadMoreChanges() {
    const lastChange = changes[changes.length - 1];
    const found = await getUserChanges(selectedUser.id, lastChange.id, PAGE_SIZE);
    setChanges(changes.concat(found));
    setHasMoreChanges(found.length === PAGE_SIZE);
  }

  const shownUser = selectedUser || groupUser; // 오른쪽 칸에 보이는 사람 (표에서 색으로 표시)

  return (
    <>
      <form className="search-form" onSubmit={handleSearch}>
        <label>
          아이디 찾기 (이 글자부터 보여줌)
          <input value={fromUsername} placeholder="비우면 처음부터" onChange={(event) => setFromUsername(event.target.value)} />
        </label>
        <button type="submit" className="secondary-button" disabled={loading}>찾기</button>
        <button type="button" className="push-right" onClick={() => setShowNewUser(!showNewUser)}>
          {showNewUser ? '새 계정 닫기' : '새 계정'}
        </button>
      </form>

      {showNewUser && <NewUserForm loading={loading} onCreate={handleCreate} />}

      {errorMessage && <p className="error-message">{errorMessage}</p>}

      {issuedPassword && (
        <section className="issued-password">
          <p>
            <b>{nameOf(issuedPassword.user)}</b> 의 임시 비밀번호: <code>{issuedPassword.temporaryPassword}</code>
          </p>
          <p>지금만 볼 수 있습니다. 본인에게 전한 뒤 닫으세요. (잃어버리면 다시 초기화)</p>
          {issuedPassword.isNew && (
            <p>
              그룹에 넣기 전에는 아무 폴더도 쓸 수 없습니다.{' '}
              <button className="secondary-button" onClick={() => showGroups(issuedPassword.user)}>그룹 선택</button>
            </p>
          )}
          <button onClick={() => setIssuedPassword(null)}>닫기</button>
        </section>
      )}

      <section className="card">
        <UserTable users={users} myUsername={user.username} loading={loading}
                   selectedUserId={shownUser ? shownUser.id : null}
                   onDisable={handleDisable} onEnable={handleEnable} onChangeAdmin={handleChangeAdmin}
                   onResetPassword={handleResetPassword} onShowGroups={showGroups}
                   onShowChanges={(target) => run(() => loadFirstChanges(target))} />
        <footer className="bottom-bar">
          <span>{loading ? '불러오는 중...' : users.length + '명 표시'}</span>
          {hasMoreUsers && <button className="secondary-button" onClick={() => run(loadMoreUsers)} disabled={loading}>더 보기</button>}
        </footer>
      </section>

      {/* key: 다른 사람을 고르면 처음부터 다시 불러옴 */}
      {groupUser && <UserGroups key={groupUser.id} user={groupUser} onClose={() => setGroupUser(null)} />}

      {selectedUser && (
        <section className="side-panel">
          <div className="card-header">
            <h2>{nameOf(selectedUser)} 의 계정 변경 기록</h2>
            <button className="secondary-button" onClick={() => setSelectedUser(null)}>닫기</button>
          </div>
          <UserChangeTable changes={changes} />
          <footer className="bottom-bar">
            <span>{changes.length}건 표시</span>
            {hasMoreChanges && <button className="secondary-button" onClick={() => run(loadMoreChanges)} disabled={loading}>더 보기</button>}
          </footer>
        </section>
      )}
    </>
  );
}

/** "홍길동 (hong)" 처럼 */
function nameOf(user) {
  return user.displayName + ' (' + user.username + ')';
}
