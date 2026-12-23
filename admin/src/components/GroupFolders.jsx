// 고른 그룹에 허용한 폴더 표와, 폴더를 허용하는 칸.
// 폴더를 허용하면 보기·내려받기는 언제나 되고, 올리기와 옮기기·삭제는 체크한 것만 됩니다. 표의 체크를 바꾸면 바로 저장됩니다.
import { useState } from 'react';

export default function GroupFolders({ folders, loading, hasMore, onLoadMore, onAllow, onDisallow }) {
  const [folderPath, setFolderPath] = useState('');
  const [canUpload, setCanUpload] = useState(false);
  const [canChange, setCanChange] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault(); // 페이지가 새로고침되지 않게
    const allowed = await onAllow(folderPath.trim(), canUpload, canChange);
    if (allowed) {
      setFolderPath('');
      setCanUpload(false);
      setCanChange(false);
    }
  }

  return (
    <section>
      <h3 className="sub-title">쓸 수 있는 폴더</h3>
      <form className="inline-form" onSubmit={handleSubmit}>
        <input className="wide-input" value={folderPath} placeholder="예: /images (맨 위 전체는 /)"
               onChange={(event) => setFolderPath(event.target.value)} />
        <label>
          <input type="checkbox" checked={canUpload} onChange={(event) => setCanUpload(event.target.checked)} />
          올리기
        </label>
        <label>
          <input type="checkbox" checked={canChange} onChange={(event) => setCanChange(event.target.checked)} />
          옮기기·삭제
        </label>
        <button type="submit" disabled={loading}>폴더 허용</button>
      </form>

      {folders.length === 0 && <p className="center-message">허용한 폴더가 없습니다. 이 그룹으로는 아무 폴더도 쓸 수 없습니다.</p>}
      {folders.length > 0 && (
        <table className="record-table">
          <thead>
            <tr>
              <th>폴더 (아래 폴더 포함)</th>
              <th>보기·내려받기</th>
              <th>올리기 (덮어쓰기 포함)</th>
              <th>옮기기·삭제</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {folders.map((folder) => (
              <tr key={folder.folderPath}>
                <td className="long-text">
                  {folder.folderPath}
                  {!folder.folderExists && <span className="folder-missing"> 아직 없는 폴더입니다. 경로를 확인하세요.</span>}
                </td>
                <td>됨</td>
                <td>
                  <input type="checkbox" aria-label="올리기" checked={folder.canUpload} disabled={loading}
                         onChange={(event) => onAllow(folder.folderPath, event.target.checked, folder.canChange)} />
                </td>
                <td>
                  <input type="checkbox" aria-label="옮기기·삭제" checked={folder.canChange} disabled={loading}
                         onChange={(event) => onAllow(folder.folderPath, folder.canUpload, event.target.checked)} />
                </td>
                <td>
                  <button className="link-button" disabled={loading} onClick={() => onDisallow(folder.folderPath)}>빼기</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {hasMore && <button onClick={onLoadMore} disabled={loading}>더 보기</button>}
    </section>
  );
}
