// 전체 화면의 시작. 지금 어떤 화면을 보여줄지만 정합니다.
//
//   로그인 안 했음  → LoginPage        (pages/LoginPage.jsx)
//   로그인 했음     → RecordsPage      (pages/RecordsPage.jsx)       맨 위의 [기록]
//                     StorageScanPage  (pages/StorageScanPage.jsx)   맨 위의 [저장소 점검]
//                     UsersPage        (pages/UsersPage.jsx)         맨 위의 [사용자]
//                     PermissionsPage  (pages/PermissionsPage.jsx)   맨 위의 [권한]
//
// 화면이 넷뿐이라 화면 이동 라이브러리(router) 없이 "지금 화면 이름"(page) 하나로 바꿉니다.
// 새로고침해도 로그인이 풀리지 않게, 처음 열 때 저장해 둔 로그인이 아직 쓸 만한지 서버에 물어봅니다.
import { useEffect, useState } from 'react';
import { getMe, hasSavedLogin, logout } from './api.js';
import LoginPage from './pages/LoginPage.jsx';
import PermissionsPage from './pages/PermissionsPage.jsx';
import RecordsPage from './pages/RecordsPage.jsx';
import StorageScanPage from './pages/StorageScanPage.jsx';
import UsersPage from './pages/UsersPage.jsx';

export default function App() {
  // 로그인한 사람 정보. null 이면 로그인 전
  const [user, setUser] = useState(null);

  // 지금 보여줄 화면: 'records'(기록) 또는 'storage-scans'(저장소 점검), 'users'(사용자), 'permissions'(권한)
  const [page, setPage] = useState('records');

  // 처음 열 때 저장된 로그인을 확인하는 중인지
  const [checking, setChecking] = useState(true);

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    checkSavedLogin();
  }, []);

  async function checkSavedLogin() {
    if (hasSavedLogin()) {
      try {
        const me = await getMe();
        setUser(me);
      } catch {
        logout(); // 만료됐거나 관리자가 아님 → 다시 로그인
      }
    }
    setChecking(false);
  }

  function handleLogout() {
    logout();
    setUser(null);
  }

  if (checking) {
    return <p className="center-message">확인 중...</p>;
  }

  if (user === null) {
    return <LoginPage onLoggedIn={setUser} />;
  }

  if (page === 'storage-scans') {
    return <StorageScanPage user={user} onLogout={handleLogout} onNavigate={setPage} />;
  }
  if (page === 'users') {
    return <UsersPage user={user} onLogout={handleLogout} onNavigate={setPage} />;
  }
  if (page === 'permissions') {
    return <PermissionsPage user={user} onLogout={handleLogout} onNavigate={setPage} />;
  }
  return <RecordsPage user={user} onLogout={handleLogout} onNavigate={setPage} />;
}
