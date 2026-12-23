// 화면 맨 위: 지금 위치(예: 사용자 그룹 > 영상팀), 제목, 설명, 오른쪽에 단추들.
//   menuItem : menu.js 의 한 줄
//   name     : 상세 화면이면 고른 것의 이름. 목록 화면이면 넣지 않음
//   children : 제목 오른쪽의 단추들
export default function PageHeader({ menuItem, name, children }) {
  return (
    <header className="page-header">
      <nav className="breadcrumb" aria-label="지금 위치">
        <a href="#home">FTP Updater</a>
        <span>&gt;</span>
        {name ? <a href={'#' + menuItem.id}>{menuItem.label}</a> : <b>{menuItem.label}</b>}
        {name && <span>&gt;</span>}
        {name && <b>{name}</b>}
      </nav>
      <div className="page-header-title">
        <h1>{name || menuItem.label}</h1>
        <div className="actions">{children}</div>
      </div>
      {!name && <p>{menuItem.description}</p>}
    </header>
  );
}
