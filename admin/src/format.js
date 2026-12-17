// 화면에 보여줄 글자로 바꾸는 도우미들. (날짜, 파일 크기, 작업 이름)

/** 서버 시각(예: 2026-12-17T04:02:18Z)을 내 PC 시간으로 "2026-12-17 13:02:18" 처럼 */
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
