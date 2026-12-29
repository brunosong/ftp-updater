// 되돌리기 어려운 일을 하기 전에 한 번 더 묻는 창. 화면 가운데에 뜹니다.
//   question : { title, message, confirmLabel, onConfirm }. null 이면 보이지 않습니다.
//              safe: true 를 더하면 빨간 단추 대신 보통 단추 (켜기처럼 되돌릴 수 있는 일)
export default function ConfirmDialog({ question, onClose }) {
  if (question === null) {
    return null;
  }

  function handleConfirm() {
    onClose();
    question.onConfirm();
  }

  return (
    <div className="dialog-back">
      <section className="dialog" role="alertdialog" aria-modal="true" aria-label={question.title}>
        <h2>{question.title}</h2>
        <p>{question.message}</p>
        <div className="actions">
          <button className="secondary-button" autoFocus onClick={onClose}>취소</button>
          <button className={question.safe ? '' : 'danger-fill-button'} onClick={handleConfirm}>{question.confirmLabel}</button>
        </div>
      </section>
    </div>
  );
}
