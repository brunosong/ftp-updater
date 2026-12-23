// 그룹 목록. 사용자 그룹 화면과 폴더 권한 화면이 같이 씁니다. 그룹을 누르면 onSelect(그룹)을 부릅니다.
// onCreate 를 주면 새 그룹 칸도 보여주고, [만들기]를 누르면 onCreate(이름)을 부릅니다. (사용자 그룹 화면만 줍니다)
import { useState } from 'react';

export default function GroupList({ groups, selectedGroupId, loading, hasMore, onLoadMore, onSelect, onCreate }) {
  const [name, setName] = useState('');

  async function handleSubmit(event) {
    event.preventDefault(); // 페이지가 새로고침되지 않게
    const created = await onCreate(name.trim());
    if (created) {
      setName('');
    }
  }

  return (
    <section className="card group-list">
      {onCreate && (
        <form className="inline-form" onSubmit={handleSubmit}>
          <input value={name} placeholder="새 그룹 (예: 영상팀)" onChange={(event) => setName(event.target.value)} />
          <button type="submit" disabled={loading}>만들기</button>
        </form>
      )}
      {groups.length === 0 && <p className="center-message">그룹이 없습니다.</p>}
      {groups.map((group) => (
        <button key={group.id} disabled={loading} onClick={() => onSelect(group)}
                className={group.id === selectedGroupId ? 'group-button current' : 'group-button'}>
          {group.name}
        </button>
      ))}
      {hasMore && <button className="secondary-button" onClick={onLoadMore} disabled={loading}>더 보기</button>}
    </section>
  );
}
