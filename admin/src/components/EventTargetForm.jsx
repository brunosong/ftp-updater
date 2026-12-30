// 보낼 곳을 만들거나 설정을 바꾸는 칸. 오른쪽에 열립니다.
//   settings : 지금 설정. null 이면 새로 만들기
// [저장]을 누르면 onSave(새 설정)을 부릅니다. 실패하면 오류(errorMessage)를 보여주고 열어 둡니다.
// 빈칸 이름과 JSON 이 맞는지는 서버가 저장할 때 확인합니다.
import { useState } from 'react';
import { EVENT_BLANKS } from '../format.js';
import EventHeaderFields from './EventHeaderFields.jsx';
import EventPreview from './EventPreview.jsx';
import FolderPicker from './FolderPicker.jsx';

const NEW_SETTINGS = {
  name: '',
  folderPath: '/',
  onNew: true,
  onOverwrite: true,
  onMove: true,
  onDelete: true,
  httpMethod: 'POST',
  url: 'https://',
  bodyType: 'JSON',
  bodyTemplate: '{\n  "action": "{{작업}}",\n  "folder": "{{폴더}}",\n  "fromFolder": "{{이전폴더}}",\n  "fileName": "{{파일이름}}",\n  "size": {{크기}},\n  "user": "{{아이디}}",\n  "time": "{{시각}}"\n}',
  maxConcurrent: 100,
  headers: [],
};

export default function EventTargetForm({ settings, saving, errorMessage, onSave, onClose }) {
  const [form, setForm] = useState(settings || NEW_SETTINGS); // 칸들에 적힌 값 (서버에 보낼 모양 그대로)
  const [picking, setPicking] = useState(false);              // 폴더 고르는 목록을 열었는지

  /** 칸 하나를 바꿉니다. 나머지는 그대로 */
  function change(name, value) {
    setForm({ ...form, [name]: value });
  }

  function handleSubmit(event) {
    event.preventDefault(); // 페이지가 새로고침되지 않게
    onSave({
      ...form,
      name: form.name.trim(),
      folderPath: form.folderPath.trim(),
      url: form.url.trim(),
      maxConcurrent: Number(form.maxConcurrent),
      bodyTemplate: form.bodyType === 'NONE' ? null : form.bodyTemplate,
    });
  }

  const nothingChosen = !form.onNew && !form.onOverwrite && !form.onMove && !form.onDelete;

  return (
    <section className="side-panel">
      <div className="card-header">
        <h2>{settings ? '설정 수정' : '보낼 곳 추가'}</h2>
        <button className="secondary-button" onClick={onClose}>닫기</button>
      </div>

      <form className="panel-form" onSubmit={handleSubmit}>
        <label className="field">
          이름 (50자까지)
          <input value={form.name} autoFocus placeholder="예: 콘텐츠 관리 시스템" onChange={(event) => change('name', event.target.value)} />
        </label>

        <h3>언제</h3>
        <div className="check-row">
          <label><input type="checkbox" checked={form.onNew} onChange={(event) => change('onNew', event.target.checked)} /> 새로 올림</label>
          <label><input type="checkbox" checked={form.onOverwrite} onChange={(event) => change('onOverwrite', event.target.checked)} /> 덮어씀</label>
          <label><input type="checkbox" checked={form.onMove} onChange={(event) => change('onMove', event.target.checked)} /> 옮김</label>
          <label><input type="checkbox" checked={form.onDelete} onChange={(event) => change('onDelete', event.target.checked)} /> 삭제</label>
        </div>
        {nothingChosen && <p className="folder-missing">아무것도 고르지 않으면 이벤트가 새로 쌓이지 않습니다. 더 쓰지 않는 곳에 알맞습니다.</p>}
        <label className="field">
          폴더 (이 폴더와 그 아래. 전체는 /)
          <input value={form.folderPath} onChange={(event) => change('folderPath', event.target.value)} />
        </label>
        <button type="button" className="secondary-button" onClick={() => setPicking(!picking)}>{picking ? '폴더 목록 닫기' : '폴더 고르기'}</button>
        {picking && <FolderPicker onPick={(path) => change('folderPath', path)} />}

        <h3>어디로</h3>
        <div className="url-row">
          <select aria-label="보내는 방식" value={form.httpMethod} onChange={(event) => change('httpMethod', event.target.value)}>
            <option>POST</option>
            <option>PUT</option>
            <option>PATCH</option>
            <option>DELETE</option>
          </select>
          <input aria-label="주소" value={form.url} placeholder="https://cms.example.com/hook" onChange={(event) => change('url', event.target.value)} />
        </div>
        <p className="help-text">서버 설정(EVENT_ALLOWED_HOSTS)에 적힌 서버만 부를 수 있습니다. 인증 키는 주소가 아니라 아래 헤더에 적으세요.</p>
        <EventHeaderFields headers={form.headers} savedHeaders={settings ? settings.headers : []}
                           onChange={(headers) => change('headers', headers)} />

        <h3>어떤 모양으로</h3>
        <label className="field">
          본문 종류
          <select value={form.bodyType} onChange={(event) => change('bodyType', event.target.value)}>
            <option value="JSON">JSON</option>
            <option value="FORM">폼 (이름=값&amp;이름=값)</option>
            <option value="NONE">없음</option>
          </select>
        </label>
        {form.bodyType !== 'NONE' && (
          <label className="field">
            본문
            <textarea rows="11" spellCheck="false" value={form.bodyTemplate || ''} onChange={(event) => change('bodyTemplate', event.target.value)} />
          </label>
        )}
        <details className="blank-list">
          <summary>쓸 수 있는 빈칸 보기 (주소와 본문에 적으면 보낼 때 채워집니다)</summary>
          <dl>
            {EVENT_BLANKS.map((blank) => (
              <div key={blank.name}><dt>{'{{' + blank.name + '}}'}</dt><dd>{blank.example}</dd></div>
            ))}
          </dl>
        </details>

        <h3>실제로 나가는 모양 (예시)</h3>
        <EventPreview settings={form} />

        <label className="field">
          동시에 보내는 수 (1~500). 받는 쪽이 한꺼번에 몇 건까지 받을 수 있는지 물어보고 정하세요.
          <input type="number" min="1" max="500" value={form.maxConcurrent} onChange={(event) => change('maxConcurrent', event.target.value)} />
        </label>

        {errorMessage && <p className="error-message">{errorMessage}</p>}
        <button type="submit" disabled={saving || form.name.trim() === ''}>저장</button>
      </form>
    </section>
  );
}
