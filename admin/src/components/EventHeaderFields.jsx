// 보낼 곳 설정 칸(EventTargetForm.jsx) 안의 헤더 목록. 인증 키를 여기에 적습니다.
//   headers      : [{ name, value, secret }]. 바뀌면 onChange(새 목록)을 부릅니다.
//   savedHeaders : 서버에 저장되어 있는 헤더. 비밀 값은 다시 볼 수 없어서 value 가 null 입니다.
// value 를 null 로 보내면 서버는 저장된 비밀 값을 그대로 둡니다.
export default function EventHeaderFields({ headers, savedHeaders, onChange }) {

  /** index 번째 헤더의 칸 하나를 바꿉니다. */
  function change(index, name, value) {
    const changed = headers.slice(); // 복사해서 바꿔야 화면이 다시 그려짐
    changed[index] = { ...headers[index], [name]: value };
    onChange(changed);
  }

  function remove(index) {
    onChange(headers.filter((header, position) => position !== index));
  }

  /** 이 이름으로 저장된 비밀 값이 있어서 비워 두어도 되는지 */
  function hasSavedSecret(header) {
    return header.secret && savedHeaders.some((saved) => saved.name === header.name && saved.secret);
  }

  return (
    <div className="header-fields">
      {headers.map((header, index) => (
        <div key={index} className="header-row">
          <input aria-label="헤더 이름" value={header.name} placeholder="이름 (예: Authorization)"
                 onChange={(event) => change(index, 'name', event.target.value.trim())} />
          <input aria-label="헤더 값" value={header.value || ''} type={header.secret ? 'password' : 'text'} autoComplete="off"
                 placeholder={hasSavedSecret(header) ? '저장됨. 바꿀 때만 적기' : '값'}
                 onChange={(event) => change(index, 'value', event.target.value === '' ? null : event.target.value)} />
          <label><input type="checkbox" checked={header.secret} onChange={(event) => change(index, 'secret', event.target.checked)} /> 비밀</label>
          <button type="button" className="link-button danger-text" onClick={() => remove(index)}>삭제</button>
        </div>
      ))}
      <button type="button" className="secondary-button" onClick={() => onChange(headers.concat([{ name: '', value: null, secret: true }]))}>헤더 추가</button>
      <p className="help-text">[비밀]을 체크하면 암호화해서 저장하고, 저장한 뒤에는 아무도 다시 볼 수 없습니다.</p>
    </div>
  );
}
