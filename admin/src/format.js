// 날짜·파일 크기·작업 이름을 바꾸는 도우미들.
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
