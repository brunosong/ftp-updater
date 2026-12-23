// 고른 그룹의 사람 표와, 사람을 넣는 칸. 사람은 아이디로 넣습니다. (아이디는 [사용자] 화면에서 찾기)
import { useState } from 'react';

export default function GroupMembers({ members, loading, hasMore, onLoadMore, onAdd, onRemove }) {
  const [username, setUsername] = useState('');

  async function handleSubmit(event) {
    event.preventDefault(); // 페이지가 새로고침되지 않게
    const added = await onAdd(username.trim());
    if (added) {
      setUsername('');
    }
  }

  return (
    <section>
      <form className="inline-form" onSubmit={handleSubmit}>
        <input value={username} placeholder="아이디" onChange={(event) => setUsername(event.target.value)} />
        <button type="submit" disabled={loading}>사람 넣기</button>
      </form>

      {members.length === 0 && <p className="center-message">아직 사람이 없습니다.</p>}
      {members.length > 0 && (
        <table className="record-table">
          <thead>
            <tr>
              <th>아이디</th>
              <th>이름</th>
              <th>상태</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {members.map((member) => (
              <tr key={member.username}>
                <td>{member.username}</td>
                <td>{member.displayName}</td>
                <td>
                  <span className={member.enabled ? 'user-status user-enabled' : 'user-status user-disabled'}>
                    {member.enabled ? '사용 중' : '비활성 (로그인 못 함)'}
                  </span>
                </td>
                <td>
                  <button className="link-button" disabled={loading} onClick={() => onRemove(member.username)}>빼기</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {hasMore && <button className="secondary-button" onClick={onLoadMore} disabled={loading}>더 보기</button>}
    </section>
  );
}
