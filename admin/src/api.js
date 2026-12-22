// 서버(API) 호출은 전부 이 파일에 있습니다. 화면 파일에서는 fetch 를 직접 쓰지 않고 여기 함수를 부릅니다.
//
//   login(아이디, 비밀번호)   로그인 (관리자만 통과)
//   getMe()                   저장된 로그인이 아직 쓸 만한지 확인
//   logout()                  로그아웃
//   searchRecords(조건)       기록 검색 (누가·언제·무엇을 올리고/내려받고/지웠는지)
//   getFileHistory(…)         파일 하나의 이력 (전체 기간)
//   startStorageScan(종류)    저장소 점검 시작 ('IMPORT' 초기 가져오기, 'RECONCILE' 대사)
//   getStorageScans()         최근 저장소 점검 작업들 (진행 상황)
//   getStorageMismatches(…)   점검에서 찾은 어긋난 곳
//
// 로그인 토큰은 브라우저 탭을 닫으면 사라지는 곳(sessionStorage)에 둡니다.
// 서버 주소: 개발 중에는 vite.config.js 의 proxy 가 "/api/..." 요청을 API 서버로 넘겨줍니다.
//           배포할 때 API 서버 주소가 다르면 .env 파일에 VITE_API_URL=https://... 을 적습니다.

const API_URL = import.meta.env.VITE_API_URL || '';
const TOKEN_KEY = 'ftpupdater-admin-token';

// ═════════════════════ 로그인 ═════════════════════

export function hasSavedLogin() {
  return sessionStorage.getItem(TOKEN_KEY) !== null;
}

export function logout() {
  sessionStorage.removeItem(TOKEN_KEY);
}

/** 로그인. 성공하면 { username, displayName, admin } 을 돌려줍니다. 관리자가 아니면 오류. */
export async function login(username, password) {
  const response = await fetch(API_URL + '/api/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: username, password: password }),
  });
  const body = await readBody(response);

  if (!body.admin) {
    throw new Error('관리자 계정만 들어올 수 있습니다.');
  }
  sessionStorage.setItem(TOKEN_KEY, body.accessToken);
  return body;
}

/** 저장된 토큰의 주인. 관리자가 아니거나 토큰이 만료됐으면 오류. */
export async function getMe() {
  const me = await getWithToken('/api/auth/me');
  if (!me.admin) {
    throw new Error('관리자 계정만 들어올 수 있습니다.');
  }
  return me;
}

// ═════════════════════ 기록 ═════════════════════

/**
 * 기록 검색. 최근 것부터 돌려줍니다.
 *
 * conditions 예:
 *   { username: 'kim', folderPath: '/images', fileName: 'banner', action: 'DOWNLOAD',
 *     from: '2026-11-30T15:00:00.000Z', to: '2026-12-17T15:00:00.000Z', size: 100 }
 * 기간(from 이상, to 미만)은 UTC 시각이고, 꼭 있어야 하며 최대 한 달입니다. (날짜 → UTC 바꾸기는 format.js 의 localDateToUtc)
 * 비어 있는 다른 조건은 보내지 않습니다. (= 전체)
 * lastRecord: 다음 페이지를 볼 때 지금 표의 마지막 기록. 첫 페이지면 null
 */
export async function searchRecords(conditions, lastRecord) {
  const query = new URLSearchParams();
  for (const name in conditions) {
    const value = conditions[name];
    if (value !== '' && value !== null && value !== undefined) {
      query.append(name, value);
    }
  }
  addNextPage(query, lastRecord);
  return await getWithToken('/api/admin/records?' + query.toString());
}

/** 파일 하나에 모두가 한 일. 기간 없이 최근 것부터. 이 폴더에서 옮겨 나간 기록도 나옵니다. */
export async function getFileHistory(folderPath, fileName, lastRecord, size) {
  const query = new URLSearchParams();
  query.append('folderPath', folderPath);
  query.append('fileName', fileName);
  query.append('size', size);
  addNextPage(query, lastRecord);
  return await getWithToken('/api/admin/records/file?' + query.toString());
}

/** 이 기록 다음부터 달라고 붙입니다. 시각은 서버가 준 글자를 그대로 돌려보냅니다. */
function addNextPage(query, lastRecord) {
  if (lastRecord !== null) {
    query.append('beforeTime', lastRecord.recordedAt);
    query.append('beforeId', lastRecord.id);
  }
}

// ═════════════════════ 저장소 점검 ═════════════════════

/**
 * 저장소 점검 시작. kind: 'IMPORT'(초기 가져오기) 또는 'RECONCILE'(대사)
 * folderPath: 비우면 저장소 전체, '/배포' 처럼 적으면 그 폴더 바로 안(파일과 하위 폴더 이름)만
 * 저장소 전체는 작업만 만들고 바로 돌아옵니다. 실제로 훑는 일은 서버가 뒤에서 조금씩 합니다.
 * 같은 범위에 진행 중인 작업이 있으면 오류. ("누가"는 서버가 로그인 토큰에서 꺼냄)
 */
export async function startStorageScan(kind, folderPath) {
  return await postWithToken('/api/admin/storage-scans', { kind: kind, folderPath: folderPath });
}

/** 최근 저장소 점검 작업들 (최근 것부터) */
export async function getStorageScans() {
  return await getWithToken('/api/admin/storage-scans');
}

/** 점검 scanId 에서 찾은 어긋난 곳. 번호순으로 size 개. afterId 가 있으면 그 번호 다음부터 */
export async function getStorageMismatches(scanId, afterId, size) {
  const query = new URLSearchParams();
  query.append('size', size);
  if (afterId !== null) {
    query.append('afterId', afterId);
  }
  return await getWithToken('/api/admin/storage-scans/' + scanId + '/mismatches?' + query.toString());
}

// ═════════════════════ 공통 ═════════════════════

/** 로그인 토큰을 붙여서 GET 요청을 보내고, 응답 JSON 을 돌려줍니다. */
async function getWithToken(path) {
  const response = await fetch(API_URL + path, {
    headers: { Authorization: 'Bearer ' + sessionStorage.getItem(TOKEN_KEY) },
  });
  return await readBody(response);
}

/** 로그인 토큰을 붙여서 POST 요청(JSON)을 보내고, 응답 JSON 을 돌려줍니다. */
async function postWithToken(path, body) {
  const response = await fetch(API_URL + path, {
    method: 'POST',
    headers: {
      Authorization: 'Bearer ' + sessionStorage.getItem(TOKEN_KEY),
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(body),
  });
  return await readBody(response);
}

/**
 * 응답 JSON 을 읽습니다. 실패 응답이면 화면에 보여줄 한국어 메시지로 오류를 던집니다.
 * 서버는 오류를 { code, message } 모양으로 보냅니다.
 */
async function readBody(response) {
  if (response.ok) {
    return await response.json();
  }
  if (response.status === 401) {
    throw new Error('로그인이 필요하거나 만료되었습니다. 다시 로그인하세요.');
  }
  if (response.status === 403) {
    throw new Error('관리자만 볼 수 있습니다.');
  }

  let message = '서버 오류가 발생했습니다. (' + response.status + ')';
  try {
    const error = await response.json();
    if (error.message) {
      message = error.message;
    }
  } catch {
    // 오류 응답이 JSON 이 아니면 위의 기본 메시지를 씁니다.
  }
  throw new Error(message);
}
