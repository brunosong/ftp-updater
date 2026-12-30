// 보낼 곳의 [설정] 탭: 언제, 어디로, 어떤 모양으로 보내는지 보여줍니다. 바꾸는 칸은 EventTargetForm.jsx
import { eventActionsText } from '../format.js';
import EventPreview from './EventPreview.jsx';
import Panel from './Panel.jsx';

const BODY_TYPE_LABELS = {
  NONE: '없음',
  JSON: 'JSON',
  FORM: '폼 (이름=값&이름=값)',
};

export default function EventTargetSettings({ settings }) {
  return (
    <Panel title="설정">
      <table className="record-table setting-table">
        <tbody>
          <tr><th>알릴 작업</th><td>{eventActionsText(settings)}</td></tr>
          <tr><th>폴더</th><td className="long-text">{settings.folderPath === '/' ? '/ (전체)' : settings.folderPath + ' 와 그 아래'}</td></tr>
          <tr><th>주소</th><td className="long-text">{settings.httpMethod} {settings.url}</td></tr>
          <tr>
            <th>헤더</th>
            <td className="long-text">
              {settings.headers.length === 0 && '없음'}
              {settings.headers.map((header) => (
                <div key={header.name}>{header.name}: {header.secret ? '●●●●●● (비밀)' : header.value}</div>
              ))}
            </td>
          </tr>
          <tr><th>본문 종류</th><td>{BODY_TYPE_LABELS[settings.bodyType]}</td></tr>
          {settings.bodyTemplate !== null && <tr><th>본문</th><td className="long-text"><pre>{settings.bodyTemplate}</pre></td></tr>}
          <tr><th>실제로 나가는<br />모양 (예시)</th><td className="long-text"><EventPreview settings={settings} /></td></tr>
          <tr><th>동시에 보내는 수</th><td>{settings.maxConcurrent}건까지</td></tr>
        </tbody>
      </table>
    </Panel>
  );
}
