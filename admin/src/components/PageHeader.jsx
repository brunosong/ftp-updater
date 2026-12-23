// 화면 윗줄: 지금 화면의 제목과 설명, 로그인한 사람, [로그아웃]
export default function PageHeader({ menuItem, user, onLogout }) {
  return (
    <header className="page-header">
      <div>
        <h1>{menuItem.label}</h1>
        <p>{menuItem.description}</p>
      </div>
      <div className="page-header-user">
        <span>
          <b>{user.displayName}</b>
          <small>{user.username}</small>
        </span>
        <button className="secondary-button" onClick={onLogout}>로그아웃</button>
      </div>
    </header>
  );
}
