// 폴더 권한 변경 기록 화면: 모든 그룹의 권한을 누가 언제 어떻게 바꿨는지 최근 것부터 봅니다.
// 그룹 하나의 기록만 보려면 폴더 권한 화면에서 그룹을 고르고 [변경 기록] 탭을 누릅니다.
//
//   가운데  : 기록 표                 (components/PermissionChangeTable.jsx)
//   맨 아래 : 몇 건인지, [더 보기]
import { useEffect, useState } from 'react';
import { getPermissionChanges } from '../api.js';
import PermissionChangeTable from '../components/PermissionChangeTable.jsx';

const PAGE_SIZE = 100;

export default function PermissionChangesPage() {
  const [changes, setChanges] = useState([]);
  const [hasMore, setHasMore] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    load([]);
  }, []);

  /** 지금까지 불러온 것(loaded)의 마지막 줄 다음부터 불러와 아래에 붙입니다. 비어 있으면 처음부터 */
  async function load(loaded) {
    const beforeId = loaded.length === 0 ? null : loaded[loaded.length - 1].id;
    setLoading(true);
    setErrorMessage('');
    try {
      const found = await getPermissionChanges(null, beforeId, PAGE_SIZE);
      setChanges(loaded.concat(found));
      setHasMore(found.length === PAGE_SIZE);
    } catch (error) {
      setErrorMessage(error.message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <>
      {errorMessage && <p className="error-message">{errorMessage}</p>}
      <section className="card">
        <PermissionChangeTable changes={changes} />
        <footer className="bottom-bar">
          <span>{loading ? '불러오는 중...' : changes.length + '건 표시'}</span>
          {hasMore && <button className="secondary-button" onClick={() => load(changes)} disabled={loading}>더 보기</button>}
        </footer>
      </section>
    </>
  );
}
