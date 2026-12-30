// 지금 설정대로면 실제로 어떤 요청이 나가는지 예시 파일로 보여줍니다. 보내지는 않습니다.
//   settings : 보낼 곳 설정 (저장하기 전, 적고 있는 중인 것도 됨)
// 빈칸을 채우는 규칙은 format.js 의 fillEventBlanks 에 있습니다.
import { useState } from 'react';
import { fillEventBlanks, findUnknownBlank } from '../format.js';

export default function EventPreview({ settings }) {
  const [action, setAction] = useState('NEW'); // 어떤 작업을 했을 때의 예시인지

  const hasBody = settings.bodyType !== 'NONE';
  const bodyTemplate = settings.bodyTemplate || '';
  const url = fillEventBlanks(settings.url, action, 'URL');
  const body = hasBody ? fillEventBlanks(bodyTemplate, action, settings.bodyType) : '';
  const problem = findProblem(settings, bodyTemplate, body);

  return (
    <div className="event-preview">
      <label className="field">
        이 작업을 했을 때
        <select value={action} onChange={(event) => setAction(event.target.value)}>
          <option value="NEW">새로 올림</option>
          <option value="OVERWRITE">덮어씀</option>
          <option value="MOVE">옮김</option>
          <option value="DELETE">삭제</option>
        </select>
      </label>
      <pre>{[settings.httpMethod + ' ' + url, ...headerLines(settings), '', hasBody ? body : '(본문 없음)'].join('\n')}</pre>
      {problem && <p className="folder-missing">{problem}</p>}
      <p className="help-text">값은 예시입니다. 실제로는 그때의 파일, 사람, 시각이 들어갑니다.</p>
    </div>
  );
}

/** 함께 나가는 헤더. 비밀 값은 가립니다. */
function headerLines(settings) {
  const lines = [];
  const hasOwnContentType = settings.headers.some((header) => header.name.trim().toLowerCase() === 'content-type');
  if (settings.bodyType === 'JSON' && !hasOwnContentType) {
    lines.push('Content-Type: application/json; charset=utf-8');
  }
  if (settings.bodyType === 'FORM' && !hasOwnContentType) {
    lines.push('Content-Type: application/x-www-form-urlencoded; charset=utf-8');
  }
  for (const header of settings.headers) {
    lines.push(header.name + ': ' + (header.secret ? '●●●●●●' : header.value));
  }
  lines.push('X-Event-Id: ' + fillEventBlanks('{{이벤트번호}}', 'NEW', 'URL'));
  return lines;
}

/** 이대로는 저장할 수 없는 까닭. 없으면 null. 마지막 확인은 저장할 때 서버가 합니다. */
function findProblem(settings, bodyTemplate, body) {
  const unknown = findUnknownBlank(settings.url) || (settings.bodyType !== 'NONE' && findUnknownBlank(bodyTemplate));
  if (unknown) {
    return '모르는 빈칸이 있습니다: ' + unknown;
  }
  if (settings.bodyType === 'JSON') {
    try {
      JSON.parse(body);
    } catch {
      return '올바른 JSON 이 아닙니다. 쉼표와 따옴표를 확인하세요. 빈칸은 {{크기}} 말고는 따옴표 안에 넣어야 합니다.';
    }
  }
  return null;
}
