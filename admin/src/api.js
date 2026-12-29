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
//   getUsers(…) getUser(아이디)   사용자 목록, 한 사람
//   createUser(…) disableUser(번호) enableUser(번호) resetPassword(번호)   계정 바꾸기
//   changeAdmin(번호, 관리자인지)   관리자로 정하기, 빼기
//   getUserChanges(…)         한 사람의 계정 변경 기록
//   getGroups(…) getGroup(번호) createGroup(…) renameGroup(…) deleteGroup(…)            사용자 그룹
//   getGroupMembers(…) addGroupMember(…) removeGroupMember(…)            그룹의 사람
//   getPermissionsOfGroup(…) grantPermission(…) revokePermission(…)      그룹이 가진 폴더 권한
//   getPermissions(…) getPermission(번호) createPermission(…) renamePermission(…) deletePermission(…)   폴더 권한
//   getPermissionFolders(…) savePermissionFolder(…) removePermissionFolder(…)       권한에 든 폴더
//   changeUploadModes(…)      권한의 접속 (일반/트랜스코딩)
//   getChildFolders(…)        권한에 넣을 폴더를 고를 때 보여줄 폴더
//   getPermissionChanges(…)   그룹·권한 변경 기록
//   getEventTargets(…) getEventTarget(번호) createEventTarget(…) updateEventTarget(…) changeEventTargetEnabled(…)   이벤트 보낼 곳
//   testEventTarget(번호)     시험 보내기
//   getUnsentCounts(번호) getUnsentEvents(…) getSentEvents(…)                        못 보낸·보낸 이벤트
//   resendEvents(…) resendAllStoppedEvents(번호) discardEvents(…) discardAllEvents(…)   다시 보내기, 버리기
//   getEventTargetChanges(…)  보낼 곳 변경 기록
//
// 로그인 토큰은 브라우저 탭을 닫으면 사라지는 곳(sessionStorage)에 둡니다.
// 서버는 둘입니다. 사용자·권한·이벤트 관리는 관리자 서버(admin-api), 나머지는 API 서버(api).
// 서버 주소: 개발 중에는 vite.config.js 의 proxy 가 "/api/..." 요청을 알맞은 서버로 넘겨줍니다.
//           배포할 때 서버 주소가 다르면 .env 파일에 VITE_API_URL=https://..., VITE_ADMIN_API_URL=https://... 을 적습니다.

const API_URL = import.meta.env.VITE_API_URL || '';
const ADMIN_API_URL = import.meta.env.VITE_ADMIN_API_URL || '';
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
  const me = await getWithToken(API_URL + '/api/auth/me');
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
  return await getWithToken(API_URL + '/api/admin/records?' + query.toString());
}

/** 파일 하나에 모두가 한 일. 기간 없이 최근 것부터. 이 폴더에서 옮겨 나간 기록도 나옵니다. */
export async function getFileHistory(folderPath, fileName, lastRecord, size) {
  const query = new URLSearchParams();
  query.append('folderPath', folderPath);
  query.append('fileName', fileName);
  query.append('size', size);
  addNextPage(query, lastRecord);
  return await getWithToken(API_URL + '/api/admin/records/file?' + query.toString());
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
  return await postWithToken(API_URL + '/api/admin/storage-scans', { kind: kind, folderPath: folderPath });
}

/** 최근 저장소 점검 작업들 (최근 것부터) */
export async function getStorageScans() {
  return await getWithToken(API_URL + '/api/admin/storage-scans');
}

/** 점검 scanId 에서 찾은 어긋난 곳. 번호순으로 size 개. afterId 가 있으면 그 번호 다음부터 */
export async function getStorageMismatches(scanId, afterId, size) {
  const query = new URLSearchParams();
  query.append('size', size);
  if (afterId !== null) {
    query.append('afterId', afterId);
  }
  return await getWithToken(API_URL + '/api/admin/storage-scans/' + scanId + '/mismatches?' + query.toString());
}

// ═════════════════════ 사용자 (관리자 서버) ═════════════════════

const USERS_URL = ADMIN_API_URL + '/api/admin/users';

/**
 * 사용자 목록 (아이디 순서로 size 명).
 * fromUsername: 이 아이디부터. 비우면 처음부터 / afterUsername: 다음 쪽을 볼 때 지금 표의 마지막 아이디. 첫 쪽이면 null
 */
export async function getUsers(fromUsername, afterUsername, size) {
  const query = new URLSearchParams();
  query.append('size', size);
  if (fromUsername !== '') {
    query.append('fromUsername', fromUsername);
  }
  if (afterUsername !== null) {
    query.append('afterUsername', afterUsername);
  }
  return await getWithToken(USERS_URL + '?' + query.toString());
}

/** 아이디로 한 사람. 없으면 오류 */
export async function getUser(username) {
  const found = await getUsers(username, null, 1); // 이 아이디부터 한 명
  if (found.length === 0 || found[0].username !== username) {
    throw new Error('없는 사용자입니다: ' + username);
  }
  return found[0];
}

/** 계정 추가. { user, temporaryPassword } 를 돌려줍니다. 임시 비밀번호는 이때만 볼 수 있습니다. */
export async function createUser(username, displayName, admin) {
  return await postWithToken(USERS_URL, { username: username, displayName: displayName, admin: admin });
}

/** 비활성화. 그 사람이 지금 로그인해 있어도 바로 막힙니다. 바뀐 사용자를 돌려줍니다. */
export async function disableUser(userId) {
  return await postWithToken(USERS_URL + '/' + userId + '/disable', {});
}

/** 다시 활성화. 바뀐 사용자를 돌려줍니다. */
export async function enableUser(userId) {
  return await postWithToken(USERS_URL + '/' + userId + '/enable', {});
}

/** 관리자로 정하거나(true) 뺍니다(false). 그 사람은 다시 로그인해야 합니다. 바뀐 사용자를 돌려줍니다. */
export async function changeAdmin(userId, admin) {
  return await postWithToken(USERS_URL + '/' + userId + (admin ? '/grant-admin' : '/revoke-admin'), {});
}

/** 비밀번호 초기화. { user, temporaryPassword } 를 돌려줍니다. */
export async function resetPassword(userId) {
  return await postWithToken(USERS_URL + '/' + userId + '/reset-password', {});
}

/** 한 사람의 계정 변경 기록. 최근 것부터 size 개. beforeId 가 있으면 그 번호보다 앞의 것 */
export async function getUserChanges(userId, beforeId, size) {
  const query = new URLSearchParams();
  query.append('size', size);
  if (beforeId !== null) {
    query.append('beforeId', beforeId);
  }
  return await getWithToken(USERS_URL + '/' + userId + '/changes?' + query.toString());
}

// ═════════════════════ 사용자 그룹, 폴더 권한 (관리자 서버) ═════════════════════

const GROUPS_URL = ADMIN_API_URL + '/api/admin/permission-groups';
const PERMISSIONS_URL = ADMIN_API_URL + '/api/admin/permissions';

/** 주소 뒤에 ?size=...&이름=값 을 붙입니다. 값이 null 이면 붙이지 않습니다. */
function pageUrl(url, size, lastName, lastValue) {
  const query = new URLSearchParams();
  query.append('size', size);
  if (lastValue !== null) {
    query.append(lastName, lastValue);
  }
  return url + '?' + query.toString();
}

/** 그룹 목록 (이름순). afterName: 다음 쪽을 볼 때 지금 목록의 마지막 이름. 첫 쪽이면 null */
export async function getGroups(afterName, size) {
  return await getWithToken(pageUrl(GROUPS_URL, size, 'afterName', afterName));
}

/** 그룹 하나. 없으면 오류 */
export async function getGroup(groupId) {
  return await getWithToken(GROUPS_URL + '/' + groupId);
}

/** 그룹 만들기. 만든 그룹 { id, name } 을 돌려줍니다. */
export async function createGroup(name) {
  return await postWithToken(GROUPS_URL, { name: name });
}

/** 그룹 이름 바꾸기. 사람과 폴더 권한은 그대로입니다. 바뀐 그룹을 돌려줍니다. */
export async function renameGroup(groupId, name) {
  return await postWithToken(GROUPS_URL + '/' + groupId + '/rename', { name: name });
}

/** 그룹 지우기. 사람이 남아 있으면 오류 */
export async function deleteGroup(groupId) {
  await postWithToken(GROUPS_URL + '/' + groupId + '/delete', {});
}

/** 이 사람이 속한 그룹 (이름순) */
export async function getGroupsOfUser(username, size) {
  return await getWithToken(pageUrl(GROUPS_URL + '/of-user', size, 'username', username));
}

/** 그룹의 사람 (아이디순) */
export async function getGroupMembers(groupId, afterUsername, size) {
  return await getWithToken(pageUrl(GROUPS_URL + '/' + groupId + '/members', size, 'afterUsername', afterUsername));
}

export async function addGroupMember(groupId, username) {
  await postWithToken(GROUPS_URL + '/' + groupId + '/members', { username: username });
}

export async function removeGroupMember(groupId, username) {
  await postWithToken(GROUPS_URL + '/' + groupId + '/members/remove', { username: username });
}

/** 그룹이 가진 폴더 권한 (이름순) */
export async function getPermissionsOfGroup(groupId, size) {
  return await getWithToken(pageUrl(GROUPS_URL + '/' + groupId + '/permissions', size, 'afterName', null));
}

/** 그룹에 폴더 권한 주기 */
export async function grantPermission(groupId, permissionId) {
  await postWithToken(GROUPS_URL + '/' + groupId + '/permissions', { permissionId: permissionId });
}

export async function revokePermission(groupId, permissionId) {
  await postWithToken(GROUPS_URL + '/' + groupId + '/permissions/remove', { permissionId: permissionId });
}

// ───────── 폴더 권한 ─────────

/** 폴더 권한 목록 (이름순) */
export async function getPermissions(afterName, size) {
  return await getWithToken(pageUrl(PERMISSIONS_URL, size, 'afterName', afterName));
}

/** 폴더 권한 하나. 없으면 오류 */
export async function getPermission(permissionId) {
  return await getWithToken(PERMISSIONS_URL + '/' + permissionId);
}

/** 폴더 권한 만들기. 만든 권한 { id, name, allowNormal, allowTranscoding } 을 돌려줍니다. */
export async function createPermission(name) {
  return await postWithToken(PERMISSIONS_URL, { name: name });
}

export async function renamePermission(permissionId, name) {
  return await postWithToken(PERMISSIONS_URL + '/' + permissionId + '/rename', { name: name });
}

/** 폴더 권한 지우기. 가진 그룹이 있으면 오류 */
export async function deletePermission(permissionId) {
  await postWithToken(PERMISSIONS_URL + '/' + permissionId + '/delete', {});
}

/** 이 권한의 폴더에 올릴 때 쓸 수 있는 접속(일반/트랜스코딩) 정하기. 바뀐 권한을 돌려줍니다. */
export async function changeUploadModes(permissionId, allowNormal, allowTranscoding) {
  const body = { allowNormal: allowNormal, allowTranscoding: allowTranscoding };
  return await postWithToken(PERMISSIONS_URL + '/' + permissionId + '/upload-modes', body);
}

/** 이 권한을 가진 그룹 (이름순) */
export async function getGroupsWithPermission(permissionId, size) {
  return await getWithToken(pageUrl(PERMISSIONS_URL + '/' + permissionId + '/groups', size, 'afterName', null));
}

/** 권한에 든 폴더 (경로순) */
export async function getPermissionFolders(permissionId, afterPath, size) {
  return await getWithToken(pageUrl(PERMISSIONS_URL + '/' + permissionId + '/folders', size, 'afterPath', afterPath));
}

/** 권한에 폴더 넣기. 이미 있는 폴더면 할 수 있는 일을 바꿉니다. */
export async function savePermissionFolder(permissionId, folderPath, canUpload, canChange) {
  const body = { folderPath: folderPath, canUpload: canUpload, canChange: canChange };
  await postWithToken(PERMISSIONS_URL + '/' + permissionId + '/folders', body);
}

export async function removePermissionFolder(permissionId, folderPath) {
  await postWithToken(PERMISSIONS_URL + '/' + permissionId + '/folders/remove', { folderPath: folderPath });
}

/** 파일 목록에 있는 폴더 가운데 parentPath 바로 아래의 경로들. 권한에 넣을 폴더를 고를 때 씁니다. */
export async function getChildFolders(parentPath, afterPath, size) {
  const url = pageUrl(ADMIN_API_URL + '/api/admin/permission-folders', size, 'afterPath', afterPath);
  return await getWithToken(url + '&parentPath=' + encodeURIComponent(parentPath));
}

/**
 * 그룹·권한 변경 기록 (최근 것부터).
 * kind 는 'GROUP'(사용자 그룹 화면) 또는 'FOLDER'(폴더 권한 화면), null 이면 모두. groupId, permissionId 가 null 이면 모든 그룹, 모든 권한
 */
export async function getPermissionChanges(kind, groupId, permissionId, beforeId, size) {
  let url = pageUrl(ADMIN_API_URL + '/api/admin/permission-changes', size, 'beforeId', beforeId);
  if (kind !== null) {
    url += '&kind=' + kind;
  }
  if (groupId !== null) {
    url += '&groupId=' + groupId;
  }
  if (permissionId !== null) {
    url += '&permissionId=' + permissionId;
  }
  return await getWithToken(url);
}

// ═════════════════════ 이벤트 (관리자 서버. 시험 보내기만 API 서버) ═════════════════════

const EVENT_TARGETS_URL = ADMIN_API_URL + '/api/admin/event-targets';

/** 보낼 곳 목록 (이름순). 줄마다 못 보낸 수 counts: { waiting, stopped } 가 있습니다. (1,000까지만 셈) */
export async function getEventTargets(afterName, size) {
  return await getWithToken(pageUrl(EVENT_TARGETS_URL, size, 'afterName', afterName));
}

/** 보낼 곳 하나 { id, enabled, settings, createdAt, updatedAt }. 비밀 헤더의 값은 null 로 옵니다. */
export async function getEventTarget(targetId) {
  return await getWithToken(EVENT_TARGETS_URL + '/' + targetId);
}

/** 만들기. 꺼진 채로 만들어집니다. settings 의 모양은 components/EventTargetForm.jsx */
export async function createEventTarget(settings) {
  return await postWithToken(EVENT_TARGETS_URL, settings);
}

/** 설정 바꾸기. updatedAt: 화면이 보고 있던 값. 그사이 다른 관리자가 고쳤으면 오류 */
export async function updateEventTarget(targetId, settings, updatedAt) {
  return await postWithToken(EVENT_TARGETS_URL + '/' + targetId + '/update', { settings: settings, updatedAt: updatedAt });
}

/** 켜기(true), 끄기(false). 바뀐 보낼 곳을 돌려줍니다. */
export async function changeEventTargetEnabled(targetId, enabled) {
  return await postWithToken(EVENT_TARGETS_URL + '/' + targetId + (enabled ? '/enable' : '/disable'), {});
}

/** 시험용 이벤트 하나를 바로 보내 봅니다. { succeeded, httpStatus, error } 를 돌려줍니다. 10초까지 걸릴 수 있습니다. */
export async function testEventTarget(targetId) {
  return await postWithToken(API_URL + '/api/admin/event-target-tests/' + targetId, {});
}

/** 못 보낸 수 { waiting, stopped }. 1,000까지만 셉니다. */
export async function getUnsentCounts(targetId) {
  return await getWithToken(EVENT_TARGETS_URL + '/' + targetId + '/counts');
}

/** 못 보낸 이벤트. kind: 'WAITING' 또는 'STOPPED'. last: 다음 쪽을 볼 때 지금 표의 마지막 줄. 첫 쪽이면 null */
export async function getUnsentEvents(targetId, kind, last, size) {
  let url = pageUrl(EVENT_TARGETS_URL + '/' + targetId + '/unsent', size, 'kind', kind);
  if (last !== null) {
    url += '&afterTime=' + encodeURIComponent(last.nextAttemptAt) + '&afterId=' + last.id;
  }
  return await getWithToken(url);
}

/** 보낸 이벤트 (최근 것부터). last: 다음 쪽을 볼 때 지금 표의 마지막 줄. 첫 쪽이면 null */
export async function getSentEvents(targetId, last, size) {
  let url = pageUrl(EVENT_TARGETS_URL + '/' + targetId + '/sent', size, 'beforeId', last === null ? null : last.id);
  if (last !== null) {
    url += '&beforeTime=' + encodeURIComponent(last.sentAt);
  }
  return await getWithToken(url);
}

// 아래 넷은 { count: 이번에 처리한 수, hasMore: 더 남았는지 } 를 돌려줍니다.

export async function resendEvents(targetId, eventIds) {
  return await postWithToken(EVENT_TARGETS_URL + '/' + targetId + '/unsent/resend', { eventIds: eventIds });
}

/** 한 번에 10,000건까지라, hasMore 면 이어서 또 불러야 합니다. */
export async function resendAllStoppedEvents(targetId) {
  return await postWithToken(EVENT_TARGETS_URL + '/' + targetId + '/unsent/resend-stopped', {});
}

export async function discardEvents(targetId, eventIds) {
  return await postWithToken(EVENT_TARGETS_URL + '/' + targetId + '/unsent/discard', { eventIds: eventIds });
}

/** 한 번에 10,000건까지라, hasMore 면 이어서 또 불러야 합니다. */
export async function discardAllEvents(targetId, kind) {
  return await postWithToken(EVENT_TARGETS_URL + '/' + targetId + '/unsent/discard-all', { kind: kind });
}

/** 보낼 곳 변경 기록 (최근 것부터). targetId 가 null 이면 모든 곳 */
export async function getEventTargetChanges(targetId, beforeId, size) {
  let url = pageUrl(ADMIN_API_URL + '/api/admin/event-target-changes', size, 'beforeId', beforeId);
  if (targetId !== null) {
    url += '&targetId=' + targetId;
  }
  return await getWithToken(url);
}

// ═════════════════════ 공통 ═════════════════════

/** 로그인 토큰을 붙여서 GET 요청을 보내고, 응답 JSON 을 돌려줍니다. */
async function getWithToken(url) {
  const response = await fetch(url, {
    headers: { Authorization: 'Bearer ' + sessionStorage.getItem(TOKEN_KEY) },
  });
  return await readBody(response);
}

/** 로그인 토큰을 붙여서 POST 요청(JSON)을 보내고, 응답 JSON 을 돌려줍니다. */
async function postWithToken(url, body) {
  const response = await fetch(url, {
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
  if (response.status === 204) {
    return null; // 성공했고 돌려줄 내용이 없음
  }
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
