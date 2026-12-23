// 왼쪽 메뉴. 무엇이 나오는지는 menu.js 에 있습니다. 누르면 주소 끝(#users)이 바뀌고, App.jsx 가 화면을 바꿉니다.
import { MENU_GROUPS } from '../menu.js';
import Icon from './Icon.jsx';

export default function SideMenu({ currentId }) {
  return (
    <aside className="side-menu">
      <a className="side-menu-brand" href="#home">
        FTP Updater
        <span>관리자</span>
      </a>
      <nav aria-label="메뉴">
        {MENU_GROUPS.map((group) => (
          <section key={group.title} className="side-menu-group">
            <h2>{group.title}</h2>
            {group.items.map((item) => (
              <a key={item.id} href={'#' + item.id}
                 className={item.id === currentId ? 'side-menu-item current' : 'side-menu-item'}
                 aria-current={item.id === currentId ? 'page' : undefined}>
                <Icon name={item.icon} />
                {item.label}
              </a>
            ))}
          </section>
        ))}
      </nav>
    </aside>
  );
}
