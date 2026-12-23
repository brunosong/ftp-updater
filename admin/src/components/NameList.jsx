// 왼쪽의 이름 목록과 새로 만드는 칸. 사용자 그룹 화면과 폴더 권한 화면이 같이 씁니다.
//   items    : { id, name } 들. 누르면 onSelect(고른 것)을 부릅니다.
//   newLabel : 새로 만드는 칸에 흐리게 보이는 글자. [만들기]를 누르면 onCreate(이름)을 부릅니다.
import { useState } from 'react';

export default function NameList({ items, selectedId, newLabel, emptyText, loading, hasMore, onLoadMore, onSelect, onCreate }) {
  const [name, setName] = useState('');

  async function handleSubmit(event) {
    event.preventDefault(); // 페이지가 새로고침되지 않게
    const created = await onCreate(name.trim());
    if (created) {
      setName('');
    }
  }

  return (
    <section className="card name-list">
      <form className="inline-form" onSubmit={handleSubmit}>
        <input value={name} placeholder={newLabel} onChange={(event) => setName(event.target.value)} />
        <button type="submit" disabled={loading}>만들기</button>
      </form>
      {items.length === 0 && !loading && <p className="center-message">{emptyText}</p>}
      {items.map((item) => (
        <button key={item.id} disabled={loading} onClick={() => onSelect(item)}
                className={item.id === selectedId ? 'name-button current' : 'name-button'}>
          {item.name}
        </button>
      ))}
      {hasMore && <button className="secondary-button" onClick={onLoadMore} disabled={loading}>더 보기</button>}
    </section>
  );
}
