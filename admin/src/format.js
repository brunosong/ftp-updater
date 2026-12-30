// 날짜·파일 크기·작업 이름·점검 상태를 한국어 글자로 바꾸는 도우미들.
//
// 시각 규칙: 서버와는 언제나 UTC 시각(끝이 Z)으로 주고받고, 사람에게 보여줄 때만 이 브라우저의 시간대로 바꿉니다.

/** 서버 시각(UTC, 예: 2026-12-17T04:02:18Z)을 이 브라우저 시간대로 "2026-12-17 13:02:18" 처럼 */
export function formatDateTime(isoText) {
  const date = new Date(isoText);
  const year = date.getFullYear();
  const month = twoDigits(date.getMonth() + 1);
  const day = twoDigits(date.getDate());
  const hour = twoDigits(date.getHours());
  const minute = twoDigits(date.getMinutes());
  const second = twoDigits(date.getSeconds());
  return year + '-' + month + '-' + day + ' ' + hour + ':' + minute + ':' + second;
}

function twoDigits(number) {
  return String(number).padStart(2, '0');
}

/**
 * 검색 칸의 날짜(이 브라우저 시간대, 예: '2026-12-01')의 0시를 서버에 보낼 UTC 시각으로.
 * daysToAdd 만큼 뒤 날짜로: 끝 날짜는 1 을 줘서 "다음날 0시 전까지" (끝 날짜 하루도 포함)
 *   예) 한국에서 ('2026-12-01', 0) → '2026-11-30T15:00:00.000Z'
 */
export function localDateToUtc(dateText, daysToAdd) {
  const parts = dateText.split('-'); // [연, 월, 일]
  const startOfDayHere = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]) + daysToAdd);
  return startOfDayHere.toISOString();
}

/** 오늘부터 daysAgo 일 전 날짜를 검색 칸에 넣을 글자('2026-12-01')로. 오늘은 0 */
export function localDateText(daysAgo) {
  const now = new Date();
  const date = new Date(now.getFullYear(), now.getMonth(), now.getDate() - daysAgo);
  return date.getFullYear() + '-' + twoDigits(date.getMonth() + 1) + '-' + twoDigits(date.getDate());
}

/** 시작 날짜부터 끝 날짜까지 며칠인지 (끝 날짜 하루도 포함). 같은 날이면 1, 시작이 더 늦으면 0 이하 */
export function countDays(fromText, toText) {
  const millisecondsPerDay = 24 * 60 * 60 * 1000;
  return (Date.parse(toText) - Date.parse(fromText)) / millisecondsPerDay + 1;
}

/** 바이트 수를 "1.2 MB" 처럼 */
export function formatFileSize(bytes) {
  if (bytes >= 1024 * 1024 * 1024) {
    return (bytes / (1024 * 1024 * 1024)).toFixed(1) + ' GB';
  }
  if (bytes >= 1024 * 1024) {
    return (bytes / (1024 * 1024)).toFixed(1) + ' MB';
  }
  if (bytes >= 1024) {
    return (bytes / 1024).toFixed(1) + ' KB';
  }
  return bytes + ' B';
}

/** 작업 종류. 검색 칸의 선택 목록과 표의 글자에 같이 씁니다. */
export const ACTIONS = [
  { value: 'NEW', label: '새로 올림' },
  { value: 'OVERWRITE', label: '덮어씀' },
  { value: 'DOWNLOAD', label: '내려받음' },
  { value: 'DELETE', label: '삭제' },
  { value: 'MOVE', label: '옮김' },
];

/** 서버의 작업 값(NEW 등)을 한국어(새로 올림 등)로 */
export function actionLabel(action) {
  for (const item of ACTIONS) {
    if (item.value === action) {
      return item.label;
    }
  }
  return action;
}

/** 어느 접속으로 올렸는지. 올리기가 아니거나 옛 기록이면 빈 글자 */
export function uploadModeLabel(uploadMode) {
  if (uploadMode === 'NORMAL') {
    return '일반';
  }
  if (uploadMode === 'TRANSCODING') {
    return '트랜스코딩';
  }
  return '';
}

// ═════════════════════ 저장소 점검 ═════════════════════

const SCAN_KIND_LABELS = {
  IMPORT: '초기 가져오기',
  RECONCILE: '대사',
};

const SCAN_STATUS_LABELS = {
  WAITING: '기다리는 중',
  RUNNING: '진행 중',
  DONE: '끝',
  FAILED: '실패로 멈춤',
};

const SCAN_PHASE_LABELS = {
  STORAGE_TO_LIST: '1단계 저장소 → 목록',
  LIST_TO_STORAGE: '2단계 목록 → 저장소',
};

const MISMATCH_KIND_LABELS = {
  NOT_IN_LIST: '기록 없이 생김',
  NOT_IN_STORAGE: '기록 없이 사라짐',
  SIZE_DIFFERENT: '기록 없이 바뀜 (크기 다름)',
  UNSUPPORTED_NAME: '쓸 수 없는 이름',
};

/** 점검 종류(IMPORT 등)를 한국어로 */
export function scanKindLabel(kind) {
  return SCAN_KIND_LABELS[kind] || kind;
}

/** 점검 상태(RUNNING 등)를 한국어로 */
export function scanStatusLabel(status) {
  return SCAN_STATUS_LABELS[status] || status;
}

/** 점검 단계를 한국어로 */
export function scanPhaseLabel(phase) {
  return SCAN_PHASE_LABELS[phase] || phase;
}

/** 어긋난 모양(NOT_IN_LIST 등)을 한국어로 */
export function mismatchKindLabel(kind) {
  return MISMATCH_KIND_LABELS[kind] || kind;
}

/** 숫자를 "12,345" 처럼 */
export function formatCount(number) {
  return number.toLocaleString('ko-KR');
}

// ═════════════════════ 사용자 ═════════════════════

const USER_CHANGE_LABELS = {
  CREATE: '계정 만듦',
  CREATE_ADMIN: '관리자 계정 만듦',
  DISABLE: '비활성화',
  ENABLE: '다시 활성화',
  RESET_PASSWORD: '비밀번호 초기화',
  GRANT_ADMIN: '관리자로 정함',
  REVOKE_ADMIN: '관리자에서 뺌',
};

/** 계정을 어떻게 바꿨는지(DISABLE 등)를 한국어로 */
export function userChangeLabel(action) {
  return USER_CHANGE_LABELS[action] || action;
}

// ═════════════════════ 권한 ═════════════════════

const PERMISSION_CHANGE_LABELS = {
  CREATE_GROUP: '그룹 만듦',
  RENAME_GROUP: '이름 바꿈',
  DELETE_GROUP: '그룹 지움',
  ADD_MEMBER: '사람 넣음',
  REMOVE_MEMBER: '그룹에서 사람 삭제',
  GRANT_PERMISSION: '그룹에 권한 줌',
  REVOKE_PERMISSION: '그룹에서 권한 삭제',
  CREATE_PERMISSION: '권한 만듦',
  RENAME_PERMISSION: '이름 바꿈',
  DELETE_PERMISSION: '권한 지움',
  CHANGE_UPLOAD_MODE: '접속 바꿈',
  ALLOW_FOLDER: '폴더 추가',
  CHANGE_FOLDER: '폴더 수정',
  DISALLOW_FOLDER: '폴더 삭제',
};

/** 권한을 어떻게 바꿨는지(ALLOW_FOLDER 등)를 한국어로 */
export function permissionChangeLabel(action) {
  return PERMISSION_CHANGE_LABELS[action] || action;
}

/** 폴더 권한이 허용하는 접속 */
export function uploadModesText(permission) {
  if (permission.allowNormal && permission.allowTranscoding) {
    return '일반, 트랜스코딩';
  }
  if (permission.allowNormal) {
    return '일반';
  }
  if (permission.allowTranscoding) {
    return '트랜스코딩';
  }
  return '없음 (올릴 수 없음)';
}

/** 무엇을 바꾼 기록인지: 그룹 이름, 권한 이름, 또는 (그룹에 권한을 주고 뺐으면) 둘 다 */
export function permissionChangeSubject(change) {
  if (change.groupName !== null && change.permissionName !== null) {
    return change.groupName + ' - ' + change.permissionName;
  }
  return change.groupName || change.permissionName;
}

/** 그룹·권한 변경 기록의 대상. 사람이면 아이디, 폴더면 "경로 (보기·내려받기, 올리기)" 처럼 */
export function permissionTargetText(change) {
  if (change.targetUsername !== null) {
    return change.targetUsername;
  }
  if (change.newName !== null) { // 그룹이나 권한의 이름을 바꿈
    return (change.groupName || change.permissionName) + ' → ' + change.newName;
  }
  if (change.action === 'CHANGE_UPLOAD_MODE') {
    return '일반 ' + (change.allowNormal ? '됨' : '안 됨') + ', 트랜스코딩 ' + (change.allowTranscoding ? '됨' : '안 됨');
  }
  if (change.folderPath === null) {
    return '-';
  }
  if (change.canUpload === null) { // 폴더를 뺀 기록에는 할 수 있는 일이 없음
    return change.folderPath;
  }
  let abilities = '보기·내려받기';
  if (change.canUpload) {
    abilities += ', 올리기';
  }
  if (change.canChange) {
    abilities += ', 옮기기·삭제';
  }
  return change.folderPath + ' (' + abilities + ')';
}

// ═════════════════════ 이벤트 ═════════════════════

/** 주소와 본문에 쓸 수 있는 빈칸. 서버의 EventBlanks(admin-api), EventTemplate(api)과 같아야 합니다. */
export const EVENT_BLANKS = [
  { name: '파일이름', example: '예고편.mp4' },
  { name: '폴더', example: '/영상/2026' },
  { name: '이전폴더', example: '옮겼을 때만, 아니면 비어 있음' },
  { name: '작업', example: 'NEW, OVERWRITE, MOVE, DELETE' },
  { name: '크기', example: '바이트 수. 숫자' },
  { name: '올린사람', example: '김영희' },
  { name: '아이디', example: 'kim' },
  { name: '시각', example: '2026-12-29T07:24:00Z (UTC)' },
  { name: '이벤트번호', example: '두 번 온 것을 거르는 번호' },
];

/** 미리보기에 넣을 예시 값. 따옴표가 든 이름으로 두어 특수 글자가 어떻게 나가는지도 보이게 합니다. */
const EVENT_EXAMPLE_VALUES = {
  '이벤트번호': '3f2b8c1e-5d47-4a90-9c36-71e0ab52d8f4',
  '폴더': '/영상/2026',
  '파일이름': '예고편 "최종".mp4',
  '크기': '1048576000',
  '올린사람': '김영희',
  '아이디': 'kim',
  '시각': '2026-12-29T07:24:00.123456Z',
};

const BLANK_PATTERN = /\{\{([^{}]+)\}\}/g; // {{ 와 }} 사이의 이름

/**
 * 빈칸을 예시 값으로 채웁니다. 실제로 보낼 때 채우는 api 서버의 EventTemplate 과 결과가 같아야 합니다.
 *   action : NEW, OVERWRITE, MOVE, DELETE
 *   place  : 'JSON' 이면 따옴표 안에 넣을 모양, 'URL' 이나 'FORM' 이면 주소에 넣을 모양으로 바꿔 넣음
 * 모르는 빈칸은 그대로 둡니다.
 */
export function fillEventBlanks(template, action, place) {
  const values = { ...EVENT_EXAMPLE_VALUES, '작업': action, '이전폴더': action === 'MOVE' ? '/영상/임시' : '' };
  return template.replace(BLANK_PATTERN, (blank, name) => {
    const value = values[name.trim()];
    if (value === undefined) {
      return blank;
    }
    return place === 'JSON' ? JSON.stringify(value).slice(1, -1) : encodeURIComponent(value);
  });
}

/** 모르는 빈칸이 있으면 그 빈칸({{파일명}} 등). 없으면 undefined */
export function findUnknownBlank(template) {
  const blanks = template.match(BLANK_PATTERN) || [];
  return blanks.find((blank) => !EVENT_BLANKS.some((known) => known.name === blank.slice(2, -2).trim()));
}

const EVENT_TARGET_CHANGE_LABELS = {
  CREATE: '보낼 곳 만듦',
  UPDATE: '설정 바꿈',
  ENABLE: '켬',
  DISABLE: '끔',
  RESEND: '다시 보내기',
  DISCARD: '이벤트 버림',
  TEST: '시험 보내기',
};

/** 보낼 곳에 한 일(ENABLE 등)을 한국어로 */
export function eventTargetChangeLabel(action) {
  return EVENT_TARGET_CHANGE_LABELS[action] || action;
}

const EVENT_STATUS_LABELS = {
  WAITING: '기다림',
  SENDING: '보내는 중',
  STOPPED: '멈춤',
};

/** 못 보낸 이벤트의 상태(WAITING 등)를 한국어로 */
export function eventStatusLabel(status) {
  return EVENT_STATUS_LABELS[status] || status;
}

/** 보낼 곳이 알리는 작업들을 "새로 올림, 삭제" 처럼 */
export function eventActionsText(settings) {
  const names = [];
  if (settings.onNew) {
    names.push('새로 올림');
  }
  if (settings.onOverwrite) {
    names.push('덮어씀');
  }
  if (settings.onMove) {
    names.push('옮김');
  }
  if (settings.onDelete) {
    names.push('삭제');
  }
  return names.length === 0 ? '없음 (새로 쌓이지 않음)' : names.join(', ');
}

/** 못 보낸 수. 서버가 1,000까지만 세므로 1,000이면 "1,000 이상" */
export function unsentCountText(count) {
  return count >= 1000 ? '1,000 이상' : String(count);
}

/** 폴더와 파일 이름을 이어서. 옮긴 것이면 "이전 → 새 자리" */
export function eventFileText(event) {
  const path = joinPath(event.folderPath, event.fileName);
  if (event.fromFolderPath === null) {
    return path;
  }
  return joinPath(event.fromFolderPath, event.fileName) + ' → ' + path;
}

function joinPath(folderPath, fileName) {
  return folderPath === '/' ? '/' + fileName : folderPath + '/' + fileName;
}
