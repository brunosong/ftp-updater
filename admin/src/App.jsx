// 전체 화면의 시작. 지금 어떤 화면을 보여줄지만 정합니다.
//
//   로그인 안 했음 → LoginPage (pages/LoginPage.jsx)
//   로그인 했음    → 왼쪽 메뉴(components/SideMenu.jsx) + 윗줄(components/PageHeader.jsx) + 고른 화면(pages/)
//
// 메뉴에 무엇이 있는지는 menu.js 에 있습니다.
// 화면 이름은 주소 끝에 붙습니다. (예: /#users) 그래서 새로고침해도 보던 화면이 그대로 열리고, 브라우저의 [뒤로]도 됩니다.
// 새로고침해도 로그인이 풀리지 않게, 처음 열 때 저장해 둔 로그인이 아직 쓸 만한지 서버에 물어봅니다.
import { useEffect, useState } from 'react';
import { getMe, hasSavedLogin, logout } from './api.js';
import { findMenuItem } from './menu.js';
import PageHeader from './components/PageHeader.jsx';
import SideMenu from './components/SideMenu.jsx';
import GroupsPage from './pages/GroupsPage.jsx';
import HomePage from './pages/HomePage.jsx';
import LoginPage from './pages/LoginPage.jsx';
import PermissionsPage from './pages/PermissionsPage.jsx';
import RecordsPage from './pages/RecordsPage.jsx';
import StorageScanPage from './pages/StorageScanPage.jsx';
import UsersPage from './pages/UsersPage.jsx';

export default function App() {
  // 로그인한 사람 정보. null 이면 로그인 전
  const [user, setUser] = useState(null);

  // 지금 고른 메뉴 (menu.js 의 한 줄)
  const [menuItem, setMenuItem] = useState(readMenuItemFromAddress());

  // 사용자 그룹 화면에서 고른 그룹과 폴더 권한 화면에서 고른 권한. null 이면 고르지 않음
  // 두 화면이 서로의 것을 골라서 열 수 있고, 다른 화면에 갔다 와도 그대로이게 여기서 기억합니다.
  const [selectedGroup, setSelectedGroup] = useState(null);
  const [selectedPermission, setSelectedPermission] = useState(null);

  // 처음 열 때 저장된 로그인을 확인하는 중인지
  const [checking, setChecking] = useState(true);

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    checkSavedLogin();
  }, []);

  // 메뉴를 누르거나 [뒤로]를 눌러 주소가 바뀌면 화면도 바꿉니다.
  useEffect(() => {
    const changePage = () => setMenuItem(readMenuItemFromAddress());
    window.addEventListener('hashchange', changePage);
    return () => window.removeEventListener('hashchange', changePage);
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
    setSelectedGroup(null);
    setSelectedPermission(null);
  }

  /** 고른 메뉴에 맞는 화면 */
  function showPage() {
    if (menuItem.id === 'records') {
      return <RecordsPage />;
    }
    if (menuItem.id === 'users') {
      return <UsersPage user={user} />;
    }
    if (menuItem.id === 'groups') {
      return <GroupsPage selectedGroup={selectedGroup} onSelectGroup={setSelectedGroup} onSelectPermission={setSelectedPermission} />;
    }
    if (menuItem.id === 'permissions') {
      return <PermissionsPage selectedPermission={selectedPermission} onSelectPermission={setSelectedPermission}
                              onSelectGroup={setSelectedGroup} />;
    }
    if (menuItem.id === 'storage-scans') {
      return <StorageScanPage />;
    }
    return <HomePage />;
  }

  if (checking) {
    return <p className="center-message">확인 중...</p>;
  }

  if (user === null) {
    return <LoginPage onLoggedIn={setUser} />;
  }

  return (
    <div className="app-layout">
      <SideMenu currentId={menuItem.id} />
      <div className="app-main">
        <PageHeader menuItem={menuItem} user={user} onLogout={handleLogout} />
        <main className="page-content">{showPage()}</main>
      </div>
    </div>
  );
}

/** 주소 끝의 이름(#users)으로 메뉴를 찾습니다. */
function readMenuItemFromAddress() {
  return findMenuItem(window.location.hash.replace('#', ''));
}
