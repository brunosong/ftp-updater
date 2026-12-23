// 고른 그룹이 가진 폴더 권한 표. [폴더 권한 선택]을 누르면 고르는 칸이 오른쪽에 열립니다. (PermissionPicker.jsx)
// 권한 이름을 누르면 폴더 권한 화면에서 그 권한의 폴더를 봅니다.
import { useState } from 'react';
import PermissionPicker from './PermissionPicker.jsx';

export default function GroupPermissions({ groupName, permissions, loading, onGrant, onRevoke, onOpenPermission }) {
  const [picking, setPicking] = useState(false); // 권한을 고르는 칸을 열었는지

  return (
    <section>
      <div className="inline-form">
        <button onClick={() => setPicking(true)}>폴더 권한 선택</button>
      </div>
      {picking && (
        <PermissionPicker groupName={groupName} grantedPermissions={permissions} saving={loading}
                          onGrant={onGrant} onRevoke={onRevoke} onClose={() => setPicking(false)} />
      )}

      {permissions.length === 0 && <p className="center-message">가진 폴더 권한이 없습니다. 이 그룹으로는 아무 폴더도 쓸 수 없습니다.</p>}
      {permissions.length > 0 && (
        <table className="record-table">
          <thead>
            <tr>
              <th>폴더 권한</th>
              <th>올릴 때 쓸 수 있는 접속</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {permissions.map((permission) => (
              <tr key={permission.id}>
                <td><a href="#permissions" onClick={() => onOpenPermission(permission)}>{permission.name}</a></td>
                <td>{uploadModesText(permission)}</td>
                <td>
                  <button className="link-button" disabled={loading} onClick={() => onRevoke(permission)}>빼기</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}

function uploadModesText(permission) {
  if (permission.allowNormal && permission.allowTranscoding) {
    return '일반, 트랜스코딩';
  }
  if (permission.allowNormal) {
    return '일반';
  }
  if (permission.allowTranscoding) {
    return '트랜스코딩';
  }
  return '없음 (올릴 수 없음)';
}
