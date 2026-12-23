// 흰 상자 하나. 머리에 제목과 개수, 설명, 오른쪽에 단추들(actions)이 있고 그 아래가 내용입니다.
//   countText : 제목 옆 괄호 안의 개수. (예: '3', '100+') 없으면 안 보임
export default function Panel({ title, countText, description, actions, children }) {
  return (
    <section className="card">
      <div className="card-header">
        <div>
          <h2>{title} {countText && <span className="count">({countText})</span>}</h2>
          {description && <p className="help-text">{description}</p>}
        </div>
        <div className="actions">{actions}</div>
      </div>
      {children}
    </section>
  );
}

/** 제목 옆에 쓸 개수. 아직 더 있으면 "100+" (전체를 세지 않습니다) */
export function countOf(items, hasMore) {
  return items.length + (hasMore ? '+' : '');
}
