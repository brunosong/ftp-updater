// 맨 위의 어두운 막대: 프로그램 이름, 로그인한 사람, [로그아웃]
export default function TopBar({ user, onLogout }) {
  return (
    <header className="top-bar">
      <a className="top-bar-brand" href="#home">FTP Updater <span>관리자 콘솔</span></a>
      <div className="top-bar-user">
        <span>{user.displayName} ({user.username})</span>
        <button onClick={onLogout}>로그아웃</button>
      </div>
    </header>
  );
}
