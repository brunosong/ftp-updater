// 저장소 점검 화면: 저장소(S3)와 파일 목록(DB)이 맞는지 봅니다.
//
//   맨 위   : 폴더 칸(비우면 저장소 전체), [초기 가져오기 시작] [대사 지금 시작] [새로고침]
//   가운데  : 최근 점검 작업 표                                (components/ScanTable.jsx)
//   맨 아래 : 고른 작업에서 찾은 어긋난 곳 표, [더 보기]       (components/MismatchTable.jsx)
//
// 초기 가져오기: 저장소에 이미 있던 파일을 목록에 넣습니다. 운영을 시작할 때 한 번. (올린 사람은 "기록 없음")
// 대사        : 이 프로그램을 거치지 않고 생기거나 사라지거나 바뀐 파일을 찾아 보여주기만 합니다. 목록은 고치지 않습니다.
//               일주일에 한 번(한국 일요일 새벽 2시) 서버가 저절로 시작합니다.
//
// 점검은 서버가 뒤에서 조금씩 하므로(파일이 많으면 며칠) 이 화면은 10초마다 진행 상황을 다시 불러옵니다.
import { useEffect, useState } from 'react';
import { getStorageMismatches, getStorageScans, startStorageScan } from '../api.js';
import { findMenuItem } from '../menu.js';
import PageHeader from '../components/PageHeader.jsx';
import ScanTable from '../components/ScanTable.jsx';
import MismatchTable from '../components/MismatchTable.jsx';

const MISMATCH_PAGE_SIZE = 100;
const REFRESH_MILLISECONDS = 10 * 1000;

export default function StorageScanPage() {
  const [scans, setScans] = useState([]);                    // 최근 점검 작업들
  const [selectedScan, setSelectedScan] = useState(null);    // 어긋난 곳을 보고 있는 작업
  const [mismatches, setMismatches] = useState([]);          // 고른 작업에서 찾은 어긋난 곳
  const [hasMoreMismatches, setHasMoreMismatches] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [folderPath, setFolderPath] = useState('');            // 점검할 폴더. 비우면 저장소 전체

  // 화면이 열리면 작업 목록을 불러오고, 그 뒤로 10초마다 다시 불러옵니다. 화면을 떠나면 멈춥니다.
  useEffect(() => {
    loadScans();
    const timer = setInterval(loadScans, REFRESH_MILLISECONDS);
    return () => clearInterval(timer);
  }, []);

  async function loadScans() {
    try {
      setScans(await getStorageScans());
    } catch (error) {
      setErrorMessage(error.message);
    }
  }

  /** [초기 가져오기 시작] / [대사 지금 시작] */
  async function start(kind) {
    const where = folderPath.trim() === '' ? '저장소 전체' : folderPath.trim() + ' 폴더 바로 안';
    const what = kind === 'IMPORT'
      ? '에서 목록에 없는 파일을 목록에 넣습니다. (올린 사람은 "기록 없음")'
      : '에서 저장소와 목록이 어긋난 곳을 찾습니다. 목록은 고치지 않습니다.';
    if (!window.confirm(where + what + ' 시작할까요?')) {
      return;
    }

    setLoading(true);
    setErrorMessage('');
    try {
      await startStorageScan(kind, folderPath.trim());
      await loadScans();
    } catch (error) {
      setErrorMessage(error.message);
    } finally {
      setLoading(false);
    }
  }

  /** 표의 [어긋난 곳 보기]: 그 작업의 어긋난 곳을 처음부터 불러옵니다. */
  async function selectScan(scan) {
    setSelectedScan(scan);
    const found = await loadMismatches(scan.id, null);
    if (found !== null) {
      setMismatches(found);
    }
  }

  /** [더 보기]: 지금 표의 마지막 줄 다음부터 불러와 아래에 붙입니다. */
  async function loadMoreMismatches() {
    const lastMismatch = mismatches[mismatches.length - 1];
    const found = await loadMismatches(selectedScan.id, lastMismatch.id);
    if (found !== null) {
      setMismatches(mismatches.concat(found));
    }
  }

  /** 서버에서 어긋난 곳을 불러옵니다. 실패하면 오류 메시지를 보여주고 null 을 돌려줍니다. */
  async function loadMismatches(scanId, afterId) {
    setLoading(true);
    setErrorMessage('');
    try {
      const found = await getStorageMismatches(scanId, afterId, MISMATCH_PAGE_SIZE);
      setHasMoreMismatches(found.length === MISMATCH_PAGE_SIZE);
      return found;
    } catch (error) {
      setErrorMessage(error.message);
      return null;
    } finally {
      setLoading(false);
    }
  }

  return (
    <>
      <PageHeader menuItem={findMenuItem('storage-scans')} />
      <section className="card scan-actions">
        <label className="field">
          폴더 (비우면 저장소 전체)
          <input value={folderPath} placeholder="예: /배포" onChange={(event) => setFolderPath(event.target.value)} />
        </label>
        <button onClick={() => start('RECONCILE')} disabled={loading}>대사 지금 시작</button>
        <button className="secondary-button" onClick={() => start('IMPORT')} disabled={loading}>초기 가져오기 시작</button>
        <button className="secondary-button" onClick={loadScans} disabled={loading}>새로고침</button>
        <span className="help-text">
          대사는 일주일에 한 번(기본: 한국 시간 일요일 새벽 2시) 저절로 돕니다. 저장소 전체는 파일이 많으면 며칠 걸릴 수 있고, 그동안에도 폴더 하나는 따로 할 수 있습니다.
        </span>
      </section>

      {errorMessage && <p className="error-message">{errorMessage}</p>}

      <section className="card">
        <div className="card-header"><h2>최근 점검</h2></div>
        <ScanTable scans={scans} selectedScanId={selectedScan ? selectedScan.id : null} onSelect={selectScan} />
      </section>

      {selectedScan && (
        <section className="card">
          <div className="card-header">
            <h2>점검 #{selectedScan.id} 에서 찾은 어긋난 곳</h2>
            <span className="help-text">한 작업에 10만 개까지만 저장하고, 30일이 지나면 지웁니다</span>
          </div>
          <MismatchTable mismatches={mismatches} />
          <footer className="bottom-bar">
            <span>{loading ? '불러오는 중...' : mismatches.length + '건 표시'}</span>
            {hasMoreMismatches && (
              <button className="secondary-button" onClick={loadMoreMismatches} disabled={loading}>더 보기</button>
            )}
          </footer>
        </section>
      )}
    </>
  );
}
