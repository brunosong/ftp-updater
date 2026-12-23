// 목록에서 여러 개를 골라 넣는 칸. 오른쪽에 열립니다. (그룹에 사용자·폴더 권한 넣기, 사용자를 그룹에 넣기, 권한을 그룹에 주기)
//   title, addLabel : 칸의 제목, 넣는 단추의 글자
//   loadPage        : (마지막 줄 또는 null, 찾는 글자) => 다음 줄들. 서버에서 PAGE_SIZE 개씩 나눠 불러옵니다.
//   searchLabel     : 찾기 칸에 흐리게 보이는 글자. 없으면 찾기 칸이 없음
//   keyName, columns: 표의 모양 (SelectTable.jsx)
//   existingKeys    : 이미 들어 있는 것들. 목록에서 뺍니다.
//   onAdd           : [넣기]를 누르면 고른 것들의 keyName 값을 넣어 부름. 성공하면 true 를 돌려주고, 그러면 칸을 닫습니다.
import { useEffect, useState } from 'react';
import { useServerWork } from '../useServerWork.js';
import SelectTable from './SelectTable.jsx';

export const PAGE_SIZE = 100;

export default function AddPanel({ title, addLabel, loadPage, searchLabel, keyName, columns, existingKeys, saving, errorMessage,
                                   onAdd, onClose }) {
  const [searchText, setSearchText] = useState('');
  const [items, setItems] = useState([]);
  const [hasMore, setHasMore] = useState(false);
  const [selectedKeys, setSelectedKeys] = useState([]);
  const work = useServerWork();

  // 칸이 처음 열릴 때 한 번 실행
  useEffect(() => {
    work.run(loadFirst);
  }, []);

  async function loadFirst() {
    const found = await loadPage(null, searchText.trim());
    setItems(found);
    setHasMore(found.length === PAGE_SIZE);
    setSelectedKeys([]);
  }

  async function loadMore() {
    const found = await loadPage(items[items.length - 1], '');
    setItems(items.concat(found));
    setHasMore(found.length === PAGE_SIZE);
  }

  function handleSearch(event) {
    event.preventDefault(); // 페이지가 새로고침되지 않게
    work.run(loadFirst);
  }

  async function handleAdd() {
    const added = await onAdd(selectedKeys);
    if (added) {
      onClose();
    }
  }

  const choices = items.filter((item) => !existingKeys.includes(item[keyName]));

  return (
    <section className="side-panel">
      <div className="card-header">
        <h2>{title}</h2>
        <button className="secondary-button" onClick={onClose}>닫기</button>
      </div>

      {searchLabel && (
        <form className="inline-form" onSubmit={handleSearch}>
          <input value={searchText} placeholder={searchLabel} onChange={(event) => setSearchText(event.target.value)} />
          <button type="submit" className="secondary-button" disabled={work.loading}>찾기</button>
        </form>
      )}

      {work.errorMessage && <p className="error-message">{work.errorMessage}</p>}
      {errorMessage && <p className="error-message">{errorMessage}</p>}
      <SelectTable items={choices} keyName={keyName} columns={columns} selectedKeys={selectedKeys} onSelect={setSelectedKeys}
                   emptyText={work.loading ? '불러오는 중...' : '더 넣을 수 있는 것이 없습니다.'} />
      {hasMore && <button className="secondary-button" disabled={work.loading} onClick={() => work.run(loadMore)}>더 보기</button>}

      <footer className="side-panel-footer">
        <span>{selectedKeys.length}개 선택함</span>
        <button disabled={saving || selectedKeys.length === 0} onClick={handleAdd}>{addLabel}</button>
      </footer>
    </section>
  );
}
