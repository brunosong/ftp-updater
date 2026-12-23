// 폴더 권한에 폴더를 추가하거나, 든 폴더에서 할 수 있는 일을 수정하는 칸. 오른쪽에 열립니다.
//   folder  : 수정할 폴더. null 이면 추가 (이때만 폴더를 고름)
//   folders : 이미 권한에 든 폴더들. 추가하면서 이미 든 폴더를 고르면 알려줍니다.
// [저장]을 누르면 onSave(폴더 경로, 올리기, 옮기기·삭제)를 부릅니다.
import { useState } from 'react';
import FolderPicker from './FolderPicker.jsx';

export default function PermissionFolderForm({ folder, folders, saving, errorMessage, onSave, onClose }) {
  const [folderPath, setFolderPath] = useState(folder ? folder.folderPath : '');
  const [canUpload, setCanUpload] = useState(folder ? folder.canUpload : false);
  const [canChange, setCanChange] = useState(folder ? folder.canChange : false);

  const alreadyIn = folder === null && folders.some((other) => other.folderPath === folderPath.trim());

  function handleSubmit(event) {
    event.preventDefault(); // 페이지가 새로고침되지 않게
    onSave(folderPath.trim(), canUpload, canChange);
  }

  return (
    <section className="side-panel">
      <div className="card-header">
        <h2>{folder ? '폴더 수정' : '폴더 추가'}</h2>
        <button className="secondary-button" onClick={onClose}>닫기</button>
      </div>
      {errorMessage && <p className="error-message">{errorMessage}</p>}

      <form className="panel-form" onSubmit={handleSubmit}>
        <h3>폴더</h3>
        {folder && <p>{folder.folderPath} <span className="sub-text">(다른 폴더로 바꾸려면 삭제하고 새로 추가하세요)</span></p>}
        {folder === null && (
          <>
            <input value={folderPath} placeholder="아래에서 고르거나 직접 적기 (예: /images)"
                   onChange={(event) => setFolderPath(event.target.value)} />
            <FolderPicker onPick={setFolderPath} />
          </>
        )}

        <h3>할 수 있는 일 (아래 폴더에도 똑같이)</h3>
        <div className="check-list">
          <label><input type="checkbox" checked disabled /> 보기·내려받기 (언제나 됨)</label>
          <label>
            <input type="checkbox" checked={canUpload} onChange={(event) => setCanUpload(event.target.checked)} />
            올리기 (덮어쓰기 포함)
          </label>
          <label>
            <input type="checkbox" checked={canChange} onChange={(event) => setCanChange(event.target.checked)} />
            옮기기·삭제
          </label>
        </div>

        {alreadyIn && <p className="folder-missing">이미 이 권한에 든 폴더입니다. 표에서 체크하고 [수정]을 누르세요.</p>}
        <button type="submit" disabled={saving || folderPath.trim() === '' || alreadyIn}>저장</button>
      </form>
    </section>
  );
}
