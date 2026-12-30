# FTP Updater 관리자 페이지

누가 · 언제 · 어떤 파일을 올리고 / 내려받고 / 지웠는지 검색해서 보고, 저장소와 파일 목록이 맞는지 점검하고, 계정과 폴더 권한, 이벤트를 보낼 곳을 관리하는 웹 페이지입니다. (관리자 계정만)
React 로 만들었고, React 를 몰라도 찾아갈 수 있게 아주 단순하게 나눴습니다.

## 실행

```bash
# 처음 한 번: 라이브러리 받기 (Node.js 가 있어야 합니다)
npm install

# 개발 서버 → http://localhost:18091
#   API 서버(http://localhost:18090)가 먼저 켜져 있어야 합니다. [사용자]·[사용자 그룹]·[폴더 권한]·[이벤트 알림] 화면은 관리자 서버(http://localhost:18092)도 필요합니다.
npm run dev

# 배포용 파일 만들기 → dist/ 폴더 (아무 웹 서버에 올리면 됨)
npm run build
```

## "이건 어디 있지?" 지도

```
admin/
├─ index.html              브라우저가 처음 여는 파일. 건드릴 일 거의 없음
├─ vite.config.js          개발 서버 설정 (포트 18091, /api 요청을 두 서버로 나눠 넘김)
├─ package.json            쓰는 라이브러리 목록 (react, vite)
└─ src/
   ├─ main.jsx             시작점. 건드릴 일 거의 없음
   ├─ App.jsx              ★ 어떤 화면을 보여줄지 정함 (로그인 전 → 로그인 화면, 후 → 위쪽 막대 + 메뉴 + 고른 화면)
   ├─ menu.js              ★ 왼쪽 메뉴에 무엇이 나오는지 (이름, 그림, 설명)
   ├─ api.js               ★ 서버 호출은 전부 여기 (로그인, 기록 검색, 저장소 점검, 사용자, 권한, 이벤트)
   ├─ useServerWork.js     서버를 부르는 동안의 '하는 중'과 오류 글자 (목록·상세 화면이 같이 씀)
   ├─ format.js            날짜·파일 크기·작업 이름·점검 상태를 한국어 글자로
   ├─ styles.css           ★ 모양(색, 글꼴, 배치)은 전부 여기
   ├─ pages/               화면 하나 = 파일 하나
   │  ├─ LoginPage.jsx     로그인 화면
   │  ├─ HomePage.jsx      대시보드 (숫자 카드, 최근 파일 작업, 최근 그룹·권한 변경)
   │  ├─ RecordsPage.jsx   파일 기록 화면 (검색 → 표 → 더 보기)
   │  ├─ StorageScanPage.jsx  저장소 점검 화면 (초기 가져오기·대사 시작 → 작업 표 → 어긋난 곳)
   │  ├─ UsersPage.jsx     사용자 목록 (아이디 찾기, 사용자 생성)
   │  ├─ UserDetailPage.jsx  사용자 한 명 (비밀번호 초기화·비활성화·관리자 정하기. 탭: 그룹, 계정 변경 기록)
   │  ├─ GroupsPage.jsx    사용자 그룹 목록 (그룹 생성, 모든 변경 기록)
   │  ├─ GroupDetailPage.jsx  그룹 하나 (이름 바꾸기·삭제. 탭: 폴더 권한, 사용자, 변경 기록)
   │  ├─ PermissionsPage.jsx  폴더 권한 목록 (권한 생성, 모든 변경 기록)
   │  ├─ PermissionDetailPage.jsx  권한 하나 (이름 바꾸기·삭제. 탭: 폴더, 접속, 가진 그룹, 변경 기록)
   │  ├─ EventTargetsPage.jsx  이벤트를 보낼 곳 목록 (보낼 곳 추가, 모든 변경 기록)
   │  └─ EventTargetDetailPage.jsx  보낼 곳 하나 (설정 수정·시험 보내기·켜고 끄기. 탭: 설정, 기다리는·멈춘·보낸 이벤트, 변경 기록)
   └─ components/          화면 안의 조각
      ├─ SideMenu.jsx      왼쪽 메뉴
      ├─ TopBar.jsx        맨 위 어두운 막대 (로그인한 사람, 로그아웃)
      ├─ PageHeader.jsx    지금 위치, 제목, 제목 오른쪽 단추
      ├─ Tabs.jsx          화면 위쪽의 탭
      ├─ Icon.jsx          메뉴 앞의 작은 그림
      ├─ SummaryCard.jsx   대시보드의 숫자 카드
      ├─ RecentRecords.jsx 대시보드의 최근 파일 작업
      ├─ RecentPermissionChanges.jsx  대시보드의 최근 그룹·권한 변경
      ├─ SearchForm.jsx    검색 조건 칸들
      ├─ RecordTable.jsx   기록 표
      ├─ ScanTable.jsx     저장소 점검 작업 표
      ├─ MismatchTable.jsx 점검에서 찾은 어긋난 곳 표
      ├─ Panel.jsx         흰 상자 (제목, 개수, 오른쪽 단추들)
      ├─ SummaryBox.jsx    상세 화면의 [요약] 상자
      ├─ SelectTable.jsx   줄마다 체크 칸이 있는 표
      ├─ AddPanel.jsx      목록에서 여러 개를 골라 넣는 칸 (그룹에 사용자·권한 넣기 등)
      ├─ NamePanel.jsx     이름을 적는 칸 (만들기, 이름 바꾸기)
      ├─ NewUserPanel.jsx  새 사용자 칸
      ├─ ConfirmDialog.jsx 삭제 전에 한 번 더 묻는 창
      ├─ IssuedPassword.jsx  방금 만든 임시 비밀번호 알림
      ├─ UserStatus.jsx    계정 상태 표시 (사용 중 / 비활성)
      ├─ PermissionFolderForm.jsx  권한에 폴더를 추가하고 수정하는 칸
      ├─ FolderPicker.jsx  서버의 폴더를 한 단계씩 열어 보며 고르는 목록
      ├─ PermissionUploadModes.jsx  권한의 접속 (일반/트랜스코딩)
      ├─ ChangeHistory.jsx 그룹·폴더 권한의 [변경 기록] 탭
      ├─ PermissionChangeTable.jsx  그룹·권한 변경 기록 표
      ├─ UserChangeHistory.jsx  사용자의 [계정 변경 기록] 탭
      ├─ UserChangeTable.jsx  계정 변경 기록 표
      ├─ EventTargetForm.jsx  이벤트를 보낼 곳을 만들고 수정하는 칸
      ├─ EventHeaderFields.jsx  그 안의 헤더 목록 (인증 키)
      ├─ EventPreview.jsx   실제로 나가는 요청을 예시 값으로 채워 보여주기 (저장 전에도)
      ├─ EventTargetSettings.jsx  보낼 곳의 [설정] 탭
      ├─ UnsentEvents.jsx  보낼 곳의 [기다리는 이벤트], [멈춘 이벤트] 탭 (다시 보내기, 버리기)
      ├─ SentEvents.jsx    보낼 곳의 [보낸 이벤트] 탭
      ├─ EventTargetChanges.jsx  보낼 곳 변경 기록
      └─ EventTargetStatus.jsx  보낼 곳의 상태 표시 (켜짐 / 꺼짐)
```

| 하고 싶은 일 | 열 파일 |
|---|---|
| 표에 칸을 더하거나 빼기 | `components/RecordTable.jsx` |
| 검색 조건을 더하기 | `components/SearchForm.jsx` (+ 서버 API) |
| 색·글꼴·간격 바꾸기 | `styles.css` (자주 쓰는 색은 맨 위 `:root` 에) |
| 메뉴 이름이나 순서 바꾸기 | `menu.js` |
| 서버 주소나 호출 방식 바꾸기 | `api.js` |
| 새 화면 만들기 | `pages/` 에 파일을 만들고, `menu.js` 에 한 줄 더하고, `App.jsx` 의 `showPage` 에서 보여주기 |

## 화면의 짜임새 (클라우드 콘솔 방식)

AWS·NCP 같은 클라우드 콘솔처럼 **목록 → 상세** 두 단계입니다. 새 화면도 이 모양을 따릅니다.

| 자리 | 하는 일 |
|---|---|
| 목록 화면 (`#groups`) | 표와 [생성] 단추. 이름을 누르면 상세로 간다 |
| 상세 화면 (`#groups/3`) | 제목 오른쪽에 그것을 바꾸는 단추, [요약] 상자, 탭 |
| 탭 안의 표 | 줄을 체크하고 표 위의 [삭제]·[수정]. 넣기는 [추가]를 눌러 오른쪽 칸에서 여러 개를 고름 |
| 삭제 | 가운데 창에서 한 번 더 묻는다 |

주소가 화면마다 달라서 새로고침, [뒤로], 주소를 복사해 다른 관리자에게 보내기가 모두 됩니다.

## React 를 처음 볼 때 알아 두면 좋은 것 세 가지

1. **`.jsx` 파일의 `return ( ... )` 안이 화면 모양입니다.** HTML 과 거의 같고, `class` 대신 `className` 을 씁니다.
2. **`useState` 는 "화면에 보이는 값"입니다.** `const [records, setRecords] = useState([])` 에서 `setRecords(새 값)` 을 부르면 화면이 저절로 다시 그려집니다.
3. **`useEffect(() => { ... }, [])` 는 "화면이 처음 열릴 때 한 번 실행"입니다.**

## 보안

- 관리자 계정만 들어올 수 있습니다. 화면에서도 막지만, 진짜로 막는 곳은 두 서버입니다. (`/api/admin/**` 은 관리자 토큰만)
- 로그인 토큰은 브라우저 탭을 닫으면 사라지는 곳(sessionStorage)에 둡니다.
- 배포할 때 이 페이지를 서버와 다른 주소에 올리면, 두 서버의 설정 `app.admin-page.allowed-origins` (환경변수 `ADMIN_PAGE_ORIGINS`)에 그 주소를 넣어야 합니다.
