// 폴더 권한 상세 화면. 주소는 #permissions/번호
//   제목 오른쪽 : [이름 바꾸기], [권한 삭제]
//   [폴더] 탭      : 폴더와 할 수 있는 일. 하나를 체크하고 [수정], 체크하고 [삭제], [폴더 추가]  (components/PermissionFolderForm.jsx)
//   [접속] 탭      : 올릴 때 쓸 수 있는 접속                                                    (components/PermissionUploadModes.jsx)
//   [가진 그룹] 탭 : 이 권한을 가진 그룹. [그룹에 주기], [삭제]
//   [변경 기록] 탭 : 이 권한의 기록만                                                           (components/ChangeHistory.jsx)
// 권한을 고치면 그 권한을 가진 모든 그룹 사람들의 다음 요청부터 바로 적용됩니다. (다시 로그인하지 않아도 됨)
import { useEffect, useState } from 'react';
import {
  changeUploadModes, deletePermission, getGroups, getGroupsWithPermission, getPermission, getPermissionFolders, grantPermission,
  removePermissionFolder, renamePermission, revokePermission, savePermissionFolder,
} from '../api.js';
import { formatDateTime, uploadModesText } from '../format.js';
import { findMenuItem } from '../menu.js';
import { useServerWork } from '../useServerWork.js';
import AddPanel, { PAGE_SIZE } from '../components/AddPanel.jsx';
import ChangeHistory from '../components/ChangeHistory.jsx';
import ConfirmDialog from '../components/ConfirmDialog.jsx';
import NamePanel from '../components/NamePanel.jsx';
import PageHeader from '../components/PageHeader.jsx';
import Panel, { countOf } from '../components/Panel.jsx';
import PermissionFolderForm from '../components/PermissionFolderForm.jsx';
import PermissionUploadModes from '../components/PermissionUploadModes.jsx';
import SelectTable from '../components/SelectTable.jsx';
import SummaryBox from '../components/SummaryBox.jsx';
import Tabs from '../components/Tabs.jsx';

const TABS = [
  { id: 'folders', label: '폴더' },
  { id: 'upload-modes', label: '접속' },
  { id: 'groups', label: '가진 그룹' },
  { id: 'changes', label: '변경 기록' },
];

const FOLDER_COLUMNS = [
  {
    label: '폴더 (아래 폴더 포함)',
    show: (folder) => (
      <>
        {folder.folderPath}
        {!folder.folderExists && <span className="folder-missing"> 아직 없는 폴더입니다. 경로를 확인하세요.</span>}
      </>
    ),
  },
  { label: '보기·내려받기', show: () => '허용' },
  { label: '올리기 (덮어쓰기 포함)', show: (folder) => (folder.canUpload ? '허용' : '-') },
  { label: '옮기기·삭제', show: (folder) => (folder.canChange ? '허용' : '-') },
];

const GROUP_COLUMNS = [
  { label: '그룹 이름', show: (group) => <a href={'#groups/' + group.id}>{group.name}</a> },
  { label: '만든 시각', show: (group) => formatDateTime(group.createdAt) },
];

const GROUPS_SIZE = 200; // 가진 그룹은 200개까지만 보여줍니다

export default function PermissionDetailPage({ permissionId }) {
  const [permission, setPermission] = useState(null); // null 이면 아직 불러오지 못함
  const [tab, setTab] = useState('folders');
  const [folders, setFolders] = useState([]);
  const [hasMoreFolders, setHasMoreFolders] = useState(false);
  const [selectedPaths, setSelectedPaths] = useState([]);
  const [groups, setGroups] = useState([]);
  const [selectedGroupIds, setSelectedGroupIds] = useState([]);
  const [openPanel, setOpenPanel] = useState(null); // 오른쪽에 연 칸: 'rename', 'add-folder', 'edit-folder', 'add-groups', 없으면 null
  const [question, setQuestion] = useState(null);   // 한 번 더 묻는 창 (ConfirmDialog.jsx)
  const { loading, errorMessage, run } = useServerWork();

  // 화면이 처음 열릴 때 한 번 실행
  useEffect(() => {
    run(async () => {
      setPermission(await getPermission(permissionId));
      await loadFolders([]);
      await loadGroups();
    });
  }, []);

  /** 지금까지 불러온 것(loaded)의 마지막 폴더 다음부터 불러와 아래에 붙입니다. 비어 있으면 처음부터 */
  async function loadFolders(loaded) {
    const afterPath = loaded.length === 0 ? null : loaded[loaded.length - 1].folderPath;
    const found = await getPermissionFolders(permissionId, afterPath, PAGE_SIZE);
    setFolders(loaded.concat(found));
    setHasMoreFolders(found.length === PAGE_SIZE);
    setSelectedPaths([]);
  }

  async function loadGroups() {
    setGroups(await getGroupsWithPermission(permissionId, GROUPS_SIZE));
    setSelectedGroupIds([]);
  }

  // ───────── 권한 ─────────

  function handleRename(newName) {
    run(async () => {
      setPermission(await renamePermission(permissionId, newName));
      setOpenPanel(null);
    });
  }

  function askDelete() {
    setQuestion({
      title: '폴더 권한 삭제',
      message: '폴더 권한 "' + permission.name + '" 을(를) 삭제할까요? 가진 그룹이 있으면 삭제할 수 없습니다. 저장소의 폴더와 파일은 그대로입니다.',
      confirmLabel: '삭제',
      onConfirm: () => run(async () => {
        await deletePermission(permissionId);
        window.location.hash = 'permissions';
      }),
    });
  }

  function handleChangeUploadModes(allowNormal, allowTranscoding) {
    run(async () => {
      setPermission(await changeUploadModes(permissionId, allowNormal, allowTranscoding));
    });
  }

  // ───────── 폴더 ─────────

  /** 실패하면 오류를 볼 수 있게 칸을 열어 둡니다. */
  function handleSaveFolder(folderPath, canUpload, canChange) {
    run(async () => {
      await savePermissionFolder(permissionId, folderPath, canUpload, canChange);
      setOpenPanel(null);
      await loadFolders([]);
    });
  }

  function askRemoveFolders() {
    setQuestion({
      title: '권한에서 폴더 삭제',
      message: selectedPaths.join(', ') + ' 을(를) 이 권한에서 삭제할까요? 저장소의 폴더와 파일은 그대로입니다. 이 권한을 가진 사람들은 바로 쓸 수 없게 됩니다. (다른 권한으로 받았으면 그대로)',
      confirmLabel: '삭제',
      onConfirm: () => run(async () => {
        try {
          for (const folderPath of selectedPaths) {
            await removePermissionFolder(permissionId, folderPath);
          }
        } finally {
          await loadFolders([]);
        }
      }),
    });
  }

  // ───────── 가진 그룹 ─────────

  /** 고른 그룹들에 하나씩 줍니다. 하나마다 변경 기록이 남습니다. 중간에 실패해도 준 것까지는 표에 보입니다. */
  async function handleAddGroups(groupIds) {
    return await run(async () => {
      try {
        for (const groupId of groupIds) {
          await grantPermission(groupId, permissionId);
        }
      } finally {
        await loadGroups();
      }
    });
  }

  function askRemoveGroups() {
    setQuestion({
      title: '그룹에서 폴더 권한 삭제',
      message: '그룹 ' + selectedGroupIds.length + '개에서 이 권한을 삭제할까요? 그룹과 권한 자체는 남습니다. 그 그룹 사람들은 이 권한의 폴더를 바로 쓸 수 없게 됩니다. (다른 권한으로 받았으면 그대로)',
      confirmLabel: '삭제',
      onConfirm: () => run(async () => {
        try {
          for (const groupId of selectedGroupIds) {
            await revokePermission(groupId, permissionId);
          }
        } finally {
          await loadGroups();
        }
      }),
    });
  }

  if (permission === null) {
    return (
      <>
        <PageHeader menuItem={findMenuItem('permissions')} />
        <p className={errorMessage ? 'error-message' : 'center-message'}>{errorMessage || '불러오는 중...'}</p>
      </>
    );
  }

  const hasMoreGroups = groups.length === GROUPS_SIZE;
  const editingFolder = folders.find((folder) => folder.folderPath === selectedPaths[0]);

  return (
    <>
      <PageHeader menuItem={findMenuItem('permissions')} name={permission.name}>
        <button className="secondary-button" disabled={loading} onClick={() => setOpenPanel('rename')}>이름 바꾸기</button>
        <button className="danger-button" disabled={loading} onClick={askDelete}>권한 삭제</button>
      </PageHeader>
      {errorMessage && openPanel === null && <p className="error-message">{errorMessage}</p>}

      <SummaryBox rows={[
        { label: '권한 이름', value: permission.name },
        { label: '올릴 때 쓸 수 있는 접속', value: uploadModesText(permission) },
        { label: '가진 그룹', value: countOf(groups, hasMoreGroups) + '개' },
        { label: '만든 시각', value: formatDateTime(permission.createdAt) },
      ]} />

      <Tabs tabs={TABS} current={tab} onChange={setTab} />

      {tab === 'folders' && (
        <Panel title="폴더" countText={countOf(folders, hasMoreFolders)} description="여기 없는 폴더는 이 권한으로 쓸 수 없습니다."
               actions={<>
                 <button className="secondary-button" disabled={loading || selectedPaths.length === 0} onClick={askRemoveFolders}>삭제</button>
                 <button className="secondary-button" disabled={loading || selectedPaths.length !== 1} onClick={() => setOpenPanel('edit-folder')}>수정</button>
                 <button onClick={() => setOpenPanel('add-folder')}>폴더 추가</button>
               </>}>
          <SelectTable items={folders} keyName="folderPath" columns={FOLDER_COLUMNS}
                       selectedKeys={selectedPaths} onSelect={setSelectedPaths} emptyText="아직 폴더가 없습니다. [폴더 추가]를 누르세요." />
          {hasMoreFolders && <button className="secondary-button more-button" disabled={loading} onClick={() => run(() => loadFolders(folders))}>더 보기</button>}
        </Panel>
      )}

      {tab === 'upload-modes' && (
        <Panel title="올릴 때 쓸 수 있는 접속" description="이 권한의 폴더에 올릴 때 고를 수 있습니다. 체크를 바꾸면 바로 저장됩니다.">
          <PermissionUploadModes permission={permission} loading={loading} onChange={handleChangeUploadModes} />
        </Panel>
      )}

      {tab === 'groups' && (
        <Panel title="이 권한을 가진 그룹" countText={countOf(groups, hasMoreGroups)} description="권한을 고치면 여기 있는 모든 그룹에 적용됩니다."
               actions={<>
                 <button className="secondary-button" disabled={loading || selectedGroupIds.length === 0} onClick={askRemoveGroups}>삭제</button>
                 <button onClick={() => setOpenPanel('add-groups')}>그룹에 주기</button>
               </>}>
          <SelectTable items={groups} keyName="id" columns={GROUP_COLUMNS}
                       selectedKeys={selectedGroupIds} onSelect={setSelectedGroupIds} emptyText="아직 아무 그룹도 갖지 않아서 쓰는 사람이 없습니다." />
        </Panel>
      )}

      {tab === 'changes' && <ChangeHistory kind="FOLDER" groupId={null} permissionId={permissionId} />}

      {openPanel === 'rename' && (
        <NamePanel title="폴더 권한 이름 바꾸기" help="폴더와 그룹은 그대로입니다." saveLabel="저장" startName={permission.name}
                   saving={loading} errorMessage={errorMessage} onSave={handleRename} onClose={() => setOpenPanel(null)} />
      )}
      {(openPanel === 'add-folder' || (openPanel === 'edit-folder' && editingFolder)) && (
        <PermissionFolderForm key={openPanel} folder={openPanel === 'edit-folder' ? editingFolder : null} folders={folders}
                              saving={loading} errorMessage={errorMessage} onSave={handleSaveFolder} onClose={() => setOpenPanel(null)} />
      )}
      {openPanel === 'add-groups' && (
        <AddPanel title={permission.name + ' 을(를) 줄 그룹'} addLabel="그룹에 주기" keyName="id" columns={GROUP_COLUMNS}
                  loadPage={(last) => getGroups(last ? last.name : null, PAGE_SIZE)}
                  existingKeys={groups.map((group) => group.id)}
                  saving={loading} errorMessage={errorMessage} onAdd={handleAddGroups} onClose={() => setOpenPanel(null)} />
      )}
      <ConfirmDialog question={question} onClose={() => setQuestion(null)} />
    </>
  );
}
