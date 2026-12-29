// Vite 설정 (개발 서버와 빌드). 건드릴 일은 거의 없습니다.
//
//   npm run dev   → http://localhost:18091 에서 관리자 페이지가 열립니다.
//   /api/admin/users, /api/admin/permission, /api/admin/event-targets 등으로 시작하는 요청은 관리자 서버(http://localhost:18092)로,
//   나머지 /api 요청은 API 서버(http://localhost:18090)로 넘겨줍니다. (proxy)
//   그래서 화면 코드에서는 서버 주소 없이 "/api/..." 라고만 쓰면 됩니다.
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 18091,
    proxy: {
      '/api/admin/permission': 'http://localhost:18092', // 사용자 그룹, 폴더 권한, 변경 기록
      '/api/admin/event-targets': 'http://localhost:18092', // 이벤트 보낼 곳, 못 보낸·보낸 이벤트
      '/api/admin/event-target-changes': 'http://localhost:18092', // (시험 보내기 event-target-tests 는 API 서버로)
      '/api/admin/users': 'http://localhost:18092', // 위에 적은 것이 먼저라서 '/api' 보다 위에 둡니다
      '/api': 'http://localhost:18090',
    },
  },
});
