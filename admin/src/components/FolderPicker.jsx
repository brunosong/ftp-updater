// 서버의 폴더를 한 단계씩 열어 보며 고르는 목록. 폴더를 누르면 그 폴더를 고르고(onPick) 그 아래 폴더를 보여줍니다.
// 폴더가 아주 많을 수 있어서 한 폴더의 바로 아래만, 100개씩 불러옵니다.
import { useEffect, useState } from 'react';
import { getChildFolders } from '../api.js';

const PAGE_SIZE = 100;

export default function FolderPicker({ onPick }) {
  const [currentPath, setCurrentPath] = useState('/'); // 지금 열어 본 폴더
  const [childPaths, setChildPaths] = useState([]);    // 그 바로 아래 폴더들의 전체 경로
  const [hasMore, setHasMore] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  // 칸이 처음 열릴 때 한 번 실행
  useEffect(() => {
    load('/', []);
  }, []);

  /** path 바로 아래 폴더를 불러옵니다. loaded 가 있으면 그 다음부터 불러와 아래에 붙입니다. */
  async function load(path, loaded) {
    const afterPath = loaded.length === 0 ? null : loaded[loaded.length - 1];
    setLoading(true);
    setErrorMessage('');
    try {
      const found = await getChildFolders(path, afterPath, PAGE_SIZE);
      setCurrentPath(path);
      setChildPaths(loaded.concat(found));
      setHasMore(found.length === PAGE_SIZE);
    } catch (error) {
      setErrorMessage(error.message);
    } finally {
      setLoading(false);
    }
  }

  function pick(path) {
    onPick(path);
    load(path, []);
  }

  return (
    <div className="folder-picker">
      <div className="folder-picker-top">
        <button type="button" className="link-button" disabled={loading} onClick={() => pick('/')}>맨 위 (전체)</button>
        {currentPath !== '/' &&
          <button type="button" className="link-button" disabled={loading} onClick={() => pick(parentOf(currentPath))}>위 폴더로</button>}
        <span className="long-text">{currentPath}</span>
      </div>
      {errorMessage && <p className="error-message">{errorMessage}</p>}
      {childPaths.length === 0 && !loading && <p className="help-text">아래 폴더가 없습니다.</p>}
      {childPaths.map((path) => (
        <button type="button" key={path} className="name-button" disabled={loading} onClick={() => pick(path)}>
          {path.substring(path.lastIndexOf('/') + 1)}
        </button>
      ))}
      {hasMore && <button type="button" className="secondary-button" disabled={loading}
                          onClick={() => load(currentPath, childPaths)}>더 보기</button>}
    </div>
  );
}

/** '/images/2026' → '/images', '/images' → '/' */
function parentOf(path) {
  const parent = path.substring(0, path.lastIndexOf('/'));
  return parent === '' ? '/' : parent;
}
