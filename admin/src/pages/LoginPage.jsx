// 로그인 화면. 관리자 계정만 들어올 수 있습니다.
// 로그인에 성공하면 onLoggedIn(사용자 정보)을 불러서 App.jsx 가 대시보드로 바꿉니다.
import { useState } from 'react';
import { login } from '../api.js';

export default function LoginPage({ onLoggedIn }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [errorMessage, setErrorMessage] = useState('');
  const [loggingIn, setLoggingIn] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault(); // 브라우저가 페이지를 새로 불러오지 않게
    setErrorMessage('');
    setLoggingIn(true);
    try {
      const user = await login(username, password);
      onLoggedIn(user);
    } catch (error) {
      setErrorMessage(error.message);
    }
    setLoggingIn(false);
  }

  return (
    <div className="login-page">
      <form className="login-box" onSubmit={handleSubmit}>
        <h1>FTP Updater 관리자</h1>
        <p className="help-text">관리자 계정으로 로그인하세요.</p>

        <label>
          아이디
          <input value={username} onChange={(event) => setUsername(event.target.value)} autoFocus />
        </label>

        <label>
          비밀번호
          <input type="password" value={password} onChange={(event) => setPassword(event.target.value)} />
        </label>

        {errorMessage && <p className="error-message">{errorMessage}</p>}

        <button type="submit" disabled={loggingIn}>
          {loggingIn ? '로그인 중...' : '로그인'}
        </button>
      </form>
    </div>
  );
}
