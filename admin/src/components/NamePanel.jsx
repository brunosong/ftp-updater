// 이름을 적는 칸. 오른쪽에 열립니다. 그룹이나 폴더 권한을 만들 때와 이름을 바꿀 때 씁니다.
//   [저장]을 누르면 onSave(이름)을 부릅니다. 실패하면 오류(errorMessage)를 보여주고 열어 둡니다.
import { useState } from 'react';

export default function NamePanel({ title, help, saveLabel, startName, saving, errorMessage, onSave, onClose }) {
  const [name, setName] = useState(startName);

  function handleSubmit(event) {
    event.preventDefault(); // 페이지가 새로고침되지 않게
    onSave(name.trim());
  }

  return (
    <section className="side-panel">
      <div className="card-header">
        <h2>{title}</h2>
        <button className="secondary-button" onClick={onClose}>닫기</button>
      </div>
      {errorMessage && <p className="error-message">{errorMessage}</p>}
      <form className="panel-form" onSubmit={handleSubmit}>
        <label className="field">
          이름 (50자까지)
          <input value={name} autoFocus onChange={(event) => setName(event.target.value)} />
        </label>
        <p className="help-text">{help}</p>
        <button type="submit" disabled={saving || name.trim() === ''}>{saveLabel}</button>
      </form>
    </section>
  );
}
