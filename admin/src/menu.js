// 왼쪽 메뉴에 무엇이 나오는지 정하는 곳.
//
// 메뉴를 하나 더하려면: 여기에 한 줄 더하고, App.jsx 의 showPage 에서 그 화면을 보여주면 됩니다.
//   id          : 주소 끝에 붙는 이름 (예: http://localhost:18091/#users)
//   label       : 메뉴와 화면 제목에 나오는 글자
//   icon        : 그림 이름 (components/Icon.jsx)
//   description : 화면 제목 아래의 설명
export const MENU_GROUPS = [
  {
    title: '현황',
    items: [
      { id: 'home', label: '대시보드', icon: 'home', description: '오늘 무슨 일이 있었는지 모아서 봅니다.' },
    ],
  },
  {
    title: '기록',
    items: [
      { id: 'records', label: '파일 기록', icon: 'file', description: '누가 언제 어떤 파일을 올리고, 받고, 옮기고, 지웠는지 찾습니다.' },
    ],
  },
  {
    title: '관리',
    items: [
      { id: 'users', label: '사용자', icon: 'users', description: '로그인할 수 있는 계정을 만들고, 막고, 관리자를 정합니다.' },
      { id: 'groups', label: '사용자 그룹', icon: 'group', description: '팀처럼 사람들을 묶고, 그 그룹이 가질 폴더 권한을 고릅니다.' },
      { id: 'permissions', label: '폴더 권한', icon: 'lock', description: '어느 폴더에서 무엇을 할 수 있는지 권한으로 만들어 둡니다. 그룹이 골라서 가집니다.' },
      { id: 'event-targets', label: '이벤트 알림', icon: 'bell', description: '파일이 바뀌면 다른 시스템의 API 를 부릅니다. 어디로 어떻게 알릴지 정합니다.' },
      { id: 'storage-scans', label: '저장소 점검', icon: 'storage', description: '저장소에 실제로 있는 파일과 파일 목록이 맞는지 확인합니다.' },
    ],
  },
];

/** 이름(id)으로 메뉴 찾기. 없는 이름이면 맨 첫 메뉴(대시보드) */
export function findMenuItem(id) {
  for (const group of MENU_GROUPS) {
    for (const item of group.items) {
      if (item.id === id) {
        return item;
      }
    }
  }
  return MENU_GROUPS[0].items[0];
}
