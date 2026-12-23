// [변경 기록] 탭의 내용: 그룹과 폴더 권한을 누가 언제 바꿨는지. 목록 화면에서는 모두(지운 것 포함), 상세 화면에서는 그것의 기록만.
//   kind         : 'GROUP'(그룹과 사람을 바꾼 것) 또는 'FOLDER'(폴더 권한을 바꾼 것). 권한을 그룹에 주고 뺀 것은 양쪽에 다 나옵니다.
//   groupId      : 이 그룹의 기록만. 모두 보려면 null
//   permissionId : 이 권한의 기록만. 모두 보려면 null
import { useEffect, useState } from 'react';
import { getPermissionChanges } from '../api.js';
import { useServerWork } from '../useServerWork.js';
import Panel, { countOf } from './Panel.jsx';
import PermissionChangeTable from './PermissionChangeTable.jsx';

const PAGE_SIZE = 100;

export default function ChangeHistory({ kind, groupId, permissionId }) {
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
    const found = await getPermissionChanges(kind, groupId, permissionId, beforeId, PAGE_SIZE);
    setChanges(loaded.concat(found));
    setHasMore(found.length === PAGE_SIZE);
  }

  return (
    <Panel title="변경 기록" countText={countOf(changes, hasMore)} description="최근 것이 위입니다. 고치거나 지울 수 없습니다."
           actions={<button className="secondary-button" disabled={loading} onClick={() => run(() => load([]))}>새로고침</button>}>
      {errorMessage && <p className="error-message">{errorMessage}</p>}
      <PermissionChangeTable changes={changes} />
      {hasMore && <button className="secondary-button more-button" onClick={() => run(() => load(changes))} disabled={loading}>더 보기</button>}
    </Panel>
  );
}
