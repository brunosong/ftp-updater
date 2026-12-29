// 보낼 곳의 상태 표시: 켜짐 / 꺼짐 (쌓기만 함)
export default function EventTargetStatus({ enabled }) {
  return (
    <span className={enabled ? 'user-status user-enabled' : 'user-status user-disabled'}>
      {enabled ? '켜짐' : '꺼짐'}
    </span>
  );
}
