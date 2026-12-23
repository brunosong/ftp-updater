// 한 사람이 속할 그룹을 고르는 칸. 오른쪽에 열립니다. (사용자 화면의 [그룹])
// 체크하면 그룹에 넣고, 끄면 뺍니다. 바로 저장됩니다.
import { useEffect, useState } from 'react';
import { addGroupMember, getGroups, getGroupsOfUser, removeGroupMember } from '../api.js';

const PAGE_SIZE = 100;
const USER_GROUPS_SIZE = 200; // 한 사람이 속한 그룹은 많아야 수십 개라 한 번에 불러옵니다

export default function UserGroups({ user, onClose }) {
  const [groups, setGroups] = useState([]);              // 고를 수 있는 그룹들
  const [hasMore, setHasMore] = useState(false);
  const [joinedGroupIds, setJoinedGroupIds] = useState([]); // 이 사람이 속한 그룹의 번호들
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState('');

  // 칸이 처음 열릴 때 한 번 실행
  useEffect(() => {
    run(async () => {
      await loadJoinedGroups();
      await loadGroups([]);
    });
  }, []);

  /** 서버를 부르는 일(work)을 합니다. 하는 동안 체크를 막고, 실패하면 오류를 보여줍니다. */
  async function run(work) {
    setLoading(true);
    setErrorMessage('');
    try {
      await work();
    } catch (error) {
      setErrorMessage(error.message);
    } finally {
      setLoading(false);
    }
  }

  async function loadJoinedGroups() {
    const joined = await getGroupsOfUser(user.username, USER_GROUPS_SIZE);
    setJoinedGroupIds(joined.map((group) => group.id));
  }

  /** 지금까지 불러온 것(loaded)의 마지막 그룹 다음부터 불러와 아래에 붙입니다. 비어 있으면 처음부터 */
  async function loadGroups(loaded) {
    const afterName = loaded.length === 0 ? null : loaded[loaded.length - 1].name;
    const found = await getGroups(afterName, PAGE_SIZE);
    setGroups(loaded.concat(found));
    setHasMore(found.length === PAGE_SIZE);
  }

  function handleChange(group, checked) {
    if (!checked && !window.confirm(user.username + ' 을(를) 그룹 "' + group.name + '" 에서 뺄까요? 이 그룹에 준 폴더를 바로 쓸 수 없게 됩니다.')) {
      return;
    }
    run(async () => {
      if (checked) {
        await addGroupMember(group.id, user.username);
      } else {
        await removeGroupMember(group.id, user.username);
      }
      await loadJoinedGroups();
    });
  }

  return (
    <section className="side-panel">
      <div className="card-header">
        <h2>{user.displayName} ({user.username}) 의 그룹</h2>
        <button className="secondary-button" onClick={onClose}>닫기</button>
      </div>
      <p className="help-text">체크하면 바로 저장됩니다. 그룹에 준 폴더와 접속을 쓸 수 있게 됩니다.</p>

      {errorMessage && <p className="error-message">{errorMessage}</p>}
      {groups.length === 0 && !loading && (
        <p className="center-message">그룹이 없습니다. <a href="#groups">사용자 그룹</a>에서 먼저 만드세요.</p>
      )}
      <div className="check-list">
        {groups.map((group) => (
          <label key={group.id}>
            <input type="checkbox" checked={joinedGroupIds.includes(group.id)} disabled={loading}
                   onChange={(event) => handleChange(group, event.target.checked)} />
            {group.name}
          </label>
        ))}
      </div>
      <footer className="bottom-bar">
        <span>{loading ? '저장하거나 불러오는 중...' : '그룹 ' + joinedGroupIds.length + '개에 속함'}</span>
        {hasMore && <button className="secondary-button" onClick={() => run(() => loadGroups(groups))} disabled={loading}>더 보기</button>}
      </footer>
    </section>
  );
}
