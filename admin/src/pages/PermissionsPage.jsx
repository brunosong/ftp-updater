// 폴더 권한 화면: "이 폴더들에서 이 일을 해도 된다"에 이름을 붙여 만들어 둡니다. (예: 영상 폴더 올리기)
// 누가 쓸지는 여기서 정하지 않습니다. 사용자 그룹 화면(pages/GroupsPage.jsx)에서 그룹이 골라서 가집니다.
//
//   [폴더 권한] 탭 왼쪽   : 권한 목록, 새 권한 칸, [더 보기]       (components/NameList.jsx)
//                  오른쪽 : 이 권한을 가진 그룹
//                           폴더 표, [폴더 추가], [수정], [빼기]    (components/PermissionFolders.jsx, PermissionFolderForm.jsx)
//                           올릴 때 쓸 수 있는 접속                 (components/PermissionUploadModes.jsx)
//   [변경 기록] 탭 권한, 폴더, 접속을 바꾼 기록                     (components/ChangeHistory.jsx)
//
// 권한을 고치면 그 권한을 가진 모든 그룹 사람들의 다음 요청부터 바로 적용됩니다. (다시 로그인하지 않아도 됨)
import { useEffect, useState } from 'react';
import {
  changeUploadModes, createPermission, deletePermission, getGroupsWithPermission, getPermissionFolders, getPermissions,
  removePermissionFolder, renamePermission, savePermissionFolder,
} from '../api.js';
import ChangeHistory from '../components/ChangeHistory.jsx';
import NameList from '../components/NameList.jsx';
import PermissionFolders from '../components/PermissionFolders.jsx';
import PermissionUploadModes from '../components/PermissionUploadModes.jsx';
import Tabs from '../components/Tabs.jsx';

const PAGE_SIZE = 100;

const TABS = [
  { id: 'permissions', label: '폴더 권한' },
  { id: 'changes', label: '변경 기록' },
];

export default function PermissionsPage({ selectedPermission, onSelectPermission, onSelectGroup }) {
  const [tab, setTab] = useState('permissions'); // 지금 보는 탭 (TABS 의 id)
  const [permissions, setPermissions] = useState([]);
  const [hasMorePermissions, setHasMorePermissions] = useState(false);
  const [folders, setFolders] = useState([]);
  const [hasMoreFolders, setHasMoreFolders] = useState(false);
  const [groups, setGroups] = useState([]); // 고른 권한을 가진 그룹 (100개까지만)
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    run(async () => {
      await loadPermissions();
      if (selectedPermission !== null) {
        await loadDetail(selectedPermission);
      }
    });
  }, []);

  /** 서버를 부르는 일(work)을 합니다. 하는 동안 단추를 막고, 실패하면 오류를 보여주고 false 를 돌려줍니다. */
  async function run(work) {
    setLoading(true);
    setErrorMessage('');
    try {
      await work();
      return true;
    } catch (error) {
      setErrorMessage(error.message);
      return false;
    } finally {
      setLoading(false);
    }
  }

  // ───────── 불러오기 ─────────

  async function loadPermissions() {
    const found = await getPermissions(null, PAGE_SIZE);
    setPermissions(found);
    setHasMorePermissions(found.length === PAGE_SIZE);
  }

  /** 고른 권한의 폴더와, 그 권한을 가진 그룹 */
  async function loadDetail(permission) {
    await loadFolders(permission);
    setGroups(await getGroupsWithPermission(permission.id, PAGE_SIZE));
  }

  async function loadFolders(permission) {
    const found = await getPermissionFolders(permission.id, null, PAGE_SIZE);
    setFolders(found);
    setHasMoreFolders(found.length === PAGE_SIZE);
  }

  /** [더 보기]: 지금 목록의 마지막 줄 다음부터 불러와 아래에 붙입니다. */
  async function loadMorePermissions() {
    const found = await getPermissions(permissions[permissions.length - 1].name, PAGE_SIZE);
    setPermissions(permissions.concat(found));
    setHasMorePermissions(found.length === PAGE_SIZE);
  }

  async function loadMoreFolders() {
    const found = await getPermissionFolders(selectedPermission.id, folders[folders.length - 1].folderPath, PAGE_SIZE);
    setFolders(folders.concat(found));
    setHasMoreFolders(found.length === PAGE_SIZE);
  }

  // ───────── 권한 ─────────

  async function selectPermission(permission) {
    await loadDetail(permission);
    onSelectPermission(permission);
  }

  async function handleCreate(name) {
    return await run(async () => {
      const created = await createPermission(name);
      await loadPermissions();
      await selectPermission(created);
    });
  }

  function handleRename() {
    const newName = window.prompt('폴더 권한의 새 이름을 적어 주세요. 폴더와 그룹은 그대로입니다.', selectedPermission.name);
    if (newName === null) { // [취소]
      return;
    }
    run(async () => {
      onSelectPermission(await renamePermission(selectedPermission.id, newName.trim()));
      await loadPermissions(); // 이름순이라 자리가 바뀔 수 있음
    });
  }

  function handleDelete() {
    if (!window.confirm('폴더 권한 "' + selectedPermission.name + '" 을(를) 지울까요? 저장소의 폴더와 파일은 그대로입니다.')) {
      return;
    }
    run(async () => {
      await deletePermission(selectedPermission.id);
      onSelectPermission(null);
      await loadPermissions();
    });
  }

  // ───────── 폴더, 접속 ─────────

  async function handleSaveFolder(folderPath, canUpload, canChange) {
    return await run(async () => {
      await savePermissionFolder(selectedPermission.id, folderPath, canUpload, canChange);
      await loadFolders(selectedPermission);
    });
  }

  function handleRemoveFolder(folderPath) {
    if (!window.confirm('"' + folderPath + '" 을(를) 이 권한에서 뺄까요? 이 권한을 가진 사람들은 바로 쓸 수 없게 됩니다. (다른 권한으로 받았으면 그대로)')) {
      return;
    }
    run(async () => {
      await removePermissionFolder(selectedPermission.id, folderPath);
      await loadFolders(selectedPermission);
    });
  }

  function handleChangeUploadModes(allowNormal, allowTranscoding) {
    run(async () => {
      const changed = await changeUploadModes(selectedPermission.id, allowNormal, allowTranscoding);
      onSelectPermission(changed);
      setPermissions(permissions.map((permission) => (permission.id === changed.id ? changed : permission)));
    });
  }

  if (tab === 'changes') {
    return (
      <>
        <Tabs tabs={TABS} current={tab} onChange={setTab} />
        <ChangeHistory kind="FOLDER" selectedItem={selectedPermission} />
      </>
    );
  }

  return (
    <>
      <Tabs tabs={TABS} current={tab} onChange={setTab} />

      <p className="notice">
        기본은 막힘입니다. 여기서 권한을 만들고 <a href="#groups">사용자 그룹</a>에서 그룹에 주면, 그 그룹 사람들이 쓸 수 있습니다. 관리자도 같습니다.
      </p>

      {errorMessage && <p className="error-message">{errorMessage}</p>}

      <div className="group-layout">
        <NameList items={permissions} selectedId={selectedPermission ? selectedPermission.id : null} loading={loading}
                  newLabel="새 권한 (예: 영상)" emptyText="폴더 권한이 없습니다."
                  hasMore={hasMorePermissions} onLoadMore={() => run(loadMorePermissions)}
                  onSelect={(permission) => run(() => selectPermission(permission))} onCreate={handleCreate} />

        {selectedPermission === null && (
          <section className="card group-detail">
            <p className="center-message">왼쪽에서 폴더 권한을 고르거나 새로 만드세요.</p>
          </section>
        )}

        {selectedPermission !== null && (
          <section className="card group-detail">
            <div className="card-header">
              <h2>{selectedPermission.name}</h2>
              <div className="card-actions">
                <button className="secondary-button" disabled={loading} onClick={handleRename}>이름 바꾸기</button>
                <button className="danger-button" disabled={loading} onClick={handleDelete}>권한 지우기</button>
              </div>
            </div>

            <h3>이 권한을 가진 그룹</h3>
            {groups.length === 0 && <p className="help-text">없음. <a href="#groups">사용자 그룹</a>에서 그룹에 주세요.</p>}
            <div className="linked-names">
              {groups.map((group) => (
                <a key={group.id} href="#groups" onClick={() => onSelectGroup(group)}>{group.name}</a>
              ))}
              {groups.length === PAGE_SIZE && <span className="help-text">100개까지만 보여줍니다</span>}
            </div>

            <h3>폴더</h3>
            {/* key: 다른 권한을 고르면 열어 둔 칸을 닫음 */}
            <PermissionFolders key={selectedPermission.id} folders={folders} loading={loading} errorMessage={errorMessage}
                               hasMore={hasMoreFolders} onLoadMore={() => run(loadMoreFolders)}
                               onSave={handleSaveFolder} onRemove={handleRemoveFolder} />

            <h3>올릴 때 쓸 수 있는 접속</h3>
            <PermissionUploadModes permission={selectedPermission} loading={loading} onChange={handleChangeUploadModes} />
          </section>
        )}
      </div>
    </>
  );
}
