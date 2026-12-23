// 고른 그룹의 사람 표. [사용자 선택]을 누르면 넣을 사람을 고르는 칸이 오른쪽에 열립니다. (UserPicker.jsx)
import { useState } from 'react';
import UserPicker from './UserPicker.jsx';

export default function GroupMembers({ groupName, members, loading, hasMore, onLoadMore, onAdd, onRemove }) {
  const [picking, setPicking] = useState(false); // 사용자를 고르는 칸을 열었는지

  return (
    <section>
      <div className="inline-form">
        <button onClick={() => setPicking(true)}>사용자 선택</button>
      </div>
      {picking && (
        <UserPicker groupName={groupName} members={members} saving={loading} onAdd={onAdd}
                    onClose={() => setPicking(false)} />
      )}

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
