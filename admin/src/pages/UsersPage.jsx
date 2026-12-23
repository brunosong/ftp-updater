// 사용자 목록 화면: 이 프로그램에 로그인할 수 있는 사람(계정). 아이디를 누르면 상세 화면(pages/UserDetailPage.jsx)으로 갑니다.
//   위쪽  : 임시 비밀번호 알림 (계정을 만든 직후 한 번만)      (components/IssuedPassword.jsx)
//   표    : 아이디 찾기, [사용자 생성]                         (components/NewUserPanel.jsx)
// 비활성화, 비밀번호 초기화, 관리자 정하기, 그룹에 넣기는 상세 화면에서 합니다.
import { useEffect, useState } from 'react';
import { createUser, getUsers } from '../api.js';
import { formatDateTime } from '../format.js';
import { findMenuItem } from '../menu.js';
import { useServerWork } from '../useServerWork.js';
import IssuedPassword from '../components/IssuedPassword.jsx';
import NewUserPanel from '../components/NewUserPanel.jsx';
import PageHeader from '../components/PageHeader.jsx';
import Panel, { countOf } from '../components/Panel.jsx';
import UserStatus from '../components/UserStatus.jsx';

const PAGE_SIZE = 100;

export default function UsersPage() {
  const [users, setUsers] = useState([]);
  const [hasMore, setHasMore] = useState(false);
  const [fromUsername, setFromUsername] = useState('');       // 아이디 찾기 칸
  const [creating, setCreating] = useState(false);            // 만드는 칸을 열었는지
  const [issuedPassword, setIssuedPassword] = useState(null); // 방금 만든 임시 비밀번호 { user, temporaryPassword }
  const { loading, errorMessage, run } = useServerWork();

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    run(loadFirst);
  }, []);

  async function loadFirst() {
    const found = await getUsers(fromUsername.trim(), null, PAGE_SIZE);
    setUsers(found);
    setHasMore(found.length === PAGE_SIZE);
  }

  /** [더 보기]: 지금 표의 마지막 사람 다음부터 불러와 아래에 붙입니다. */
  async function loadMore() {
    const found = await getUsers('', users[users.length - 1].username, PAGE_SIZE);
    setUsers(users.concat(found));
    setHasMore(found.length === PAGE_SIZE);
  }

  function handleSearch(event) {
    event.preventDefault(); // 페이지가 새로고침되지 않게
    run(loadFirst);
  }

  function handleCreate(username, displayName, admin) {
    run(async () => {
      setIssuedPassword(await createUser(username, displayName, admin));
      setCreating(false);
      await loadFirst();
    });
  }

  return (
    <>
      <PageHeader menuItem={findMenuItem('users')} />
      {errorMessage && !creating && <p className="error-message">{errorMessage}</p>}

      {issuedPassword && (
        <IssuedPassword issued={issuedPassword} onClose={() => setIssuedPassword(null)}>
          <p>
            그룹에 넣기 전에는 아무 폴더도 쓸 수 없습니다. 비밀번호를 적어 둔 뒤{' '}
            <a href={'#users/' + issuedPassword.user.username}>그룹에 넣기</a>로 가세요.
          </p>
        </IssuedPassword>
      )}

      <Panel title="사용자" countText={countOf(users, hasMore)} description="계정은 삭제하지 않고 비활성화합니다. 파일 기록의 &quot;누가&quot;를 계속 알 수 있어야 하기 때문입니다."
             actions={<>
               <button className="secondary-button" disabled={loading} onClick={() => run(loadFirst)}>새로고침</button>
               <button onClick={() => setCreating(true)}>사용자 생성</button>
             </>}>
        <form className="inline-form" onSubmit={handleSearch}>
          <input value={fromUsername} placeholder="아이디 (이 글자부터)" onChange={(event) => setFromUsername(event.target.value)} />
          <button type="submit" className="secondary-button" disabled={loading}>찾기</button>
        </form>

        {users.length === 0 && <p className="center-message">{loading ? '불러오는 중...' : '보여줄 사용자가 없습니다.'}</p>}
        {users.length > 0 && (
          <table className="record-table">
            <thead>
              <tr>
                <th>아이디</th>
                <th>이름</th>
                <th>구분</th>
                <th>상태</th>
                <th>마지막 로그인</th>
                <th>만든 시각</th>
              </tr>
            </thead>
            <tbody>
              {users.map((user) => (
                <tr key={user.id}>
                  <td><a href={'#users/' + user.username}>{user.username}</a></td>
                  <td>{user.displayName}</td>
                  <td>{user.admin ? <span className="admin-badge">관리자</span> : '일반'}</td>
                  <td><UserStatus enabled={user.enabled} /></td>
                  <td>{user.lastLoginAt ? formatDateTime(user.lastLoginAt) : '없음'}</td>
                  <td>{formatDateTime(user.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
        {hasMore && <button className="secondary-button more-button" disabled={loading} onClick={() => run(loadMore)}>더 보기</button>}
      </Panel>

      {creating && (
        <NewUserPanel saving={loading} errorMessage={errorMessage} onCreate={handleCreate} onClose={() => setCreating(false)} />
      )}
    </>
  );
}
