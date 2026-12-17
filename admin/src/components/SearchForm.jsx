// 기록 검색 조건 칸들. [검색]을 누르면 onSearch(조건)를 부릅니다.
// 비워 둔 칸은 "전체"입니다.
// 날짜는 이 브라우저 시간대로 고르고, 서버에는 UTC 시각으로 바꿔서 보냅니다.
import { useState } from 'react';
import { ACTIONS, localDateToUtc } from '../format.js';

export default function SearchForm({ onSearch, disabled }) {
  const [username, setUsername] = useState('');
  const [folderPath, setFolderPath] = useState('');
  const [fileName, setFileName] = useState('');
  const [action, setAction] = useState('');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');

  function handleSubmit(event) {
    event.preventDefault(); // 브라우저가 페이지를 새로 불러오지 않게
    onSearch({
      username: username.trim(),
      folderPath: folderPath.trim(),
      fileName: fileName.trim(),
      action: action,
      from: dateToUtcOrEmpty(from, 0),
      to: dateToUtcOrEmpty(to, 1), // 끝 날짜 하루도 포함되게 "다음날 0시 전까지"
    });
  }

  function dateToUtcOrEmpty(dateText, daysToAdd) {
    if (dateText === '') {
      return '';
    }
    return localDateToUtc(dateText, daysToAdd);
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
        끝 날짜
        <input type="date" value={to} onChange={(event) => setTo(event.target.value)} />
      </label>

      <button type="submit" disabled={disabled}>검색</button>
    </form>
  );
}
