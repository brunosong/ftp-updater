// 고른 권한의 폴더에 올릴 때 쓸 수 있는 접속. 체크를 바꾸면 바로 저장됩니다.
// 둘 다 허용하면 사용자가 프로그램에서 고르고, 하나만 허용하면 그것으로만 올라갑니다.
export default function PermissionUploadModes({ permission, loading, onChange }) {
  return (
    <section>
      <p className="help-text">이 권한을 가진 사람들이 위의 폴더에 올릴 때 고를 수 있습니다. 체크를 바꾸면 바로 저장됩니다.</p>
      <div className="mode-choices">
        <label>
          <input type="checkbox" checked={permission.allowNormal} disabled={loading}
                 onChange={(event) => onChange(event.target.checked, permission.allowTranscoding)} />
          <span><b>일반</b><small>저장소로 바로 올라감. 동영상 변환 안 됨</small></span>
        </label>
        <label>
          <input type="checkbox" checked={permission.allowTranscoding} disabled={loading}
                 onChange={(event) => onChange(permission.allowNormal, event.target.checked)} />
          <span><b>트랜스코딩</b><small>서버를 거쳐 업체 FTP 로 올라감. 동영상 변환 됨</small></span>
        </label>
        {!permission.allowNormal && !permission.allowTranscoding &&
          <span className="folder-missing">둘 다 꺼져 있어서 이 권한으로는 올릴 수 없습니다.</span>}
      </div>
    </section>
  );
}
