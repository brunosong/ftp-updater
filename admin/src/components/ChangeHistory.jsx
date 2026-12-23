// [변경 기록] 탭의 내용. 사용자 그룹 화면과 폴더 권한 화면이 같이 씁니다. 지운 그룹의 기록도 나옵니다.
//   kind          : 'GROUP'(그룹을 만들고 이름을 바꾸고 지운 것, 사람을 넣고 뺀 것) 또는 'FOLDER'(폴더와 접속을 바꾼 것)
//   selectedGroup : 화면에서 고른 그룹. 있으면 "이 그룹만 보기"를 고를 수 있습니다. 없으면 null
import { useEffect, useState } from 'react';
import { getPermissionChanges } from '../api.js';
import PermissionChangeTable from './PermissionChangeTable.jsx';

const PAGE_SIZE = 100;

export default function ChangeHistory({ kind, selectedGroup }) {
  const [onlySelected, setOnlySelected] = useState(false); // 고른 그룹만 볼지
  const [changes, setChanges] = useState([]);
  const [hasMore, setHasMore] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  // 탭이 열릴 때, 그리고 "이 그룹만 보기"를 바꿀 때 처음부터 불러옵니다.
  useEffect(() => {
    load([]);
  }, [onlySelected]);

  /** 지금까지 불러온 것(loaded)의 마지막 줄 다음부터 불러와 아래에 붙입니다. 비어 있으면 처음부터 */
  async function load(loaded) {
    const groupId = onlySelected ? selectedGroup.id : null;
    const beforeId = loaded.length === 0 ? null : loaded[loaded.length - 1].id;
    setLoading(true);
    setErrorMessage('');
    try {
      const found = await getPermissionChanges(kind, groupId, beforeId, PAGE_SIZE);
      setChanges(loaded.concat(found));
      setHasMore(found.length === PAGE_SIZE);
    } catch (error) {
      setErrorMessage(error.message);
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="card">
      {errorMessage && <p className="error-message">{errorMessage}</p>}
      {selectedGroup !== null && (
        <div className="inline-form">
          <label>
            <input type="checkbox" checked={onlySelected} disabled={loading}
                   onChange={(event) => setOnlySelected(event.target.checked)} />
            {selectedGroup.name} 그룹만 보기
          </label>
        </div>
      )}
      <PermissionChangeTable changes={changes} />
      <footer className="bottom-bar">
        <span>{loading ? '불러오는 중...' : changes.length + '건 표시'}</span>
        {hasMore && <button className="secondary-button" onClick={() => load(changes)} disabled={loading}>더 보기</button>}
      </footer>
    </section>
  );
}
