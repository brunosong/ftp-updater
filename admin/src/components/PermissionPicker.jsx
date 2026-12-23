// 그룹이 가질 폴더 권한을 고르는 칸. 오른쪽에 열립니다. (사용자 그룹 화면의 [폴더 권한 선택])
// 체크하면 onGrant(권한), 끄면 onRevoke(권한)을 부릅니다. 바로 저장됩니다.
//   grantedPermissions : 지금 그룹이 가진 권한들
import { useEffect, useState } from 'react';
import { getPermissions } from '../api.js';

const PAGE_SIZE = 100;

export default function PermissionPicker({ groupName, grantedPermissions, saving, onGrant, onRevoke, onClose }) {
  const [permissions, setPermissions] = useState([]); // 고를 수 있는 권한들
  const [hasMore, setHasMore] = useState(false);
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState('');

  // 칸이 처음 열릴 때 한 번 실행
  useEffect(() => {
    load([]);
  }, []);

  /** 지금까지 불러온 것(loaded)의 마지막 권한 다음부터 불러와 아래에 붙입니다. 비어 있으면 처음부터 */
  async function load(loaded) {
    const afterName = loaded.length === 0 ? null : loaded[loaded.length - 1].name;
    setLoading(true);
    setErrorMessage('');
    try {
      const found = await getPermissions(afterName, PAGE_SIZE);
      setPermissions(loaded.concat(found));
      setHasMore(found.length === PAGE_SIZE);
    } catch (error) {
      setErrorMessage(error.message);
    } finally {
      setLoading(false);
    }
  }

  function isGranted(permission) {
    return grantedPermissions.some((granted) => granted.id === permission.id);
  }

  function handleChange(permission, checked) {
    if (checked) {
      onGrant(permission);
    } else {
      onRevoke(permission);
    }
  }

  return (
    <section className="side-panel">
      <div className="card-header">
        <h2>{groupName} 이(가) 가질 폴더 권한</h2>
        <button className="secondary-button" onClick={onClose}>닫기</button>
      </div>
      <p className="help-text">체크하면 바로 저장되고, 이 그룹 사람들의 다음 요청부터 적용됩니다. 여러 권한을 가지면 합쳐집니다.</p>

      {errorMessage && <p className="error-message">{errorMessage}</p>}
      {permissions.length === 0 && !loading && (
        <p className="center-message">폴더 권한이 없습니다. <a href="#permissions">폴더 권한</a>에서 먼저 만드세요.</p>
      )}
      <div className="check-list">
        {permissions.map((permission) => (
          <label key={permission.id}>
            <input type="checkbox" checked={isGranted(permission)} disabled={saving}
                   onChange={(event) => handleChange(permission, event.target.checked)} />
            {permission.name}
          </label>
        ))}
      </div>
      <footer className="bottom-bar">
        <span>{loading ? '불러오는 중...' : grantedPermissions.length + '개를 가짐'}</span>
        {hasMore && <button className="secondary-button" onClick={() => load(permissions)} disabled={loading}>더 보기</button>}
      </footer>
    </section>
  );
}
