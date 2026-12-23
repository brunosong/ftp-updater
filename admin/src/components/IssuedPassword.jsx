// 방금 만든 임시 비밀번호 알림. 비밀번호는 이때만 볼 수 있습니다.
//   issued : { user, temporaryPassword }
export default function IssuedPassword({ issued, children, onClose }) {
  return (
    <section className="issued-password">
      <p>
        <b>{issued.user.displayName} ({issued.user.username})</b> 의 임시 비밀번호: <code>{issued.temporaryPassword}</code>
      </p>
      <p>지금만 볼 수 있습니다. 본인에게 전한 뒤 닫으세요. (잃어버리면 다시 초기화)</p>
      {children}
      <button className="secondary-button" onClick={onClose}>닫기</button>
    </section>
  );
}
