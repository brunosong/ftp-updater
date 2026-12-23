// 그룹에 넣을 사용자를 고르는 칸. 오른쪽에 열립니다. (사용자 그룹 화면의 [사용자 선택])
//   members : 지금 그룹에 있는 사람들. 이 사람들은 [넣기] 대신 "들어 있음"으로 보여줍니다.
//   [넣기]를 누르면 onAdd(아이디)를 부릅니다. 바로 저장되고, 이어서 여러 명을 넣을 수 있습니다.
import { useEffect, useState } from 'react';
import { getUsers } from '../api.js';

const PAGE_SIZE = 100;

export default function UserPicker({ groupName, members, saving, onAdd, onClose }) {
  const [fromUsername, setFromUsername] = useState(''); // 아이디 찾기 칸
  const [users, setUsers] = useState([]);
  const [hasMore, setHasMore] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  // 칸이 처음 열릴 때 한 번 실행
  useEffect(() => {
    load([]);
  }, []);

  /** 지금까지 불러온 것(loaded)의 마지막 사람 다음부터 불러와 아래에 붙입니다. 비어 있으면 찾기 칸의 아이디부터 */
  async function load(loaded) {
    setLoading(true);
    setErrorMessage('');
    try {
      let found;
      if (loaded.length === 0) {
        found = await getUsers(fromUsername.trim(), null, PAGE_SIZE);
      } else {
        found = await getUsers('', loaded[loaded.length - 1].username, PAGE_SIZE);
      }
      setUsers(loaded.concat(found));
      setHasMore(found.length === PAGE_SIZE);
    } catch (error) {
      setErrorMessage(error.message);
    } finally {
      setLoading(false);
    }
  }

  function handleSearch(event) {
    event.preventDefault(); // 페이지가 새로고침되지 않게
    load([]);
  }

  function isMember(user) {
    return members.some((member) => member.username === user.username);
  }

  return (
    <section className="side-panel">
      <div className="card-header">
        <h2>{groupName} 에 넣을 사용자</h2>
        <button className="secondary-button" onClick={onClose}>닫기</button>
      </div>

      <form className="inline-form" onSubmit={handleSearch}>
        <input value={fromUsername} placeholder="아이디 (이 글자부터)" autoFocus
               onChange={(event) => setFromUsername(event.target.value)} />
        <button type="submit" className="secondary-button" disabled={loading}>찾기</button>
      </form>

      {errorMessage && <p className="error-message">{errorMessage}</p>}
      {users.length === 0 && !loading && <p className="center-message">보여줄 사용자가 없습니다.</p>}
      {users.length > 0 && (
        <table className="record-table">
          <thead>
            <tr>
              <th>아이디</th>
              <th>이름</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {users.map((user) => (
              <tr key={user.id}>
                <td>{user.username}</td>
                <td>{user.displayName}{!user.enabled && <span className="sub-text"> (비활성)</span>}</td>
                <td>
                  {isMember(user)
                    ? <span className="sub-text">들어 있음</span>
                    : <button className="link-button" disabled={saving} onClick={() => onAdd(user.username)}>넣기</button>}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      <footer className="bottom-bar">
        <span>{loading ? '불러오는 중...' : users.length + '명 표시'}</span>
        {hasMore && <button className="secondary-button" onClick={() => load(users)} disabled={loading}>더 보기</button>}
      </footer>
    </section>
  );
}
