// 사용자 표. 한 줄 = 계정 하나. 줄 끝의 단추를 누르면 그 사람(user)을 넣어 on... 함수를 부릅니다.
// 내 계정은 비활성화하거나 관리자에서 뺄 수 없어서 단추를 보여주지 않습니다. (진짜로 막는 곳은 서버)
import { formatDateTime } from '../format.js';

export default function UserTable({ users, myUsername, loading, selectedUserId,
                                    onDisable, onEnable, onChangeAdmin, onResetPassword, onShowChanges, onShowGroups }) {
  if (users.length === 0) {
    return <p className="center-message">보여줄 사용자가 없습니다.</p>;
  }

  return (
    <table className="record-table">
      <thead>
        <tr>
          <th>아이디</th>
          <th>이름</th>
          <th>구분</th>
          <th>상태</th>
          <th>만든 시각</th>
          <th>마지막 로그인</th>
          <th></th>
        </tr>
      </thead>
      <tbody>
        {users.map((user) => (
          <tr key={user.id} className={user.id === selectedUserId ? 'selected-row' : ''}>
            <td>{user.username}</td>
            <td>{user.displayName}</td>
            <td>{user.admin ? <span className="admin-badge">관리자</span> : '일반'}</td>
            <td>
              <span className={user.enabled ? 'user-status user-enabled' : 'user-status user-disabled'}>
                {user.enabled ? '사용 중' : '비활성'}
              </span>
            </td>
            <td>{formatDateTime(user.createdAt)}</td>
            <td>{user.lastLoginAt ? formatDateTime(user.lastLoginAt) : '없음'}</td>
            <td>
              <button className="link-button" disabled={loading} onClick={() => onShowGroups(user)}>그룹</button>
              {user.enabled && user.username !== myUsername && (
                <button className="link-button danger-text" disabled={loading} onClick={() => onDisable(user)}>비활성화</button>
              )}
              {!user.enabled && (
                <button className="link-button" disabled={loading} onClick={() => onEnable(user)}>다시 활성화</button>
              )}
              {user.username !== myUsername && (
                <button className="link-button" disabled={loading} onClick={() => onChangeAdmin(user)}>
                  {user.admin ? '관리자에서 빼기' : '관리자로 정하기'}
                </button>
              )}
              <button className="link-button" disabled={loading} onClick={() => onResetPassword(user)}>비밀번호 초기화</button>
              <button className="link-button" disabled={loading} onClick={() => onShowChanges(user)}>변경 기록</button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
