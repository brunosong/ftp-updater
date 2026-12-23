// 모든 화면 맨 위의 줄: 제목, 화면 바꾸기 단추([기록] [저장소 점검] [사용자] [권한]), 로그인한 사람, [로그아웃]
//
// 화면 바꾸기는 App.jsx 가 합니다. 여기서는 누른 단추의 이름('records', 'storage-scans', 'users', 'permissions')만 알려줍니다.
export default function TopBar({ title, currentPage, onNavigate, user, onLogout }) {
  return (
    <header className="top-bar">
      <div className="top-bar-left">
        <h1>FTP Updater 관리자 · {title}</h1>
        <nav className="page-menu">
          <button className={currentPage === 'records' ? 'menu-button current' : 'menu-button'}
                  onClick={() => onNavigate('records')}>기록</button>
          <button className={currentPage === 'storage-scans' ? 'menu-button current' : 'menu-button'}
                  onClick={() => onNavigate('storage-scans')}>저장소 점검</button>
          <button className={currentPage === 'users' ? 'menu-button current' : 'menu-button'}
                  onClick={() => onNavigate('users')}>사용자</button>
          <button className={currentPage === 'permissions' ? 'menu-button current' : 'menu-button'}
                  onClick={() => onNavigate('permissions')}>권한</button>
        </nav>
      </div>
      <div>
        {user.displayName} ({user.username})
        <button className="link-button" onClick={onLogout}>로그아웃</button>
      </div>
    </header>
  );
}
