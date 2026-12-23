// 새 계정 칸: 아이디, 이름, 관리자인지. [추가]를 누르면 onCreate(아이디, 이름, 관리자인지)를 부릅니다.
// 비밀번호 칸은 없습니다. 서버가 임시 비밀번호를 만들어서 한 번 보여줍니다.
import { useState } from 'react';

export default function NewUserForm({ loading, onCreate }) {
  const [username, setUsername] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [admin, setAdmin] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault(); // 페이지가 새로고침되지 않게
    const created = await onCreate(username.trim(), displayName.trim(), admin);
    if (created) {
      setUsername('');
      setDisplayName('');
      setAdmin(false);
    }
  }

  return (
    <form className="search-form new-user-form" onSubmit={handleSubmit}>
      <label>
        새 계정 아이디 (영어 소문자·숫자)
        <input value={username} placeholder="예: hong" onChange={(event) => setUsername(event.target.value)} />
      </label>
      <label>
        이름
        <input value={displayName} placeholder="예: 홍길동" onChange={(event) => setDisplayName(event.target.value)} />
      </label>
      <label className="check-label">
        <input type="checkbox" checked={admin} onChange={(event) => setAdmin(event.target.checked)} />
        관리자
      </label>
      <button type="submit" disabled={loading}>추가</button>
    </form>
  );
}
