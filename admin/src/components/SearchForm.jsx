// 기록 검색 조건 칸들. [검색]을 누르면 onSearch(조건)를 부릅니다.
// 기간은 꼭 있어야 하고 최대 한 달(31일)입니다. 처음에는 오늘까지 한 달. 비워 둔 다른 칸은 "전체"입니다.
// 날짜는 이 브라우저 시간대로 고르고, 서버에는 UTC 시각으로 바꿔서 보냅니다.
import { useEffect, useState } from 'react';
import { ACTIONS, countDays, localDateText, localDateToUtc } from '../format.js';

// 한 번에 검색할 수 있는 가장 긴 기간. 서버도 같은 기준으로 확인합니다.
const MAX_SEARCH_DAYS = 31;

export default function SearchForm({ onSearch, disabled }) {
  const [username, setUsername] = useState('');
  const [folderPath, setFolderPath] = useState('');
  const [fileName, setFileName] = useState('');
  const [action, setAction] = useState('');
  const [from, setFrom] = useState(localDateText(MAX_SEARCH_DAYS - 1));
  const [to, setTo] = useState(localDateText(0));

  const [periodProblem, setPeriodProblem] = useState(''); // 기간이 잘못됐을 때 보여줄 글자

  // 화면이 처음 열리면 최근 한 달을 바로 검색합니다.
  useEffect(() => {
    submit();
  }, []);

  function handleSubmit(event) {
    event.preventDefault(); // 브라우저가 페이지를 새로 불러오지 않게
    submit();
  }

  function submit() {
    const problem = findPeriodProblem();
    setPeriodProblem(problem);
    if (problem !== '') {
      return;
    }
    onSearch({
      username: username.trim(),
      folderPath: folderPath.trim(),
      fileName: fileName.trim(),
      action: action,
      from: localDateToUtc(from, 0),
      to: localDateToUtc(to, 1), // 끝 날짜 하루도 포함되게 "다음날 0시 전까지"
    });
  }

  /** 기간이 잘못됐으면 알려줄 글자, 괜찮으면 '' */
  function findPeriodProblem() {
    if (from === '' || to === '') {
      return '시작 날짜와 끝 날짜를 모두 골라 주세요.';
    }
    const days = countDays(from, to);
    if (days < 1) {
      return '시작 날짜가 끝 날짜보다 늦습니다.';
    }
    if (days > MAX_SEARCH_DAYS) {
      return '기간은 최대 한 달(31일)입니다. 지금 고른 기간은 ' + days + '일입니다.';
    }
    return '';
  }

  return (
    <form className="search-form" onSubmit={handleSubmit}>
      <label>
        작업
        <select value={action} onChange={(event) => setAction(event.target.value)}>
          <option value="">전체</option>
          {ACTIONS.map((item) => (
            <option key={item.value} value={item.value}>{item.label}</option>
          ))}
        </select>
      </label>

      <label>
        한 사람 (아이디)
        <input value={username} onChange={(event) => setUsername(event.target.value)} placeholder="전체" />
      </label>

      <label>
        폴더 (하위 폴더 포함)
        <input value={folderPath} onChange={(event) => setFolderPath(event.target.value)} placeholder="예: /images" />
      </label>

      <label>
        파일 이름 (일부)
        <input value={fileName} onChange={(event) => setFileName(event.target.value)} placeholder="예: banner" />
      </label>

      <label>
        시작 날짜
        <input type="date" value={from} onChange={(event) => setFrom(event.target.value)} />
      </label>

      <label>
        끝 날짜 (최대 한 달)
        <input type="date" value={to} onChange={(event) => setTo(event.target.value)} />
      </label>

      <button type="submit" disabled={disabled}>검색</button>
      {periodProblem !== '' && <span className="period-problem">{periodProblem}</span>}
    </form>
  );
}
