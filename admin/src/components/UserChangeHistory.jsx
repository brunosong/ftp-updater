// 사용자 상세의 [계정 변경 기록] 탭: 이 계정을 누가 언제 바꿨는지 (만들기, 비활성화, 비밀번호 초기화, 관리자 정하기)
import { useEffect, useState } from 'react';
import { getUserChanges } from '../api.js';
import { useServerWork } from '../useServerWork.js';
import Panel, { countOf } from './Panel.jsx';
import UserChangeTable from './UserChangeTable.jsx';

const PAGE_SIZE = 100;

export default function UserChangeHistory({ userId }) {
  const [changes, setChanges] = useState([]);
  const [hasMore, setHasMore] = useState(false);
  const { loading, errorMessage, run } = useServerWork();

  // 탭이 열릴 때 한 번 실행
  useEffect(() => {
    run(() => load([]));
  }, []);

  /** 지금까지 불러온 것(loaded)의 마지막 줄 다음부터 불러와 아래에 붙입니다. 비어 있으면 처음부터 */
  async function load(loaded) {
    const beforeId = loaded.length === 0 ? null : loaded[loaded.length - 1].id;
    const found = await getUserChanges(userId, beforeId, PAGE_SIZE);
    setChanges(loaded.concat(found));
    setHasMore(found.length === PAGE_SIZE);
  }

  return (
    <Panel title="계정 변경 기록" countText={countOf(changes, hasMore)}
           actions={<button className="secondary-button" disabled={loading} onClick={() => run(() => load([]))}>새로고침</button>}>
      {errorMessage && <p className="error-message">{errorMessage}</p>}
      <UserChangeTable changes={changes} />
      {hasMore && <button className="secondary-button more-button" onClick={() => run(() => load(changes))} disabled={loading}>더 보기</button>}
    </Panel>
  );
}
