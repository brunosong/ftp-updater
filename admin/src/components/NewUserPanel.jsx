// 새 사용자 칸: 아이디, 이름, 관리자인지. 오른쪽에 열립니다. [사용자 생성]을 누르면 onCreate(아이디, 이름, 관리자인지)를 부릅니다.
// 비밀번호 칸은 없습니다. 서버가 임시 비밀번호를 만들어서 한 번 보여줍니다.
import { useState } from 'react';

export default function NewUserPanel({ saving, errorMessage, onCreate, onClose }) {
  const [username, setUsername] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [admin, setAdmin] = useState(false);

  function handleSubmit(event) {
    event.preventDefault(); // 페이지가 새로고침되지 않게
    onCreate(username.trim(), displayName.trim(), admin);
  }

  return (
    <section className="side-panel">
      <div className="card-header">
        <h2>사용자 생성</h2>
        <button className="secondary-button" onClick={onClose}>닫기</button>
      </div>
      {errorMessage && <p className="error-message">{errorMessage}</p>}
      <form className="panel-form" onSubmit={handleSubmit}>
        <label className="field">
          아이디 (영어 소문자·숫자)
          <input value={username} placeholder="예: hong" autoFocus onChange={(event) => setUsername(event.target.value)} />
        </label>
        <label className="field">
          이름
          <input value={displayName} placeholder="예: 홍길동" onChange={(event) => setDisplayName(event.target.value)} />
        </label>
        <div className="check-list">
          <label>
            <input type="checkbox" checked={admin} onChange={(event) => setAdmin(event.target.checked)} />
            관리자 (이 콘솔을 쓸 수 있음)
          </label>
        </div>
        <p className="help-text">임시 비밀번호는 만든 뒤 한 번만 보여줍니다.</p>
        <button type="submit" disabled={saving}>사용자 생성</button>
      </form>
    </section>
  );
}
