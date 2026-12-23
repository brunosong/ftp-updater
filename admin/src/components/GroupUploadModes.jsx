// 고른 그룹의 폴더에 올릴 때 쓸 수 있는 접속. 체크를 바꾸면 바로 저장됩니다.
// 둘 다 허용하면 사용자가 프로그램에서 고르고, 하나만 허용하면 그것으로만 올라갑니다.
export default function GroupUploadModes({ group, loading, onChange }) {
  return (
    <section>
      <h3 className="sub-title">올릴 때 쓸 수 있는 접속</h3>
      <div className="inline-form">
        <label>
          <input type="checkbox" checked={group.allowNormal} disabled={loading}
                 onChange={(event) => onChange(event.target.checked, group.allowTranscoding)} />
          일반 (동영상 변환 안 됨)
        </label>
        <label>
          <input type="checkbox" checked={group.allowTranscoding} disabled={loading}
                 onChange={(event) => onChange(group.allowNormal, event.target.checked)} />
          트랜스코딩 (동영상 변환 됨)
        </label>
        {!group.allowNormal && !group.allowTranscoding &&
          <span className="folder-missing">둘 다 꺼져 있어서 이 그룹으로는 올릴 수 없습니다.</span>}
      </div>
    </section>
  );
}
