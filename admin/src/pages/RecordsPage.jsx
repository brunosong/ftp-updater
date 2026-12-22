// 기록 화면: 누가 · 언제 · 어떤 파일을 올리고 / 내려받고 / 지웠는지 검색해서 봅니다.
//
//   맨 위   : 제목, 화면 바꾸기, [로그아웃]             (components/TopBar.jsx)
//   그 아래 : 검색 조건. 기간은 최대 한 달              (components/SearchForm.jsx)
//   가운데  : 기록 표                                   (components/RecordTable.jsx)
//   맨 아래 : 몇 건인지, [더 보기]
//
// 표에서 파일 이름을 누르면 그 파일 하나의 이력을 전체 기간에서 보여줍니다. [검색으로 돌아가기]를 누르면 돌아옵니다.
// 기록은 한 번에 100건씩 불러옵니다. [더 보기]를 누르면 이어서 그다음 100건을 붙입니다.
import { useState } from 'react';
import { getFileHistory, searchRecords } from '../api.js';
import SearchForm from '../components/SearchForm.jsx';
import RecordTable from '../components/RecordTable.jsx';
import TopBar from '../components/TopBar.jsx';

const PAGE_SIZE = 100;

export default function RecordsPage({ user, onLogout, onNavigate }) {
  const [records, setRecords] = useState([]);            // 지금 표에 보이는 기록들
  const [conditions, setConditions] = useState(null);    // 지금 보고 있는 검색 조건
  const [historyFile, setHistoryFile] = useState(null);  // 이력을 보고 있는 파일 { folderPath, fileName }. null 이면 기록 검색
  const [hasMore, setHasMore] = useState(false);         // 더 불러올 기록이 남았는지
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  /** [검색]: 새 조건으로 처음부터 다시 불러옵니다. (화면이 처음 열릴 때도 SearchForm 이 한 번 부릅니다) */
  async function search(newConditions) {
    setConditions(newConditions);
    setHistoryFile(null);
    await loadFirstPage(newConditions, null);
  }

  /** 표에서 파일 이름을 눌렀을 때: 그 파일 하나의 이력을 봅니다. */
  async function showFileHistory(record) {
    const file = { folderPath: record.folderPath, fileName: record.fileName };
    setHistoryFile(file);
    await loadFirstPage(conditions, file);
  }

  async function loadFirstPage(searchConditions, file) {
    setRecords([]);
    setHasMore(false);
    const found = await load(searchConditions, file, null);
    if (found !== null) {
      setRecords(found);
    }
  }

  /** [더 보기]: 지금 표의 마지막 기록 다음부터 불러와 아래에 붙입니다. */
  async function loadMore() {
    const lastRecord = records[records.length - 1];
    const found = await load(conditions, historyFile, lastRecord);
    if (found !== null) {
      setRecords(records.concat(found));
    }
  }

  /** 서버에서 기록을 불러옵니다. file 이 있으면 그 파일의 이력. 실패하면 오류 메시지를 보여주고 null 을 돌려줍니다. */
  async function load(searchConditions, file, lastRecord) {
    setLoading(true);
    setErrorMessage('');
    try {
      let found;
      if (file !== null) {
        found = await getFileHistory(file.folderPath, file.fileName, lastRecord, PAGE_SIZE);
      } else {
        found = await searchRecords({ ...searchConditions, size: PAGE_SIZE }, lastRecord);
      }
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
      <TopBar title="기록" currentPage="records" onNavigate={onNavigate} user={user} onLogout={onLogout} />

      <SearchForm onSearch={search} disabled={loading} />

      {historyFile !== null && (
        <p className="history-title">
          파일 이력 (전체 기간): {historyFile.folderPath} 폴더의 {historyFile.fileName}
          <button className="link-button" onClick={() => search(conditions)} disabled={loading}>검색으로 돌아가기</button>
        </p>
      )}

      {errorMessage && <p className="error-message">{errorMessage}</p>}

      <RecordTable records={records} onSelectFile={showFileHistory} />

      <footer className="bottom-bar">
        <span>{loading ? '불러오는 중...' : records.length + '건 표시'}</span>
        {hasMore && (
          <button onClick={loadMore} disabled={loading}>더 보기</button>
        )}
      </footer>
    </div>
  );
}
