// 대시보드: 로그인하면 처음 보는 화면. 다른 화면의 내용을 조금씩 모아 보여줍니다.
//
//   위쪽   : 숫자 카드 넷 (누르면 그 화면으로)                (components/SummaryCard.jsx)
//   왼쪽   : 최근 파일 작업 10건                              (components/RecentRecords.jsx)
//   오른쪽 : 최근 그룹·권한 변경 8건                               (components/RecentPermissionChanges.jsx)
//
// 기록이 1억 줄이어도 느려지지 않게 전체를 세지 않습니다. 100건까지만 불러와서 그보다 많으면 "100건 이상"으로 보여줍니다.
// 서버가 둘(api, admin-api)이라 한쪽이 꺼져 있어도 나머지는 보이게, 칸마다 따로 불러옵니다.
import { useEffect, useState } from 'react';
import { getGroups, getPermissionChanges, getStorageScans, getUsers, searchRecords } from '../api.js';
import { formatCount, formatDateTime, localDateText, localDateToUtc, scanStatusLabel } from '../format.js';
import { findMenuItem } from '../menu.js';
import PageHeader from '../components/PageHeader.jsx';
import RecentPermissionChanges from '../components/RecentPermissionChanges.jsx';
import RecentRecords from '../components/RecentRecords.jsx';
import SummaryCard from '../components/SummaryCard.jsx';

const COUNT_LIMIT = 100;

export default function HomePage() {
  // null 이면 아직 불러오지 못함
  const [todayRecords, setTodayRecords] = useState(null);
  const [recentRecords, setRecentRecords] = useState(null);
  const [scans, setScans] = useState(null);
  const [users, setUsers] = useState(null);
  const [groups, setGroups] = useState(null);
  const [changes, setChanges] = useState(null);
  const [errorMessage, setErrorMessage] = useState('');

  // 화면이 처음 열릴 때 한 번 실행. 서로 기다리지 않고 한꺼번에 불러옵니다.
  useEffect(() => {
    loadPart(searchRecords(recordConditions(0, COUNT_LIMIT), null), setTodayRecords);
    loadPart(searchRecords(recordConditions(6, 10), null), setRecentRecords);
    loadPart(getStorageScans(), setScans);
    loadPart(getUsers('', null, COUNT_LIMIT), setUsers);
    loadPart(getGroups(null, COUNT_LIMIT), setGroups);
    loadPart(getPermissionChanges(null, null, null, null, 8), setChanges);
  }, []);

  /** 칸 하나를 불러와서 채웁니다. 실패하면 오류만 보여주고 다른 칸은 그대로 둡니다. */
  async function loadPart(request, setValue) {
    try {
      setValue(await request);
    } catch (error) {
      setErrorMessage(error.message);
    }
  }

  const lastCheck = findLastWholeCheck(scans);

  return (
    <>
      <PageHeader menuItem={findMenuItem('home')} />
      {errorMessage && <p className="error-message">{errorMessage}</p>}

      <div className="summary-cards">
        <SummaryCard title="오늘 파일 작업" value={countText(todayRecords, '건')} note="올리기, 받기, 옮기기, 삭제" menuId="records" />
        <SummaryCard title="마지막 대사에서 어긋난 곳" menuId="storage-scans"
                     value={lastCheck === null ? null : formatCount(lastCheck.mismatchCount) + '건'}
                     note={lastCheckNote(scans, lastCheck)}
                     warning={lastCheck !== null && (lastCheck.mismatchCount > 0 || lastCheck.status === 'FAILED')} />
        <SummaryCard title="사용자" value={countText(users, '명')} note={disabledNote(users)} menuId="users" />
        <SummaryCard title="사용자 그룹" value={countText(groups, '개')} note="폴더 권한을 가지는 단위" menuId="groups" />
      </div>

      <div className="home-columns">
        <section className="card">
          <div className="card-header">
            <h2>최근 파일 작업</h2>
            <a href="#records">모두 보기</a>
          </div>
          {recentRecords === null ? <p className="center-message">-</p> : <RecentRecords records={recentRecords} />}
        </section>

        <section className="card">
          <div className="card-header">
            <h2>최근 그룹·권한 변경</h2>
            <span className="card-actions">
              <a href="#groups">사용자 그룹</a>
              <a href="#permissions">폴더 권한</a>
            </span>
          </div>
          {changes === null ? <p className="center-message">-</p> : <RecentPermissionChanges changes={changes} />}
        </section>
      </div>
    </>
  );
}

/** daysAgo 일 전부터 오늘까지의 기록을 size 건 찾는 조건 */
function recordConditions(daysAgo, size) {
  return {
    from: localDateToUtc(localDateText(daysAgo), 0),
    to: localDateToUtc(localDateText(0), 1), // 내일 0시 전까지 = 오늘도 포함
    size: size,
  };
}

/** "37건". 꽉 차게 왔으면 더 있을 수 있어서 "100건 이상" */
function countText(items, unit) {
  if (items === null) {
    return null;
  }
  if (items.length === COUNT_LIMIT) {
    return COUNT_LIMIT + unit + ' 이상';
  }
  return items.length + unit;
}

/** 저장소 전체를 본 대사 가운데 가장 최근 것. 없으면 null (작업은 최근 것부터 옵니다) */
function findLastWholeCheck(scans) {
  if (scans === null) {
    return null;
  }
  for (const scan of scans) {
    if (scan.kind === 'RECONCILE' && scan.folderPath === null) {
      return scan;
    }
  }
  return null;
}

function lastCheckNote(scans, lastCheck) {
  if (scans === null) {
    return '저장소와 목록의 차이';
  }
  if (lastCheck === null) {
    return '아직 저장소 전체를 대사한 적이 없습니다';
  }
  return scanStatusLabel(lastCheck.status) + ', ' + formatDateTime(lastCheck.startedAt) + ' 시작';
}

function disabledNote(users) {
  if (users === null || users.length === COUNT_LIMIT) { // 다 불러오지 않았으면 셀 수 없음
    return '로그인할 수 있는 계정';
  }
  const disabledCount = users.filter((user) => !user.enabled).length;
  return '이 가운데 비활성 ' + disabledCount + '명';
}
