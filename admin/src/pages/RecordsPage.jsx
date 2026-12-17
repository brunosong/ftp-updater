// 기록 화면: 누가 · 언제 · 어떤 파일을 올리고 / 내려받고 / 지웠는지 검색해서 봅니다.
//
//   맨 위   : 제목, 로그인한 사람, [로그아웃]          (이 파일 아래쪽 return 부분)
//   그 아래 : 검색 조건                                 (components/SearchForm.jsx)
//   가운데  : 기록 표                                   (components/RecordTable.jsx)
//   맨 아래 : 몇 건인지, [더 보기]
//
// 기록은 한 번에 100건씩 불러옵니다. [더 보기]를 누르면 같은 조건으로 그다음 100건을 이어 붙입니다.
import { useEffect, useState } from 'react';
import { searchRecords } from '../api.js';
import SearchForm from '../components/SearchForm.jsx';
import RecordTable from '../components/RecordTable.jsx';

const PAGE_SIZE = 100;

export default function RecordsPage({ user, onLogout }) {
  const [records, setRecords] = useState([]);        // 지금 표에 보이는 기록들
  const [conditions, setConditions] = useState({});  // 지금 보고 있는 검색 조건
  const [hasMore, setHasMore] = useState(false);     // 더 불러올 기록이 남았는지
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  // 화면이 처음 열리면 조건 없이 최근 기록부터 보여줍니다.
  useEffect(() => {
    search({});
  }, []);

  /** [검색]: 새 조건으로 처음부터 다시 불러옵니다. */
  async function search(newConditions) {
    setConditions(newConditions);
    const found = await load(newConditions, null);
    if (found !== null) {
      setRecords(found);
    }
  }

  /** [더 보기]: 같은 조건으로, 지금 표의 마지막 기록 다음부터 불러와 아래에 붙입니다. */
  async function loadMore() {
    const lastRecord = records[records.length - 1];
    const found = await load(conditions, lastRecord.id);
    if (found !== null) {
      setRecords(records.concat(found));
    }
  }

  /** 서버에서 기록을 불러옵니다. 실패하면 오류 메시지를 보여주고 null 을 돌려줍니다. */
  async function load(searchConditions, beforeId) {
    setLoading(true);
    setErrorMessage('');
    try {
      const found = await searchRecords({ ...searchConditions, beforeId: beforeId, size: PAGE_SIZE });
      setHasMore(found.length === PAGE_SIZE); // 꽉 차게 왔으면 더 있을 수 있음
      return found;
    } catch (error) {
      setErrorMessage(error.message);
      return null;
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="records-page">
      <header className="top-bar">
        <h1>FTP Updater 관리자 · 기록</h1>
        <div>
          {user.displayName} ({user.username})
          <button className="link-button" onClick={onLogout}>로그아웃</button>
        </div>
      </header>

      <SearchForm onSearch={search} disabled={loading} />

      {errorMessage && <p className="error-message">{errorMessage}</p>}

      <RecordTable records={records} />

      <footer className="bottom-bar">
        <span>{loading ? '불러오는 중...' : records.length + '건 표시'}</span>
        {hasMore && (
          <button onClick={loadMore} disabled={loading}>더 보기</button>
        )}
      </footer>
    </div>
  );
}
