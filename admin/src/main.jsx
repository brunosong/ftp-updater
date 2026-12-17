// 시작점: index.html 의 <div id="root"> 안에 App 화면을 그립니다.
// 건드릴 일은 거의 없습니다. 화면은 App.jsx 부터 보세요.
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import App from './App.jsx';
import './styles.css';

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
