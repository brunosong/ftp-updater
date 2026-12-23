// 고른 폴더 권한에 든 폴더 표. [폴더 추가]와 줄마다 있는 [수정]을 누르면 오른쪽에 칸이 열립니다. (PermissionFolderForm.jsx)
import { useState } from 'react';
import PermissionFolderForm from './PermissionFolderForm.jsx';

export default function PermissionFolders({ folders, loading, errorMessage, hasMore, onLoadMore, onSave, onRemove }) {
  const [formOpen, setFormOpen] = useState(false);
  const [editingFolder, setEditingFolder] = useState(null); // 수정하는 폴더. null 이면 새로 추가

  function openForm(folder) {
    setEditingFolder(folder);
    setFormOpen(true);
  }

  /** 저장되면 칸을 닫습니다. 실패하면 오류를 볼 수 있게 열어 둡니다. */
  async function handleSave(folderPath, canUpload, canChange) {
    const saved = await onSave(folderPath, canUpload, canChange);
    if (saved) {
      setFormOpen(false);
    }
  }

  return (
    <section>
      <div className="inline-form">
        <button onClick={() => openForm(null)}>폴더 추가</button>
      </div>
      {formOpen && (
        <PermissionFolderForm key={editingFolder ? editingFolder.folderPath : 'new'} folder={editingFolder} folders={folders}
                              saving={loading} errorMessage={errorMessage}
                              onSave={handleSave} onClose={() => setFormOpen(false)} />
      )}

      {folders.length === 0 && <p className="center-message">아직 폴더가 없습니다. [폴더 추가]를 눌러 넣으세요.</p>}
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
                <td>{folder.canUpload ? '됨' : '안 됨'}</td>
                <td>{folder.canChange ? '됨' : '안 됨'}</td>
                <td>
                  <button className="link-button" disabled={loading} onClick={() => openForm(folder)}>수정</button>
                  <button className="link-button danger-text" disabled={loading} onClick={() => onRemove(folder.folderPath)}>빼기</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {hasMore && <button className="secondary-button" onClick={onLoadMore} disabled={loading}>더 보기</button>}
    </section>
  );
}
