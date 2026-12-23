// 계정 상태 표시: 사용 중 / 비활성 (로그인 못 함)
export default function UserStatus({ enabled }) {
  return (
    <span className={enabled ? 'user-status user-enabled' : 'user-status user-disabled'}>
      {enabled ? '사용 중' : '비활성'}
    </span>
  );
}
