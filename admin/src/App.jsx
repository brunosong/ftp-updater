// 전체 화면의 시작. 지금 어떤 화면을 보여줄지만 정합니다.
//
//   로그인 안 했음 → LoginPage (pages/LoginPage.jsx)
//   로그인 했음    → 위쪽 막대(components/TopBar.jsx) + 왼쪽 메뉴(components/SideMenu.jsx) + 고른 화면(pages/)
//
// 메뉴에 무엇이 있는지는 menu.js 에 있습니다.
// 화면은 주소 끝으로 정합니다. 그래서 새로고침해도 보던 화면이 그대로 열리고, 브라우저의 [뒤로]도 됩니다.
//   #groups    → 사용자 그룹 목록
//   #groups/3  → 3번 그룹의 상세
// 새로고침해도 로그인이 풀리지 않게, 처음 열 때 저장해 둔 로그인이 아직 쓸 만한지 서버에 물어봅니다.
import { useEffect, useState } from 'react';
import { getMe, hasSavedLogin, logout } from './api.js';
import { findMenuItem } from './menu.js';
import SideMenu from './components/SideMenu.jsx';
import TopBar from './components/TopBar.jsx';
import EventTargetDetailPage from './pages/EventTargetDetailPage.jsx';
import EventTargetsPage from './pages/EventTargetsPage.jsx';
import GroupDetailPage from './pages/GroupDetailPage.jsx';
import GroupsPage from './pages/GroupsPage.jsx';
import HomePage from './pages/HomePage.jsx';
import LoginPage from './pages/LoginPage.jsx';
import PermissionDetailPage from './pages/PermissionDetailPage.jsx';
import PermissionsPage from './pages/PermissionsPage.jsx';
import RecordsPage from './pages/RecordsPage.jsx';
import StorageScanPage from './pages/StorageScanPage.jsx';
import UserDetailPage from './pages/UserDetailPage.jsx';
import UsersPage from './pages/UsersPage.jsx';

export default function App() {
  // 로그인한 사람 정보. null 이면 로그인 전
  const [user, setUser] = useState(null);

  // 지금 주소가 가리키는 곳 { menuId, detailId }
  const [place, setPlace] = useState(readPlaceFromAddress());

  // 처음 열 때 저장된 로그인을 확인하는 중인지
  const [checking, setChecking] = useState(true);

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    checkSavedLogin();
  }, []);

  // 메뉴나 이름을 누르거나 [뒤로]를 눌러 주소가 바뀌면 화면도 바꿉니다.
  useEffect(() => {
    const changePage = () => {
      setPlace(readPlaceFromAddress());
      window.scrollTo(0, 0);
    };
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
  }

  /** 주소에 맞는 화면. key: 다른 것의 상세로 가면 처음부터 다시 불러옴 */
  function showPage() {
    const { menuId, detailId } = place;
    if (menuId === 'records') {
      return <RecordsPage />;
    }
    if (menuId === 'users') {
      return detailId ? <UserDetailPage key={detailId} username={detailId} myUsername={user.username} /> : <UsersPage />;
    }
    if (menuId === 'groups') {
      return detailId ? <GroupDetailPage key={detailId} groupId={Number(detailId)} /> : <GroupsPage />;
    }
    if (menuId === 'permissions') {
      return detailId ? <PermissionDetailPage key={detailId} permissionId={Number(detailId)} /> : <PermissionsPage />;
    }
    if (menuId === 'event-targets') {
      return detailId ? <EventTargetDetailPage key={detailId} targetId={Number(detailId)} /> : <EventTargetsPage />;
    }
    if (menuId === 'storage-scans') {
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
    <>
      <TopBar user={user} onLogout={handleLogout} />
      <div className="app-layout">
        <SideMenu currentId={place.menuId} />
        <main className="page-content">{showPage()}</main>
      </div>
    </>
  );
}

/** 주소 끝의 '#groups/3' 을 { menuId: 'groups', detailId: '3' } 으로. 목록이면 detailId 는 없음(undefined) */
function readPlaceFromAddress() {
  const parts = window.location.hash.replace('#', '').split('/');
  return { menuId: findMenuItem(parts[0]).id, detailId: parts[1] };
}
