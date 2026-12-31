using System.Diagnostics;
using FtpUpdater.Client.Models;
using FtpUpdater.Client.Services;

namespace FtpUpdater.Client
{
    /// <summary>
    /// 메인 화면. 파일질라 같은 파일 전송 프로그램에서 가장 흔한 배치입니다.
    ///
    ///   맨 위    : 메뉴 (파일 / 서버 / 전송 / 보기 / 도움말)
    ///   그 아래  : 툴바 (올리기, 내려받기, 전송 시작/멈춤, 새로고침, 폴더 갱신, 업로드 기록, 접속 고르기, 계정)
    ///   왼쪽     : 내 PC   (위: 폴더 트리 / 아래: 파일 목록)
    ///   오른쪽   : 서버    (위: 폴더 트리 / 아래: 파일 목록)
    ///   아래     : 전송 창 (전송 대기열 / 끝난 전송 / 작업 메시지)
    ///   맨 아래  : 상태 표시줄
    ///
    /// 파일을 올리는 방법 (모두 같은 "전송 대기열"로 들어갑니다):
    ///   - 내 PC 목록이나 Windows 탐색기에서 파일·폴더를 서버 목록(또는 서버 폴더 트리)으로 끌어다 놓기
    ///   - 내 PC 목록에서 파일을 두 번 누르기, 또는 오른쪽 클릭 → [서버에 올리기]
    ///   - 툴바 [파일 올리기] / [폴더 올리기]
    ///
    /// 파일을 내려받는 방법 (이것도 "전송 대기열"로 들어갑니다. 받는 곳은 왼쪽 내 PC 의 지금 폴더):
    ///   - 서버 목록에서 파일을 내 PC 목록으로 끌어다 놓기 (내 PC 의 폴더 줄 위에 놓으면 그 폴더로)
    ///   - 서버 목록에서 파일을 두 번 누르기, 또는 오른쪽 클릭 → [내 PC로 내려받기], 툴바 [내려받기]
    ///
    /// 삭제: 서버 목록에서 파일을 고르고 오른쪽 클릭 → [삭제]. 한 번 묻고 지웁니다. 서버가 누가·언제 지웠는지 기록합니다.
    ///       실수로 지우지 않게 툴바 버튼과 Del 키는 일부러 넣지 않았습니다. (설계 결정 기록 D31, D32)
    ///
    /// 화면 모양(위치, 색, 글꼴)은 Form1.Designer.cs 에 있습니다. (Visual Studio 디자이너에서 수정)
    /// 이 파일에는 "누르면 무엇을 하는지"만 있습니다.
    /// </summary>
    public partial class Form1 : Form
    {
        // 서버 목록에서 한 번에 불러올 파일 개수
        private const int PageSize = 200;

        // 아직 펼쳐보지 않은 폴더 밑에 임시로 넣어두는 노드의 글자
        private const string LoadingNodeText = "불러오는 중...";

        /// <summary>하위 폴더가 많을 때 서버 트리의 맨 아래에 붙는 줄. 누르면 다음 폴더들을 불러옵니다.</summary>
        private const string MoreNodeText = "더 보기...";

        // 서버 목록에서 끌기 시작했다는 표시 (내 PC 목록에 놓으면 "내려받기")
        private const string RemoteDragFormat = "FtpUpdater.RemoteFiles";

        // 대기열 "방향" 칸과 "상태" 칸에 쓰는 글자
        private const string DirectionUpload = "↑ 올리기";
        private const string DirectionDownload = "↓ 내려받기";
        private const string StatusWaiting = "대기";

        /// <summary>전송 중일 때 상태 표시줄에 보이는 "몇 번째 / 모두 몇 개"</summary>
        private string _transferCountText = "";

        // 끝난 전송에서 실패한 줄의 글자색
        private readonly Color _failedRowColor = Color.FromArgb(241, 120, 120);

        private readonly ApiClient _api;
        private readonly UserPreferences _preferences;

        // ── 내 PC 쪽 상태 ──
        private string _currentLocalFolder = "";
        private Rectangle _localDragBox = Rectangle.Empty; // 마우스를 이 사각형 밖으로 끌면 "끌기" 시작

        // ── 서버 쪽 상태 ──
        private FolderItem? _currentRemoteFolder;
        private string? _lastFileName; // 마지막으로 불러온 파일 이름 (다음 페이지는 이 다음부터)
        private bool _hasMoreFiles;    // 더 불러올 파일이 남았는지
        private string? _lastFolderName; // 마지막으로 불러온 하위 폴더 이름 (다음 페이지는 이 다음부터)
        private bool _hasMoreFolders;    // 더 불러올 하위 폴더가 남았는지 (폴더를 다 불러온 뒤에 파일을 불러옴)
        private bool _isLoadingRows;     // 지금 불러오는 중인지 (같은 요청을 두 번 보내지 않게)
        private int _remoteLoadNumber;   // 목록을 처음부터 다시 부를 때마다 1씩 커짐. 늦게 온 예전 결과를 가려내는 번호
        private int _loadedFileCount;  // 지금 폴더에서 불러온 파일 수
        private Rectangle _remoteDragBox = Rectangle.Empty;

        // ── 접속 (올리는 길) ──
        private readonly List<string> _uploadModes; // 고를 수 있는 접속. 툴바 "접속" 칸의 줄과 같은 순서
        private string? _uploadMode;                // 지금 고른 접속. 올릴 권한이 없으면 null

        // ── 전송 상태 ──
        private bool _isTransferring;  // 지금 전송 중인지
        private bool _stopRequested;   // [멈춤]을 눌렀는지

        /// <summary>로그아웃으로 닫았는지. Program.cs 가 보고 로그인 창을 다시 띄웁니다.</summary>
        public bool LogoutRequested { get; private set; }

        public Form1(ApiClient api, List<string> uploadModes, string? selectedUploadMode)
        {
            InitializeComponent();
            _api = api;
            _uploadModes = uploadModes;
            _uploadMode = selectedUploadMode;
            _preferences = UserPreferences.Load();
        }

        // ═════════════════════════ 화면이 열릴 때 / 닫힐 때 ═════════════════════════

        private async void Form1_Load(object? sender, EventArgs e)
        {
            // 상태 표시줄과 계정 메뉴에 로그인한 사용자 표시
            string userText = _api.CurrentUser!.DisplayName + " (" + _api.CurrentUser.Username + ")";
            lblStatusUser.Text = userText;
            menuUserName.Text = userText;
            tbAccount.Text = userText;
            lblStatusServer.Text = "서버 " + _api.BaseUrl;

            ShowUploadModes();

            // 내 PC 쪽: 폴더 트리와, 지난번에 보던 폴더
            FileIcons.AddTo(fileIcons, LogicalToDeviceUnits(16));
            LoadLocalTree();
            ShowLocalFolder(GetStartLocalFolder());

            // 서버 쪽: 폴더 트리 (맨 위 폴더를 골라 둠)
            await LoadRemoteTreeAsync();

            AddLog("로그인: " + userText + "  ·  파일을 오른쪽 서버 목록으로 끌어다 놓으면 올라갑니다.");
        }

        // ═════════════════════════ 접속 (일반 / 트랜스코딩) ═════════════════════════

        /// <summary>툴바의 "접속" 칸에 고를 수 있는 접속을 넣고, 로그인 창에서 고른 것을 골라 둡니다.</summary>
        private void ShowUploadModes()
        {
            foreach (string mode in _uploadModes)
            {
                tbUploadMode.Items.Add(DisplayText.UploadMode(mode));
            }
            if (_uploadMode == null)
            {
                tbUploadMode.Items.Add("올리기 안 됨");
                tbUploadMode.SelectedIndex = 0;
            }
            else
            {
                tbUploadMode.SelectedIndex = _uploadModes.IndexOf(_uploadMode);
            }
            tbUploadMode.Enabled = _uploadModes.Count > 1; // 하나뿐이면 고를 것이 없음
        }

        /// <summary>접속을 바꿨을 때. 이미 대기열에 넣은 파일은 넣을 때의 접속으로 올라갑니다.</summary>
        private void tbUploadMode_SelectedIndexChanged(object? sender, EventArgs e)
        {
            if (_uploadModes.Count == 0)
            {
                return;
            }
            string selectedMode = _uploadModes[tbUploadMode.SelectedIndex];
            if (selectedMode == _uploadMode)
            {
                return; // 화면이 열리면서 처음 골라진 것
            }

            _uploadMode = selectedMode;
            _preferences.LastUploadMode = selectedMode;
            _preferences.Save();
            AddLog("접속을 \"" + DisplayText.UploadMode(selectedMode) + "\"(으)로 바꿨습니다. 지금부터 넣는 파일에 적용됩니다.");
        }

        /// <summary>전송 중에 창을 닫으려 하면 한 번 물어봅니다.</summary>
        private void Form1_FormClosing(object? sender, FormClosingEventArgs e)
        {
            if (!_isTransferring)
            {
                return;
            }

            DialogResult answer = MessageBox.Show(this,
                "아직 파일을 보내는 중입니다. 그래도 닫을까요?\n(보내던 파일은 실패로 남을 수 있습니다)",
                "전송 중", MessageBoxButtons.YesNo, MessageBoxIcon.Warning);
            if (answer != DialogResult.Yes)
            {
                e.Cancel = true;
                LogoutRequested = false;
            }
        }

        private void Logout_Click(object? sender, EventArgs e)
        {
            LogoutRequested = true;
            Close();
        }

        private void Exit_Click(object? sender, EventArgs e)
        {
            Close();
        }

        // ═════════════════════════ 내 PC: 폴더 트리 ═════════════════════════

        /// <summary>내 PC 트리: 바탕화면, 문서, 다운로드, 그리고 드라이브들(C:, D: ...)</summary>
        private void LoadLocalTree()
        {
            treeLocal.Nodes.Clear();

            string userFolder = Environment.GetFolderPath(Environment.SpecialFolder.UserProfile);
            AddLocalTopNode("바탕화면", FileIcons.Desktop, Environment.GetFolderPath(Environment.SpecialFolder.Desktop));
            AddLocalTopNode("문서", FileIcons.Folder, Environment.GetFolderPath(Environment.SpecialFolder.MyDocuments));
            AddLocalTopNode("다운로드", FileIcons.Folder, Path.Combine(userFolder, "Downloads"));

            foreach (DriveInfo drive in DriveInfo.GetDrives())
            {
                if (!drive.IsReady)
                {
                    continue; // 빈 CD 드라이브 등
                }
                string driveText = drive.Name;
                if (drive.VolumeLabel != "")
                {
                    driveText = drive.Name + "  " + drive.VolumeLabel;
                }
                AddLocalTopNode(driveText, FileIcons.ForDrive(drive.DriveType), drive.RootDirectory.FullName);
            }
        }

        private void AddLocalTopNode(string text, string icon, string folderPath)
        {
            if (!Directory.Exists(folderPath))
            {
                return;
            }
            treeLocal.Nodes.Add(CreateLocalFolderNode(text, icon, folderPath));
        }

        /// <summary>
        /// 내 PC 트리에 넣을 폴더 노드. 노드의 Tag 에 폴더 경로를 붙여 둡니다.
        /// "불러오는 중..." 노드를 임시로 넣어 펼침 표시(>)가 보이게 하고, 진짜 하위 폴더는 펼칠 때 읽습니다.
        /// </summary>
        private TreeNode CreateLocalFolderNode(string text, string icon, string folderPath)
        {
            var node = new TreeNode(text);
            node.ImageKey = icon;
            node.SelectedImageKey = icon;
            node.Tag = folderPath;
            node.Nodes.Add(LoadingNodeText);
            return node;
        }

        private void treeLocal_BeforeExpand(object? sender, TreeViewCancelEventArgs e)
        {
            TreeNode? node = e.Node;
            if (node == null || !IsNotLoadedYet(node))
            {
                return;
            }

            node.Nodes.Clear(); // 임시 노드 지우기
            string folderPath = (string)node.Tag!;
            string[] subFolders;
            try
            {
                subFolders = Directory.GetDirectories(folderPath);
            }
            catch (Exception ex)
            {
                lblStatus.Text = "폴더를 열 수 없습니다: " + ex.Message;
                return;
            }

            foreach (string subFolder in subFolders)
            {
                if (IsHidden(subFolder))
                {
                    continue;
                }
                node.Nodes.Add(CreateLocalFolderNode(Path.GetFileName(subFolder), FileIcons.Folder, subFolder));
            }
        }

        private void treeLocal_AfterSelect(object? sender, TreeViewEventArgs e)
        {
            if (e.Node == null || e.Node.Tag == null)
            {
                return;
            }
            ShowLocalFolder((string)e.Node.Tag);
        }

        // ═════════════════════════ 내 PC: 파일 목록 ═════════════════════════

        /// <summary>처음 보여줄 내 PC 폴더: 지난번에 보던 폴더, 없으면 바탕화면</summary>
        private string GetStartLocalFolder()
        {
            string? lastFolder = _preferences.LastLocalFolder;
            if (lastFolder != null && Directory.Exists(lastFolder))
            {
                return lastFolder;
            }
            return Environment.GetFolderPath(Environment.SpecialFolder.Desktop);
        }

        /// <summary>
        /// 내 PC 폴더 하나의 내용(하위 폴더 + 파일)을 목록에 보여줍니다.
        /// 줄마다 Tag 에 DirectoryInfo(폴더) 또는 FileInfo(파일)를 붙여 둡니다.
        /// </summary>
        private void ShowLocalFolder(string folderPath)
        {
            if (!Directory.Exists(folderPath))
            {
                lblStatus.Text = "내 PC에서 폴더를 찾을 수 없습니다: " + folderPath;
                return;
            }

            var folder = new DirectoryInfo(folderPath);
            DirectoryInfo[] subFolders;
            FileInfo[] files;
            try
            {
                subFolders = folder.GetDirectories();
                files = folder.GetFiles();
            }
            catch (Exception ex)
            {
                lblStatus.Text = "폴더를 열 수 없습니다: " + ex.Message;
                return;
            }

            _currentLocalFolder = folder.FullName;
            txtLocalPath.Text = folder.FullName;
            gridLocal.Rows.Clear();

            foreach (DirectoryInfo subFolder in subFolders)
            {
                if (IsHidden(subFolder.FullName))
                {
                    continue;
                }
                AddLocalFolderRow(subFolder);
            }
            foreach (FileInfo file in files)
            {
                if (IsHidden(file.FullName))
                {
                    continue;
                }
                AddLocalFileRow(file);
            }

            lblStatus.Text = "내 PC: " + folder.FullName;
            SaveLastLocalFolder(folder.FullName);
        }

        private void AddLocalFolderRow(DirectoryInfo folder)
        {
            string modifiedAt = folder.LastWriteTime.ToString("yyyy-MM-dd HH:mm");
            int rowIndex = gridLocal.Rows.Add(FileIcons.GetImage(FileIcons.Folder), folder.Name, "", "폴더", modifiedAt);
            DataGridViewRow row = gridLocal.Rows[rowIndex];
            row.Tag = folder;
        }

        private void AddLocalFileRow(FileInfo file)
        {
            string size = DisplayText.FileSize(file.Length);
            string type = file.Extension.TrimStart('.').ToUpper();
            string modifiedAt = file.LastWriteTime.ToString("yyyy-MM-dd HH:mm");
            int rowIndex = gridLocal.Rows.Add(FileIcons.GetImage(FileIcons.ForFile(file.Name)), file.Name, size, type, modifiedAt);
            gridLocal.Rows[rowIndex].Tag = file;
        }

        private void SaveLastLocalFolder(string folderPath)
        {
            _preferences.LastLocalFolder = folderPath;
            try
            {
                _preferences.Save();
            }
            catch (Exception)
            {
                // 설정 파일을 못 써도 프로그램 사용에는 문제가 없으므로 넘어갑니다.
            }
        }

        /// <summary>숨김 파일·폴더인지 (목록과 업로드에서 뺍니다)</summary>
        private static bool IsHidden(string path)
        {
            try
            {
                FileAttributes attributes = File.GetAttributes(path);
                return attributes.HasFlag(FileAttributes.Hidden);
            }
            catch (Exception)
            {
                return true; // 속성조차 읽을 수 없는 것은 보여주지 않습니다.
            }
        }

        /// <summary>내 PC 목록에서 줄을 두 번 눌렀을 때: 폴더면 들어가고, 파일이면 서버에 올립니다.</summary>
        private async void gridLocal_CellDoubleClick(object? sender, DataGridViewCellEventArgs e)
        {
            if (e.RowIndex < 0)
            {
                return; // 머리글을 누름
            }

            object? item = gridLocal.Rows[e.RowIndex].Tag;
            if (item is DirectoryInfo folder)
            {
                ShowLocalFolder(folder.FullName);
                return;
            }
            if (item is FileInfo file)
            {
                await UploadToCurrentRemoteFolderAsync(new string[] { file.FullName });
            }
        }

        private void btnLocalUp_Click(object? sender, EventArgs e)
        {
            GoUpLocalFolder();
        }

        private void GoUpLocalFolder()
        {
            DirectoryInfo? parent = Directory.GetParent(_currentLocalFolder);
            if (parent != null)
            {
                ShowLocalFolder(parent.FullName);
            }
        }

        /// <summary>경로 칸에서 Enter: 입력한 폴더로 갑니다.</summary>
        private void txtLocalPath_KeyDown(object? sender, KeyEventArgs e)
        {
            if (e.KeyCode != Keys.Enter)
            {
                return;
            }
            e.SuppressKeyPress = true; // "띵" 소리 막기
            ShowLocalFolder(txtLocalPath.Text.Trim());
        }

        private void gridLocal_KeyDown(object? sender, KeyEventArgs e)
        {
            if (e.KeyCode == Keys.Back)
            {
                GoUpLocalFolder();
                e.Handled = true;
            }
        }

        /// <summary>내 PC 목록에서 고른 줄들의 경로 (폴더와 파일 모두)</summary>
        private string[] GetSelectedLocalPaths()
        {
            var paths = new List<string>();
            foreach (DataGridViewRow row in gridLocal.SelectedRows)
            {
                if (row.Tag is FileSystemInfo item)
                {
                    paths.Add(item.FullName);
                }
            }
            return paths.ToArray();
        }

        // ── 내 PC 오른쪽 클릭 메뉴 ──

        private async void menuLocalUpload_Click(object? sender, EventArgs e)
        {
            string[] paths = GetSelectedLocalPaths();
            if (paths.Length == 0)
            {
                lblStatus.Text = "올릴 파일을 내 PC 목록에서 먼저 고르세요.";
                return;
            }
            await UploadToCurrentRemoteFolderAsync(paths);
        }

        /// <summary>[열기]: 고른 파일을 Windows 에 연결된 프로그램으로 엽니다. (폴더면 들어감)</summary>
        private void menuLocalOpen_Click(object? sender, EventArgs e)
        {
            if (gridLocal.CurrentRow == null)
            {
                return;
            }

            object? item = gridLocal.CurrentRow.Tag;
            if (item is DirectoryInfo folder)
            {
                ShowLocalFolder(folder.FullName);
                return;
            }
            if (item is FileInfo file)
            {
                var startInfo = new ProcessStartInfo(file.FullName);
                startInfo.UseShellExecute = true; // 파일 종류에 맞는 프로그램으로 열기
                Process.Start(startInfo);
            }
        }

        /// <summary>[Windows 탐색기에서 보기]: 탐색기를 열고 그 파일을 골라 둡니다.</summary>
        private void menuLocalShowInExplorer_Click(object? sender, EventArgs e)
        {
            if (gridLocal.CurrentRow != null && gridLocal.CurrentRow.Tag is FileSystemInfo item)
            {
                Process.Start("explorer.exe", "/select,\"" + item.FullName + "\"");
                return;
            }
            Process.Start("explorer.exe", "\"" + _currentLocalFolder + "\"");
        }

        private void menuLocalRefresh_Click(object? sender, EventArgs e)
        {
            ShowLocalFolder(_currentLocalFolder);
        }

        // ═════════════════════════ 서버: 폴더 트리 ═════════════════════════

        /// <summary>
        /// 서버 폴더 트리를 처음부터 다시 만듭니다.
        /// 맨 위에 "/" 노드를 두어서, 맨 위 폴더에도 파일을 올릴 수 있게 합니다.
        /// </summary>
        private async Task LoadRemoteTreeAsync()
        {
            treeRemote.Nodes.Clear();
            _currentRemoteFolder = null;
            gridRemote.Rows.Clear();

            var rootFolder = new FolderItem();
            rootFolder.Path = "/";
            rootFolder.Name = "/";
            rootFolder.HasChildren = true;

            var rootNode = new TreeNode("/  (서버 맨 위)");
            rootNode.ImageKey = FileIcons.Server;
            rootNode.SelectedImageKey = FileIcons.Server;
            rootNode.Tag = rootFolder;
            treeRemote.Nodes.Add(rootNode);

            await ReloadRemoteChildNodesAsync(rootNode);
            rootNode.Expand();
            treeRemote.SelectedNode = rootNode; // → treeRemote_AfterSelect 가 파일 목록을 불러옴

            if (rootNode.Nodes.Count == 0)
            {
                AddLog("볼 수 있는 서버 폴더가 없습니다. 폴더 권한이 없으면 관리자에게 요청하세요. 저장소에 직접 넣은 파일이 있으면 툴바의 [폴더 갱신]로 목록에 넣으세요.");
            }
        }

        /// <summary>
        /// 서버 트리에 넣을 폴더 노드. 하위 폴더가 있으면 "불러오는 중..." 노드를 임시로 넣습니다.
        /// </summary>
        private TreeNode CreateRemoteFolderNode(FolderItem folder)
        {
            var node = new TreeNode();
            node.Text = folder.Name + "  (" + folder.FileCount.ToString("N0") + ")";
            node.ImageKey = FileIcons.Folder;
            node.SelectedImageKey = FileIcons.Folder;
            node.Tag = folder; // 노드에 폴더 정보를 붙여둡니다

            if (folder.HasChildren)
            {
                node.Nodes.Add(LoadingNodeText);
            }
            return node;
        }

        /// <summary>노드 밑의 하위 폴더를 서버에서 새로 불러옵니다.</summary>
        private async Task ReloadRemoteChildNodesAsync(TreeNode node)
        {
            FolderItem folder = (FolderItem)node.Tag!;
            List<FolderItem> children;
            try
            {
                children = await _api.GetChildFoldersAsync(folder.Path, null, PageSize);
            }
            catch (ApiException ex)
            {
                AddLog("서버 폴더 목록을 불러오지 못했습니다: " + ex.Message);
                return;
            }

            node.Nodes.Clear();
            AddRemoteChildNodes(node, children);
        }

        /// <summary>불러온 하위 폴더들을 노드 밑에 붙입니다. 더 있을 수 있으면 맨 아래에 "더 보기..." 를 둡니다.</summary>
        private void AddRemoteChildNodes(TreeNode node, List<FolderItem> children)
        {
            foreach (FolderItem child in children)
            {
                if (FindChildNode(node, child.Path) == null) // 목록에서 먼저 열어 본 폴더는 이미 있음
                {
                    node.Nodes.Add(CreateRemoteFolderNode(child));
                }
            }

            if (children.Count == PageSize) // 꽉 차게 왔으면 더 있을 수 있음
            {
                var moreNode = new TreeNode(MoreNodeText);
                moreNode.Tag = children[children.Count - 1].Name; // 다음에는 이 이름 다음부터
                node.Nodes.Add(moreNode);
            }
        }

        /// <summary>"더 보기..." 를 눌렀을 때: 그 자리에 다음 폴더들을 붙입니다.</summary>
        private async Task LoadMoreRemoteNodesAsync(TreeNode moreNode)
        {
            TreeNode parentNode = moreNode.Parent!;
            FolderItem parentFolder = (FolderItem)parentNode.Tag!;
            string lastName = (string)moreNode.Tag!;

            moreNode.Text = LoadingNodeText;
            List<FolderItem> children;
            try
            {
                children = await _api.GetChildFoldersAsync(parentFolder.Path, lastName, PageSize);
            }
            catch (ApiException ex)
            {
                AddLog("서버 폴더 목록을 더 불러오지 못했습니다: " + ex.Message);
                moreNode.Text = MoreNodeText; // 다시 누를 수 있게
                return;
            }

            if (moreNode.Parent == null)
            {
                return; // 불러오는 사이에 새로고침해서 이 줄이 없어짐
            }
            moreNode.Remove();
            AddRemoteChildNodes(parentNode, children);
        }

        /// <summary>노드 바로 밑에서 이 경로의 폴더 노드를 찾습니다. 없으면 null</summary>
        private static TreeNode? FindChildNode(TreeNode parentNode, string path)
        {
            foreach (TreeNode childNode in parentNode.Nodes)
            {
                FolderItem? childFolder = childNode.Tag as FolderItem;
                if (childFolder != null && childFolder.Path == path)
                {
                    return childNode;
                }
            }
            return null;
        }

        /// <summary>아직 하위 폴더를 안 불러온 노드인지 ("불러오는 중..." 노드만 있음)</summary>
        private static bool IsNotLoadedYet(TreeNode node)
        {
            return node.Nodes.Count == 1 && node.Nodes[0].Text == LoadingNodeText;
        }

        private async void treeRemote_BeforeExpand(object? sender, TreeViewCancelEventArgs e)
        {
            if (e.Node == null || !IsNotLoadedYet(e.Node))
            {
                return;
            }
            await ReloadRemoteChildNodesAsync(e.Node);
        }

        /// <summary>"더 보기..." 는 폴더가 아니라서 골라지지 않게 하고, 대신 다음 폴더들을 불러옵니다.</summary>
        private async void treeRemote_BeforeSelect(object? sender, TreeViewCancelEventArgs e)
        {
            if (e.Node == null || e.Node.Tag is not string)
            {
                return;
            }

            e.Cancel = true;
            if (e.Node.Text == MoreNodeText) // "불러오는 중..." 이면 이미 부르고 있음
            {
                await LoadMoreRemoteNodesAsync(e.Node);
            }
        }

        /// <summary>서버 폴더를 골랐을 때: 그 폴더의 내용을 처음부터 보여줍니다.</summary>
        private async void treeRemote_AfterSelect(object? sender, TreeViewEventArgs e)
        {
            if (e.Node == null || e.Node.Tag == null)
            {
                return;
            }

            _currentRemoteFolder = (FolderItem)e.Node.Tag;
            txtRemotePath.Text = _currentRemoteFolder.Path;
            await LoadRemoteFolderAsync();
        }

        private void btnRemoteUp_Click(object? sender, EventArgs e)
        {
            GoUpRemoteFolder();
        }

        private void GoUpRemoteFolder()
        {
            TreeNode? node = treeRemote.SelectedNode;
            if (node != null && node.Parent != null)
            {
                treeRemote.SelectedNode = node.Parent;
            }
        }

        // ═════════════════════════ 서버: 파일 목록 ═════════════════════════

        /// <summary>
        /// 지금 서버 폴더의 내용을 처음부터 다시 보여줍니다. 하위 폴더를 먼저, 그 다음 파일.
        /// 줄마다 Tag 에 FolderItem(폴더) 또는 FileItem(파일)을 붙여 둡니다.
        /// </summary>
        private async Task LoadRemoteFolderAsync()
        {
            if (_currentRemoteFolder == null)
            {
                return;
            }

            gridRemote.Rows.Clear();
            _lastFolderName = null;
            _hasMoreFolders = true;
            _lastFileName = null;
            _hasMoreFiles = true;
            _loadedFileCount = 0;
            _isLoadingRows = false;
            _remoteLoadNumber++; // 아직 안 온 예전 결과는 이제 버려짐
            lblStatus.Text = "서버 폴더를 불러오는 중...";

            await LoadNextRemoteRowsAsync();
        }

        /// <summary>
        /// 목록 아래에 다음 줄들을 붙입니다. 하위 폴더를 200개씩 다 불러온 뒤에 파일을 200개씩 불러옵니다.
        /// (폴더나 파일이 수십만 개여도 한 번에 다 불러오지 않고, 스크롤할 때마다 조금씩 불러옵니다)
        /// </summary>
        private async Task LoadNextRemoteRowsAsync()
        {
            if (_currentRemoteFolder == null || _isLoadingRows)
            {
                return;
            }

            _isLoadingRows = true;
            string folderPath = _currentRemoteFolder.Path;
            int loadNumber = _remoteLoadNumber;
            try
            {
                if (_hasMoreFolders)
                {
                    await LoadNextRemoteFoldersAsync(folderPath, loadNumber);
                }
                // 불러오는 사이에 사용자가 다른 폴더를 눌렀으면(번호가 바뀌었으면) 여기서 멈춥니다.
                if (loadNumber == _remoteLoadNumber && !_hasMoreFolders && _hasMoreFiles)
                {
                    await LoadNextRemoteFilesAsync(folderPath, loadNumber);
                }
            }
            catch (ApiException ex)
            {
                AddLog("서버 목록을 불러오지 못했습니다: " + ex.Message);
            }

            if (loadNumber == _remoteLoadNumber)
            {
                _isLoadingRows = false;
            }
        }

        private async Task LoadNextRemoteFoldersAsync(string folderPath, int loadNumber)
        {
            List<FolderItem> subFolders = await _api.GetChildFoldersAsync(folderPath, _lastFolderName, PageSize);
            if (loadNumber != _remoteLoadNumber)
            {
                return; // 다른 폴더로 옮겨 감. 이 결과는 버립니다.
            }

            foreach (FolderItem subFolder in subFolders)
            {
                AddRemoteFolderRow(subFolder);
            }
            if (subFolders.Count > 0)
            {
                _lastFolderName = subFolders[subFolders.Count - 1].Name;
            }
            _hasMoreFolders = subFolders.Count == PageSize; // 꽉 차게 왔으면 더 있을 수 있음
            if (_hasMoreFolders)
            {
                lblStatus.Text = "서버 " + folderPath + "  ·  스크롤하면 폴더를 더 불러옵니다";
            }
        }

        private void AddRemoteFolderRow(FolderItem folder)
        {
            string fileCountText = folder.FileCount.ToString("N0") + "개";
            int rowIndex = gridRemote.Rows.Add(FileIcons.GetImage(FileIcons.Folder), folder.Name, fileCountText, "폴더", "", "");
            DataGridViewRow row = gridRemote.Rows[rowIndex];
            row.Tag = folder;
        }

        private async Task LoadNextRemoteFilesAsync(string folderPath, int loadNumber)
        {
            List<FileItem> files = await _api.GetFilesAsync(folderPath, _lastFileName, PageSize);
            if (loadNumber != _remoteLoadNumber)
            {
                return; // 다른 폴더로 옮겨 감. 이 결과는 버립니다.
            }

            foreach (FileItem file in files)
            {
                AddRemoteFileRow(file);
            }
            if (files.Count > 0)
            {
                _lastFileName = files[files.Count - 1].FileName;
            }
            _hasMoreFiles = files.Count == PageSize; // 꽉 차게 왔으면 더 있을 수 있음
            _loadedFileCount += files.Count;

            lblStatus.Text = "서버 " + folderPath + "  ·  파일 " + _loadedFileCount.ToString("N0") + "개";
            if (_hasMoreFiles)
            {
                lblStatus.Text += "  ·  스크롤하면 더 불러옵니다";
            }
        }

        private void AddRemoteFileRow(FileItem file)
        {
            string size = DisplayText.FileSize(file.FileSize);
            string type = Path.GetExtension(file.FileName).TrimStart('.').ToUpper();
            string modifiedAt = DisplayText.DateTime(file.ModifiedAt);
            string uploadedBy = file.UploadedBy ?? "기록 없음"; // 이 프로그램을 거치지 않고 생기거나 바뀐 파일
            int rowIndex = gridRemote.Rows.Add(FileIcons.GetImage(FileIcons.ForFile(file.FileName)), file.FileName, size, type, modifiedAt, uploadedBy);
            gridRemote.Rows[rowIndex].Tag = file;
        }

        /// <summary>스크롤이 목록 바닥 근처에 오면 다음 폴더나 파일들을 불러옵니다.</summary>
        private async void gridRemote_Scroll(object? sender, ScrollEventArgs e)
        {
            if (gridRemote.RowCount == 0)
            {
                return;
            }

            int lastVisibleRow = gridRemote.FirstDisplayedScrollingRowIndex + gridRemote.DisplayedRowCount(false);
            bool nearBottom = lastVisibleRow >= gridRemote.RowCount - 20;
            if (nearBottom)
            {
                await LoadNextRemoteRowsAsync();
            }
        }

        /// <summary>서버 목록에서 줄을 두 번 눌렀을 때: 폴더면 들어가고, 파일이면 내려받습니다.</summary>
        private async void gridRemote_CellDoubleClick(object? sender, DataGridViewCellEventArgs e)
        {
            if (e.RowIndex < 0)
            {
                return;
            }

            object? item = gridRemote.Rows[e.RowIndex].Tag;
            if (item is FolderItem folder)
            {
                await OpenRemoteSubFolderAsync(folder);
                return;
            }
            if (item is FileItem file)
            {
                AddDownloadsToQueue(new List<FileItem> { file }, _currentLocalFolder);
                await StartTransfersIfAutoAsync();
            }
        }

        /// <summary>
        /// 지금 폴더의 하위 폴더로 들어갑니다.
        /// 트리에서 그 폴더 노드를 찾아 고르면, 트리 쪽(AfterSelect)이 목록을 불러옵니다.
        /// </summary>
        private async Task OpenRemoteSubFolderAsync(FolderItem subFolder)
        {
            TreeNode? parentNode = treeRemote.SelectedNode;
            if (parentNode == null)
            {
                return;
            }

            if (IsNotLoadedYet(parentNode))
            {
                await ReloadRemoteChildNodesAsync(parentNode);
            }
            parentNode.Expand();

            TreeNode? childNode = FindChildNode(parentNode, subFolder.Path);
            if (childNode == null)
            {
                // 폴더가 많아서 트리는 아직 거기까지 불러오지 않음 → 이 폴더만 맨 위에 넣음
                childNode = CreateRemoteFolderNode(subFolder);
                parentNode.Nodes.Insert(0, childNode);
            }
            treeRemote.SelectedNode = childNode;
        }

        private void gridRemote_KeyDown(object? sender, KeyEventArgs e)
        {
            if (e.KeyCode == Keys.Back)
            {
                GoUpRemoteFolder();
                e.Handled = true;
            }
        }

        /// <summary>[이 파일의 업로드 기록 보기]: 기록 창을 열어 이 파일에 내가 한 일을 전체 기간에서 봅니다.</summary>
        private void menuRemoteHistory_Click(object? sender, EventArgs e)
        {
            FileItem? file = null;
            if (gridRemote.CurrentRow != null)
            {
                file = gridRemote.CurrentRow.Tag as FileItem;
            }
            if (file == null)
            {
                lblStatus.Text = "기록을 볼 파일을 서버 목록에서 먼저 고르세요.";
                return;
            }

            using (var historyForm = new UploadHistoryForm(_api))
            {
                historyForm.ShowFileHistory(file);
                historyForm.ShowDialog(this);
            }
        }

        // ═════════════════════════ 끌어다 놓기 (Drag & Drop) ═════════════════════════
        //
        //   내 PC 목록 / Windows 탐색기  →  서버 목록·서버 트리·전송 대기열 : 올리기
        //   서버 목록                    →  내 PC 목록                     : 내려받기
        //   서버 목록                    →  서버 목록의 폴더 줄·서버 트리  : 옮기기 (파일, 폴더 통째)

        /// <summary>내 PC 목록에서 마우스를 누른 곳을 기억합니다. (조금 움직이면 끌기 시작)</summary>
        private void gridLocal_MouseDown(object? sender, MouseEventArgs e)
        {
            _localDragBox = MakeDragBox(gridLocal, e);
        }

        private void gridLocal_MouseMove(object? sender, MouseEventArgs e)
        {
            if (!IsDragStarted(_localDragBox, e))
            {
                return;
            }
            _localDragBox = Rectangle.Empty;

            string[] paths = GetSelectedLocalPaths();
            if (paths.Length == 0)
            {
                return;
            }
            // Windows 탐색기와 같은 "파일 목록" 형식으로 끌기 → 서버 쪽에 놓으면 올리기
            var data = new DataObject(DataFormats.FileDrop, paths);
            gridLocal.DoDragDrop(data, DragDropEffects.Copy);
        }

        private void gridRemote_MouseDown(object? sender, MouseEventArgs e)
        {
            _remoteDragBox = MakeDragBox(gridRemote, e);
        }

        private void gridRemote_MouseMove(object? sender, MouseEventArgs e)
        {
            if (!IsDragStarted(_remoteDragBox, e))
            {
                return;
            }
            _remoteDragBox = Rectangle.Empty;

            if (gridRemote.SelectedRows.Count == 0)
            {
                return;
            }
            // 서버 파일은 내 PC에 없으므로 "서버에서 끌었다"는 표시만 담습니다.
            // 내 PC 쪽에 놓으면 내려받기(Copy), 서버 폴더에 놓으면 옮기기(Move)
            var data = new DataObject(RemoteDragFormat, "서버 파일");
            gridRemote.DoDragDrop(data, DragDropEffects.Copy | DragDropEffects.Move);
        }

        /// <summary>
        /// 마우스를 줄 위에서 눌렀으면, 누른 곳 둘레에 작은 사각형을 만듭니다.
        /// 마우스가 이 사각형 밖으로 나가면 "끌기"로 봅니다. (그냥 클릭과 구분하려고)
        /// </summary>
        private static Rectangle MakeDragBox(DataGridView grid, MouseEventArgs e)
        {
            DataGridView.HitTestInfo hit = grid.HitTest(e.X, e.Y);
            if (e.Button != MouseButtons.Left || hit.RowIndex < 0)
            {
                return Rectangle.Empty;
            }

            Size dragSize = SystemInformation.DragSize;
            var topLeft = new Point(e.X - dragSize.Width / 2, e.Y - dragSize.Height / 2);
            return new Rectangle(topLeft, dragSize);
        }

        private static bool IsDragStarted(Rectangle dragBox, MouseEventArgs e)
        {
            if (e.Button != MouseButtons.Left || dragBox == Rectangle.Empty)
            {
                return false;
            }
            return !dragBox.Contains(e.X, e.Y);
        }

        /// <summary>
        /// 서버 쪽(목록, 트리, 대기열) 위로 끌고 왔을 때 커서 모양:
        ///   내 PC 파일                 → "복사" (올리기)
        ///   서버 목록에서 끈 것        → "옮기기" (대기열 위는 놓을 수 없음)
        /// </summary>
        private void Remote_DragEnter(object? sender, DragEventArgs e)
        {
            e.Effect = DragDropEffects.None;
            if (e.Data == null)
            {
                return;
            }
            if (e.Data.GetDataPresent(DataFormats.FileDrop))
            {
                e.Effect = DragDropEffects.Copy;
                return;
            }
            if (e.Data.GetDataPresent(RemoteDragFormat) && sender != gridQueue)
            {
                e.Effect = DragDropEffects.Move;
            }
        }

        /// <summary>
        /// 서버 목록에 놓았을 때:
        ///   내 PC 파일  → 폴더 줄 위면 그 폴더에, 아니면 지금 보고 있는 폴더에 올립니다.
        ///   서버 목록에서 끈 것 → 폴더 줄 위에 놓았을 때만 그 폴더로 옮깁니다.
        /// </summary>
        private async void gridRemote_DragDrop(object? sender, DragEventArgs e)
        {
            if (_currentRemoteFolder == null || e.Data == null)
            {
                return;
            }

            FolderItem? folderUnderMouse = null;
            Point point = gridRemote.PointToClient(new Point(e.X, e.Y));
            DataGridView.HitTestInfo hit = gridRemote.HitTest(point.X, point.Y);
            if (hit.RowIndex >= 0 && gridRemote.Rows[hit.RowIndex].Tag is FolderItem folder)
            {
                folderUnderMouse = folder;
            }

            if (e.Data.GetDataPresent(RemoteDragFormat))
            {
                if (folderUnderMouse != null)
                {
                    await MoveSelectedRemoteItemsAsync(folderUnderMouse.Path);
                }
                return;
            }

            string[]? paths = e.Data.GetData(DataFormats.FileDrop) as string[];
            if (paths == null)
            {
                return;
            }
            string targetFolder = _currentRemoteFolder.Path;
            if (folderUnderMouse != null)
            {
                targetFolder = folderUnderMouse.Path;
            }
            AddUploadsToQueue(paths, targetFolder);
            await StartTransfersIfAutoAsync();
        }

        /// <summary>서버 트리에 놓았을 때: 내 PC 파일이면 그 폴더에 올리고, 서버 목록에서 끈 것이면 그 폴더로 옮깁니다.</summary>
        private async void treeRemote_DragDrop(object? sender, DragEventArgs e)
        {
            if (e.Data == null)
            {
                return;
            }

            Point point = treeRemote.PointToClient(new Point(e.X, e.Y));
            TreeNode? node = treeRemote.GetNodeAt(point);
            FolderItem? folder = null;
            if (node != null)
            {
                folder = node.Tag as FolderItem;
            }
            if (folder == null)
            {
                return; // 빈 곳이나 "불러오는 중..." 노드에 놓음
            }

            if (e.Data.GetDataPresent(RemoteDragFormat))
            {
                await MoveSelectedRemoteItemsAsync(folder.Path);
                return;
            }

            string[]? paths = e.Data.GetData(DataFormats.FileDrop) as string[];
            if (paths == null)
            {
                return;
            }
            AddUploadsToQueue(paths, folder.Path);
            await StartTransfersIfAutoAsync();
        }

        /// <summary>전송 대기열에 놓았을 때: 지금 보고 있는 서버 폴더에 올립니다.</summary>
        private async void gridQueue_DragDrop(object? sender, DragEventArgs e)
        {
            string[]? paths = e.Data?.GetData(DataFormats.FileDrop) as string[];
            if (paths == null)
            {
                return;
            }
            await UploadToCurrentRemoteFolderAsync(paths);
        }

        /// <summary>서버 파일을 내 PC 목록 위로 끌고 왔을 때</summary>
        private void gridLocal_DragEnter(object? sender, DragEventArgs e)
        {
            if (e.Data != null && e.Data.GetDataPresent(RemoteDragFormat))
            {
                e.Effect = DragDropEffects.Copy;
            }
            else
            {
                e.Effect = DragDropEffects.None;
            }
        }

        /// <summary>서버 파일을 내 PC 목록에 놓았을 때: 폴더 줄 위면 그 폴더로, 아니면 지금 보고 있는 폴더로 내려받습니다.</summary>
        private async void gridLocal_DragDrop(object? sender, DragEventArgs e)
        {
            string targetFolder = _currentLocalFolder;
            Point point = gridLocal.PointToClient(new Point(e.X, e.Y));
            DataGridView.HitTestInfo hit = gridLocal.HitTest(point.X, point.Y);
            if (hit.RowIndex >= 0 && gridLocal.Rows[hit.RowIndex].Tag is DirectoryInfo folder)
            {
                targetFolder = folder.FullName;
            }

            AddDownloadsToQueue(GetSelectedRemoteFiles(), targetFolder);
            await StartTransfersIfAutoAsync();
        }

        /// <summary>오른쪽 버튼으로 줄을 누르면 그 줄을 고릅니다. (오른쪽 클릭 메뉴가 그 줄에 대해 동작하게)</summary>
        private void Grid_CellMouseDown(object? sender, DataGridViewCellMouseEventArgs e)
        {
            DataGridView? grid = sender as DataGridView;
            if (grid == null || e.Button != MouseButtons.Right || e.RowIndex < 0)
            {
                return;
            }

            DataGridViewRow row = grid.Rows[e.RowIndex];
            if (!row.Selected)
            {
                grid.ClearSelection();
                row.Selected = true;
            }
            grid.CurrentCell = row.Cells[0];
        }

        // ═════════════════════════ 올리기: 전송 대기열에 넣기 ═════════════════════════

        /// <summary>툴바 [파일 올리기]: 파일 고르는 창을 띄웁니다.</summary>
        private async void UploadFiles_Click(object? sender, EventArgs e)
        {
            using (var dialog = new OpenFileDialog())
            {
                dialog.Title = "서버에 올릴 파일 선택";
                dialog.Multiselect = true;
                dialog.InitialDirectory = _currentLocalFolder;

                if (dialog.ShowDialog(this) != DialogResult.OK)
                {
                    return;
                }
                await UploadToCurrentRemoteFolderAsync(dialog.FileNames);
            }
        }

        /// <summary>툴바 [폴더 올리기]: 폴더 고르는 창을 띄웁니다. 폴더 안의 파일을 하위 폴더까지 통째로 올립니다.</summary>
        private async void UploadFolder_Click(object? sender, EventArgs e)
        {
            using (var dialog = new FolderBrowserDialog())
            {
                dialog.Description = "서버에 통째로 올릴 폴더 선택";
                dialog.UseDescriptionForTitle = true;
                dialog.Multiselect = true;
                dialog.InitialDirectory = _currentLocalFolder;

                if (dialog.ShowDialog(this) != DialogResult.OK)
                {
                    return;
                }
                await UploadToCurrentRemoteFolderAsync(dialog.SelectedPaths);
            }
        }

        /// <summary>지금 보고 있는 서버 폴더에 올립니다. (대기열에 넣고, 설정에 따라 바로 전송)</summary>
        private async Task UploadToCurrentRemoteFolderAsync(string[] localPaths)
        {
            if (_currentRemoteFolder == null)
            {
                MessageBox.Show(this, "올릴 서버 폴더를 오른쪽에서 먼저 고르세요.", "알림",
                    MessageBoxButtons.OK, MessageBoxIcon.Information);
                return;
            }

            AddUploadsToQueue(localPaths, _currentRemoteFolder.Path);
            await StartTransfersIfAutoAsync();
        }

        /// <summary>
        /// 파일·폴더를 전송 대기열에 넣습니다.
        /// 폴더는 안의 파일을 하나씩 넣고, 서버에도 같은 이름의 폴더 밑으로 올라가게 합니다.
        ///   예) 내 PC "D:\사진\2026" 폴더를 서버 "/images" 에 놓으면 → 서버 "/images/2026/..." 에 올라감
        /// </summary>
        private void AddUploadsToQueue(string[] localPaths, string remoteFolderPath)
        {
            if (_uploadMode == null)
            {
                MessageBox.Show(this, "파일을 올릴 권한이 없습니다. 관리자에게 요청하세요.", "알림",
                    MessageBoxButtons.OK, MessageBoxIcon.Information);
                return;
            }

            int countBefore = gridQueue.RowCount;

            foreach (string path in localPaths)
            {
                if (File.Exists(path))
                {
                    AddUploadRow(path, remoteFolderPath, _uploadMode);
                    continue;
                }
                if (!Directory.Exists(path))
                {
                    continue;
                }

                string folderName = Path.GetFileName(path.TrimEnd('\\'));
                if (folderName == "")
                {
                    AddLog("드라이브 전체(" + path + ")는 올릴 수 없습니다. 폴더를 골라 주세요.");
                    continue;
                }
                AddFolderUploadRows(path, CombineRemotePath(remoteFolderPath, folderName), _uploadMode);
            }

            int addedCount = gridQueue.RowCount - countBefore;
            AddLog(addedCount + "개 파일을 전송 대기열에 넣었습니다. (→ 서버 " + remoteFolderPath + ")");
            UpdateTransferTabTitles();

            // 전송 창이 닫혀 있었으면 열어서 보여줍니다.
            menuViewTransfers.Checked = true;
            tabTransfer.SelectedTab = tabQueue;
        }

        /// <summary>폴더 안의 파일(숨김 파일 제외)을 하위 폴더까지 모두 대기열에 넣습니다.</summary>
        private void AddFolderUploadRows(string localFolder, string remoteFolder, string uploadMode)
        {
            string[] files;
            string[] subFolders;
            try
            {
                files = Directory.GetFiles(localFolder);
                subFolders = Directory.GetDirectories(localFolder);
            }
            catch (Exception ex)
            {
                AddLog("폴더를 읽을 수 없어 건너뜁니다: " + localFolder + " (" + ex.Message + ")");
                return;
            }

            foreach (string file in files)
            {
                if (!IsHidden(file))
                {
                    AddUploadRow(file, remoteFolder, uploadMode);
                }
            }
            foreach (string subFolder in subFolders)
            {
                if (!IsHidden(subFolder))
                {
                    AddFolderUploadRows(subFolder, CombineRemotePath(remoteFolder, Path.GetFileName(subFolder)), uploadMode);
                }
            }
        }

        /// <summary>접속은 줄의 Tag 에 붙여 둡니다. 기다리는 동안 접속을 바꿔도 이 파일은 넣을 때의 접속으로 올라갑니다.</summary>
        private void AddUploadRow(string localPath, string remoteFolder, string uploadMode)
        {
            string size = DisplayText.FileSize(new FileInfo(localPath).Length);
            int rowIndex = gridQueue.Rows.Add(DirectionUpload, DisplayText.UploadMode(uploadMode), localPath, remoteFolder, size, StatusWaiting);
            gridQueue.Rows[rowIndex].Tag = uploadMode;
        }

        // ═════════════════════════ 내려받기: 전송 대기열에 넣기 ═════════════════════════

        /// <summary>툴바·메뉴 [내려받기]: 서버 목록에서 고른 파일을 내 PC 의 지금 폴더로 내려받습니다.</summary>
        private async void Download_Click(object? sender, EventArgs e)
        {
            List<FileItem> files = GetSelectedRemoteFiles();
            if (files.Count == 0)
            {
                MessageBox.Show(this, "내려받을 파일을 오른쪽 서버 목록에서 먼저 고르세요.", "알림",
                    MessageBoxButtons.OK, MessageBoxIcon.Information);
                return;
            }

            AddDownloadsToQueue(files, _currentLocalFolder);
            await StartTransfersIfAutoAsync();
        }

        /// <summary>
        /// 서버 목록에서 고른 파일들. 폴더 줄은 뺍니다. (폴더 통째로 내려받기·지우기는 아직 안 됨)
        /// </summary>
        private List<FileItem> GetSelectedRemoteFiles()
        {
            var files = new List<FileItem>();
            bool folderSelected = false;
            foreach (DataGridViewRow row in gridRemote.SelectedRows)
            {
                if (row.Tag is FileItem file)
                {
                    files.Add(file);
                }
                else if (row.Tag is FolderItem)
                {
                    folderSelected = true;
                }
            }

            if (folderSelected)
            {
                AddLog("폴더는 건너뜁니다. 폴더 통째로 내려받기·지우기는 아직 지원하지 않습니다.");
            }
            files.Reverse(); // SelectedRows 는 나중에 고른 줄이 앞에 와서, 고른 순서대로 되돌립니다.
            return files;
        }

        /// <summary>
        /// 서버 파일들을 내려받기 대기열에 넣습니다. 내 PC 에 같은 이름 파일이 있으면 덮어쓸지 한 번 묻습니다.
        /// </summary>
        private void AddDownloadsToQueue(List<FileItem> files, string localFolder)
        {
            if (files.Count == 0)
            {
                return;
            }
            if (!Directory.Exists(localFolder))
            {
                MessageBox.Show(this, "내려받을 내 PC 폴더를 왼쪽에서 먼저 고르세요.", "알림",
                    MessageBoxButtons.OK, MessageBoxIcon.Information);
                return;
            }

            bool overwrite = AskOverwriteLocalFiles(files, localFolder);
            int addedCount = 0;
            foreach (FileItem file in files)
            {
                string localPath = Path.Combine(localFolder, file.FileName);
                if (File.Exists(localPath) && !overwrite)
                {
                    continue;
                }
                string size = DisplayText.FileSize(file.FileSize);
                gridQueue.Rows.Add(DirectionDownload, "-", localPath, file.FolderPath, size, StatusWaiting);
                addedCount++;
            }

            AddLog(addedCount + "개 파일을 내려받기 대기열에 넣었습니다. (→ 내 PC " + localFolder + ")");
            UpdateTransferTabTitles();
            menuViewTransfers.Checked = true;
            tabTransfer.SelectedTab = tabQueue;
        }

        /// <summary>내 PC 에 이미 있는 파일이 있으면 덮어쓸지 묻습니다. 없으면 묻지 않고 true.</summary>
        private bool AskOverwriteLocalFiles(List<FileItem> files, string localFolder)
        {
            var existingNames = new List<string>();
            foreach (FileItem file in files)
            {
                if (File.Exists(Path.Combine(localFolder, file.FileName)))
                {
                    existingNames.Add(file.FileName);
                }
            }
            if (existingNames.Count == 0)
            {
                return true;
            }

            DialogResult answer = MessageBox.Show(this,
                "내 PC 에 같은 이름의 파일이 " + existingNames.Count + "개 있습니다.\n\n"
                + MakeNameListText(existingNames) + "\n\n"
                + "덮어쓸까요?\n([아니요]를 누르면 이 파일들은 건너뛰고 나머지만 받습니다)",
                "덮어쓰기 확인", MessageBoxButtons.YesNo, MessageBoxIcon.Question);
            return answer == DialogResult.Yes;
        }

        /// <summary>확인 창에 보여줄 파일 이름 목록. 너무 많으면 10개까지만 보여주고 "외 N개".</summary>
        private static string MakeNameListText(List<string> names)
        {
            const int maxShown = 10;
            var lines = new List<string>();
            for (int index = 0; index < names.Count && index < maxShown; index++)
            {
                lines.Add("  · " + names[index]);
            }
            if (names.Count > maxShown)
            {
                lines.Add("  · 외 " + (names.Count - maxShown) + "개");
            }
            return string.Join("\n", lines);
        }

        /// <summary>서버 경로 잇기: ("/", "images") → "/images", ("/images", "2026") → "/images/2026"</summary>
        private static string CombineRemotePath(string folderPath, string childName)
        {
            if (folderPath == "/")
            {
                return "/" + childName;
            }
            return folderPath + "/" + childName;
        }

        // ── 전송 대기열 오른쪽 클릭 메뉴 ──

        /// <summary>고른 파일을 대기열에서 뺍니다. (지금 보내는 중인 파일은 빼지 않음)</summary>
        private void menuQueueRemove_Click(object? sender, EventArgs e)
        {
            var rowsToRemove = new List<DataGridViewRow>();
            foreach (DataGridViewRow row in gridQueue.SelectedRows)
            {
                if (GetQueueStatus(row) == StatusWaiting)
                {
                    rowsToRemove.Add(row);
                }
            }
            RemoveQueueRows(rowsToRemove);
        }

        private void menuQueueClear_Click(object? sender, EventArgs e)
        {
            var rowsToRemove = new List<DataGridViewRow>();
            foreach (DataGridViewRow row in gridQueue.Rows)
            {
                if (GetQueueStatus(row) == StatusWaiting)
                {
                    rowsToRemove.Add(row);
                }
            }
            RemoveQueueRows(rowsToRemove);
        }

        private void RemoveQueueRows(List<DataGridViewRow> rows)
        {
            foreach (DataGridViewRow row in rows)
            {
                gridQueue.Rows.Remove(row);
            }
            AddLog(rows.Count + "개 파일을 대기열에서 뺐습니다.");
            UpdateTransferTabTitles();
        }

        // ═════════════════════════ 전송 실행 (기록 남기기) ═════════════════════════

        private async void StartTransfer_Click(object? sender, EventArgs e)
        {
            await StartTransfersAsync();
        }

        /// <summary>[멈춤]: 지금 보내는 파일까지만 보내고 멈춥니다. 나머지는 대기열에 남습니다.</summary>
        private void StopTransfer_Click(object? sender, EventArgs e)
        {
            if (!_isTransferring)
            {
                return;
            }
            _stopRequested = true;
            AddLog("지금 보내는 파일까지만 보내고 멈춥니다.");
        }

        /// <summary>[전송] 메뉴의 "목록에 넣으면 바로 전송"이 켜져 있으면 전송을 시작합니다.</summary>
        private async Task StartTransfersIfAutoAsync()
        {
            if (menuAutoStart.Checked)
            {
                await StartTransfersAsync();
            }
        }

        /// <summary>
        /// 대기열에서 "대기" 상태인 파일을 위에서부터 하나씩 보냅니다.
        /// 끝난 파일은 [끝난 전송] 탭으로 옮깁니다.
        /// 보내는 도중에 대기열에 새로 넣은 파일도 이어서 보냅니다.
        /// </summary>
        private async Task StartTransfersAsync()
        {
            if (_isTransferring)
            {
                return; // 이미 보내는 중. 새로 넣은 파일은 지금 돌고 있는 반복에서 함께 보냅니다.
            }

            _isTransferring = true;
            _stopRequested = false;
            SetTransferButtons(true);

            int successCount = 0;
            int failCount = 0;
            while (!_stopRequested)
            {
                DataGridViewRow? row = FindNextWaitingRow();
                if (row == null)
                {
                    break; // 더 보낼 파일이 없음
                }

                ShowTransferProgress(successCount + failCount);
                TransferResult result = await TransferOneFileAsync(row);
                MoveQueueRowToDone(row, result);

                if (result.Success)
                {
                    successCount++;
                }
                else
                {
                    failCount++;
                }
            }

            await _api.CloseFtpAsync();
            _isTransferring = false;
            SetTransferButtons(false);

            if (successCount + failCount > 0)
            {
                AddLog("전송 끝: 성공 " + successCount + "개, 실패 " + failCount + "개");
            }
            if (failCount > 0)
            {
                tabTransfer.SelectedTab = tabDone; // 실패 이유를 바로 볼 수 있게
            }
            if (successCount > 0)
            {
                // 올라간 파일·내려받은 파일이 양쪽 목록에 보이게
                ShowLocalFolder(_currentLocalFolder);
                await RefreshCurrentRemoteFolderAsync();
            }
        }

        private DataGridViewRow? FindNextWaitingRow()
        {
            foreach (DataGridViewRow row in gridQueue.Rows)
            {
                if (GetQueueStatus(row) == StatusWaiting)
                {
                    return row;
                }
            }
            return null;
        }

        private int CountWaitingRows()
        {
            int waitingCount = 0;
            foreach (DataGridViewRow row in gridQueue.Rows)
            {
                if (GetQueueStatus(row) == StatusWaiting)
                {
                    waitingCount++;
                }
            }
            return waitingCount;
        }

        /// <summary>
        /// 상태 표시줄 글자: 몇 번째 파일인지 (끝낸 수 + 1 / 끝낸 수 + 남은 수)
        /// 진행 막대는 지금 보내거나 받는 파일 하나의 % 를 보여줍니다. (ShowFileProgress)
        /// </summary>
        private void ShowTransferProgress(int finishedCount)
        {
            int totalCount = finishedCount + CountWaitingRows();
            _transferCountText = (finishedCount + 1) + " / " + totalCount;
            progressTransfer.Maximum = 100;
            progressTransfer.Value = 0;
            lblStatus.Text = "전송 중... " + _transferCountText;
        }

        /// <summary>
        /// 올리거나 내려받는 중인 파일 하나의 진행 상황을 대기열 줄의 "상태" 칸과 상태 표시줄에 보여줍니다.
        /// 예: 올리기 "준비 중" → "보내는 중 45%" → "마무리 중", 내려받기 "준비 중" → "받는 중 45%"
        /// 준비·마무리에서 오래 멈춰 있으면 파일이 아니라 서버와 주고받는 쪽이 느린 것입니다.
        /// </summary>
        private void ShowFileProgress(DataGridViewRow row, TransferProgress progress)
        {
            int percent = 100;
            if (progress.TotalBytes > 0)
            {
                percent = (int)(progress.SentBytes * 100 / progress.TotalBytes);
            }
            if (percent > 100)
            {
                percent = 100; // 저장소의 파일이 목록보다 클 때 (진행 막대는 100 을 넘길 수 없음)
            }

            string text = progress.Stage;
            bool moving = progress.Stage == TransferProgress.StageSending || progress.Stage == TransferProgress.StageReceiving;
            if (moving)
            {
                text = progress.Stage + " " + percent + "%";
            }

            SetQueueStatus(row, text);
            progressTransfer.Value = percent;
            lblStatus.Text = "전송 중... " + _transferCountText + " · " + text;
        }

        /// <summary>전송 중에는 [멈춤]만, 아닐 때는 [전송 시작]만 누를 수 있게 합니다.</summary>
        private void SetTransferButtons(bool transferring)
        {
            tbStartTransfer.Enabled = !transferring;
            menuTransferStart.Enabled = !transferring;
            tbStopTransfer.Enabled = transferring;
            menuTransferStop.Enabled = transferring;
            progressTransfer.Visible = transferring;
        }

        private string GetQueueStatus(DataGridViewRow row)
        {
            return Convert.ToString(row.Cells[colQueueStatus.Index].Value) ?? "";
        }

        private void SetQueueStatus(DataGridViewRow row, string status)
        {
            row.Cells[colQueueStatus.Index].Value = status;
        }

        /// <summary>대기열 한 줄을 "방향" 칸에 따라 올리거나 내려받습니다.</summary>
        private async Task<TransferResult> TransferOneFileAsync(DataGridViewRow row)
        {
            string direction = Convert.ToString(row.Cells[colQueueDirection.Index].Value) ?? "";
            if (direction == DirectionDownload)
            {
                return await DownloadOneFileAsync(row);
            }
            return await UploadOneFileAsync(row);
        }

        /// <summary>
        /// 파일 하나를 내려받습니다.
        /// 저장소가 S3 이면 저장소에서 바로, SFTP 이면 서버(API)에서 받아 임시 파일에 쓰고, 다 받으면 진짜 이름으로 바꿉니다. (ApiClient.DownloadFileAsync)
        /// 서버가 "누가 내려받았는지" 기록합니다.
        /// </summary>
        private async Task<TransferResult> DownloadOneFileAsync(DataGridViewRow row)
        {
            string localPath = Convert.ToString(row.Cells[colQueueLocal.Index].Value) ?? "";
            string folderPath = Convert.ToString(row.Cells[colQueueRemote.Index].Value) ?? "/";
            string fileName = Path.GetFileName(localPath);

            SetQueueStatus(row, TransferProgress.StagePreparing);
            var progress = new Progress<TransferProgress>(value => ShowFileProgress(row, value));
            DownloadResult result;
            try
            {
                result = await _api.DownloadFileAsync(folderPath, fileName, localPath, progress);
            }
            catch (ApiException ex)
            {
                return TransferResult.Failed(ex.Message);
            }
            catch (IOException ex)
            {
                return TransferResult.Failed("내 PC에 저장할 수 없음: " + ex.Message);
            }
            catch (UnauthorizedAccessException ex)
            {
                return TransferResult.Failed("내 PC 폴더에 쓸 권한이 없음: " + ex.Message);
            }
            catch (NotSupportedException ex)
            {
                // 서버 파일 이름에 Windows 에서 쓸 수 없는 글자(: ? * 등)가 있을 때
                return TransferResult.Failed("Windows 에서 쓸 수 없는 파일 이름: " + ex.Message);
            }

            AddLog(DownloadTimeText(fileName, result));
            return TransferResult.Succeeded("내려받음");
        }

        /// <summary>
        /// 파일 하나를 올립니다.
        /// 일반 접속이면 저장소로 바로, 트랜스코딩 접속이면 업체 FTP 로 갑니다. (ApiClient.UploadFileAsync)
        /// 서버가 확인하고 기록을 남긴 뒤에 응답하므로, 성공 응답을 받았으면 저장이 끝난 것입니다.
        /// </summary>
        private async Task<TransferResult> UploadOneFileAsync(DataGridViewRow row)
        {
            string localPath = Convert.ToString(row.Cells[colQueueLocal.Index].Value) ?? "";
            string folderPath = Convert.ToString(row.Cells[colQueueRemote.Index].Value) ?? "/";
            string uploadMode = (string)row.Tag!;

            SetQueueStatus(row, TransferProgress.StagePreparing);
            var progress = new Progress<TransferProgress>(value => ShowFileProgress(row, value));
            UploadResult result;
            try
            {
                result = await _api.UploadFileAsync(localPath, folderPath, uploadMode, progress);
            }
            catch (ApiException ex)
            {
                return TransferResult.Failed(ex.Message);
            }
            catch (IOException ex)
            {
                return TransferResult.Failed("내 PC에서 파일을 열 수 없음: " + ex.Message);
            }
            catch (UnauthorizedAccessException ex)
            {
                return TransferResult.Failed("내 PC에서 파일을 열 권한이 없음: " + ex.Message);
            }

            AddLog(UploadTimeText(Path.GetFileName(localPath), result));
            return TransferResult.Succeeded(DisplayText.FileAction(result.Record.Action));
        }

        /// <summary>로그에 남길 단계별 걸린 시간. 예: "올림 보고서.pdf: 준비 0.05초 · 보내기 0.01초 · 마무리 0.12초"</summary>
        private static string UploadTimeText(string fileName, UploadResult result)
        {
            string text = "올림 " + fileName + ": 준비 " + SecondsText(result.PrepareTime)
                + " · 보내기 " + SecondsText(result.SendTime);
            if (result.FinishTime > TimeSpan.Zero)
            {
                text += " · 마무리 " + SecondsText(result.FinishTime);
            }
            return text;
        }

        /// <summary>로그에 남길 단계별 걸린 시간. 예: "받음 보고서.pdf (저장소에서 바로): 준비 0.05초 · 받기 0.30초"</summary>
        private static string DownloadTimeText(string fileName, DownloadResult result)
        {
            string route = "서버를 거쳐";
            if (result.Direct)
            {
                route = "저장소에서 바로";
            }
            return "받음 " + fileName + " (" + route + "): 준비 " + SecondsText(result.PrepareTime)
                + " · 받기 " + SecondsText(result.ReceiveTime);
        }

        private static string SecondsText(TimeSpan time)
        {
            return time.TotalSeconds.ToString("0.00") + "초";
        }

        // ═════════════════════════ 끝난 전송 ═════════════════════════

        /// <summary>대기열의 줄을 [끝난 전송] 목록으로 옮깁니다. 실패면 빨간 글자와 실패 이유를 남깁니다.</summary>
        private void MoveQueueRowToDone(DataGridViewRow queueRow, TransferResult result)
        {
            string direction = Convert.ToString(queueRow.Cells[colQueueDirection.Index].Value) ?? "";
            string modeText = Convert.ToString(queueRow.Cells[colQueueMode.Index].Value) ?? "";
            string localPath = Convert.ToString(queueRow.Cells[colQueueLocal.Index].Value) ?? "";
            string remoteFolder = Convert.ToString(queueRow.Cells[colQueueRemote.Index].Value) ?? "";
            string size = Convert.ToString(queueRow.Cells[colQueueSize.Index].Value) ?? "";
            string time = System.DateTime.Now.ToString("yyyy-MM-dd HH:mm:ss");

            string resultText;
            string reasonText;
            if (result.Success)
            {
                resultText = "성공 (" + result.Message + ")";
                reasonText = "";
                AddLog(direction + ": " + Path.GetFileName(localPath) + "  (서버 " + remoteFolder + ", " + result.Message + ")");
            }
            else
            {
                resultText = "실패";
                reasonText = result.Message;
                AddLog("실패: " + Path.GetFileName(localPath) + " - " + result.Message);
            }

            int rowIndex = gridDone.Rows.Add(time, direction, modeText, localPath, remoteFolder, size, resultText, reasonText);
            gridDone.Rows[rowIndex].Tag = queueRow.Tag; // 올리기의 접속 (다시 시도할 때 같은 접속으로)
            if (!result.Success)
            {
                gridDone.Rows[rowIndex].DefaultCellStyle.ForeColor = _failedRowColor;
                gridDone.Rows[rowIndex].Cells[colDoneReason.Index].ToolTipText = reasonText;
            }

            gridQueue.Rows.Remove(queueRow);
            UpdateTransferTabTitles();
        }

        /// <summary>[실패한 전송 다시 시도]: 실패한 파일을 다시 대기열에 넣습니다.</summary>
        private async void RetryFailed_Click(object? sender, EventArgs e)
        {
            var failedRows = new List<DataGridViewRow>();
            foreach (DataGridViewRow row in gridDone.Rows)
            {
                string resultText = Convert.ToString(row.Cells[colDoneResult.Index].Value) ?? "";
                if (resultText == "실패")
                {
                    failedRows.Add(row);
                }
            }

            if (failedRows.Count == 0)
            {
                lblStatus.Text = "실패한 전송이 없습니다.";
                return;
            }

            foreach (DataGridViewRow row in failedRows)
            {
                string direction = Convert.ToString(row.Cells[colDoneDirection.Index].Value) ?? "";
                string localPath = Convert.ToString(row.Cells[colDoneLocal.Index].Value) ?? "";
                string remoteFolder = Convert.ToString(row.Cells[colDoneRemote.Index].Value) ?? "/";
                string size = Convert.ToString(row.Cells[colDoneSize.Index].Value) ?? "";
                gridDone.Rows.Remove(row);

                if (direction == DirectionDownload)
                {
                    gridQueue.Rows.Add(DirectionDownload, "-", localPath, remoteFolder, size, StatusWaiting);
                }
                else if (File.Exists(localPath))
                {
                    AddUploadRow(localPath, remoteFolder, (string)row.Tag!);
                }
            }

            AddLog(failedRows.Count + "개 실패한 전송을 다시 대기열에 넣었습니다.");
            UpdateTransferTabTitles();
            tabTransfer.SelectedTab = tabQueue;
            await StartTransfersIfAutoAsync();
        }

        private void ClearDone_Click(object? sender, EventArgs e)
        {
            gridDone.Rows.Clear();
            UpdateTransferTabTitles();
        }

        /// <summary>아래 탭 제목에 개수를 보여줍니다. 예) "전송 대기열 (3)", "끝난 전송 (성공 5 · 실패 1)"</summary>
        private void UpdateTransferTabTitles()
        {
            tabQueue.Text = "전송 대기열 (" + gridQueue.RowCount + ")";

            int successCount = 0;
            int failCount = 0;
            foreach (DataGridViewRow row in gridDone.Rows)
            {
                string resultText = Convert.ToString(row.Cells[colDoneResult.Index].Value) ?? "";
                if (resultText == "실패")
                {
                    failCount++;
                }
                else
                {
                    successCount++;
                }
            }
            tabDone.Text = "끝난 전송 (성공 " + successCount + " · 실패 " + failCount + ")";
        }

        // ═════════════════════════ 작업 메시지 ═════════════════════════

        /// <summary>[작업 메시지] 탭에 시각과 함께 한 줄 남기고, 상태 표시줄에도 보여줍니다.</summary>
        private void AddLog(string message)
        {
            listLog.Items.Add("[" + System.DateTime.Now.ToString("HH:mm:ss") + "] " + message);
            listLog.TopIndex = listLog.Items.Count - 1; // 맨 아래(최근 메시지)가 보이게
            lblStatus.Text = message;
        }

        // ═════════════════════════ 서버 작업 (새로고침, 폴더 갱신, 기록) ═════════════════════════

        /// <summary>새로고침(F5): 내 PC 목록과, 서버의 지금 폴더(하위 폴더 포함)를 다시 불러옵니다.</summary>
        private async void Refresh_Click(object? sender, EventArgs e)
        {
            ShowLocalFolder(_currentLocalFolder);
            await RefreshCurrentRemoteFolderAsync();
        }

        /// <summary>서버의 지금 폴더: 트리의 하위 폴더와 파일 목록을 다시 불러옵니다.</summary>
        private async Task RefreshCurrentRemoteFolderAsync()
        {
            TreeNode? node = treeRemote.SelectedNode;
            if (node == null)
            {
                await LoadRemoteTreeAsync();
                return;
            }

            await ReloadRemoteChildNodesAsync(node);
            node.Expand();
            await LoadRemoteFolderAsync();
        }

        /// <summary>
        /// [폴더 갱신] (예전 [동기화] 자리): 서버가 저장소의 지금 폴더 바로 안을 보고,
        /// 목록에 없는 파일과 하위 폴더를 목록에 넣습니다. 사이버덕 등으로 저장소에 직접 넣어서 안 보이는 파일을 보이게 합니다.
        /// 하위 폴더 안의 파일은 그 폴더에 들어가서 다시 누르면 됩니다.
        /// 이미 보이는 파일은 건드리지 않고, 새로 보이는 파일의 올린 사람은 "기록 없음"으로 나옵니다.
        /// </summary>
        private async void Sync_Click(object? sender, EventArgs e)
        {
            if (_currentRemoteFolder == null)
            {
                MessageBox.Show(this, "먼저 서버 쪽에서 폴더를 고르세요.", "폴더 갱신",
                    MessageBoxButtons.OK, MessageBoxIcon.Information);
                return;
            }

            string folderPath = _currentRemoteFolder.Path;
            lblStatus.Text = "저장소에서 " + folderPath + " 폴더를 불러오는 중...";

            FolderImportResult result;
            try
            {
                result = await _api.ImportFolderAsync(folderPath);
            }
            catch (ApiException ex)
            {
                lblStatus.Text = "";
                AddLog("폴더를 불러오지 못했습니다: " + ex.Message);
                MessageBox.Show(this, ex.Message, "폴더 갱신", MessageBoxButtons.OK, MessageBoxIcon.Warning);
                return;
            }

            AddLog(FolderImportMessage(folderPath, result));
            await RefreshCurrentRemoteFolderAsync();
        }

        /// <summary>폴더 갱신 결과를 로그에 남길 글로</summary>
        private static string FolderImportMessage(string folderPath, FolderImportResult result)
        {
            if (result.Status == "FAILED")
            {
                return "폴더 갱신 실패 (" + folderPath + "): " + result.LastError;
            }

            string message = "폴더 갱신 (" + folderPath + "): 새로 보이게 된 파일 " + result.ImportedCount.ToString("N0") + "개";
            if (result.MismatchCount > 0)
            {
                message += ", 크기가 다르거나 이름을 쓸 수 없는 파일 " + result.MismatchCount.ToString("N0") + "개는 관리자 페이지에 알림";
            }
            if (result.Status != "DONE")
            {
                message += " (파일이 많아 서버가 이어서 불러오는 중입니다. 잠시 뒤 새로고침하세요)";
            }
            return message;
        }

        /// <summary>업로드 기록 창을 엽니다.</summary>
        private void History_Click(object? sender, EventArgs e)
        {
            using (var historyForm = new UploadHistoryForm(_api))
            {
                historyForm.ShowDialog(this);
            }
        }

        // ═════════════════════════ 삭제 (기록 남기기) ═════════════════════════

        /// <summary>서버 목록 오른쪽 클릭 → [삭제]. 실수로 누르지 않게 툴바와 단축키에는 넣지 않았습니다.</summary>
        private async void Delete_Click(object? sender, EventArgs e)
        {
            await DeleteSelectedRemoteFilesAsync();
        }

        /// <summary>
        /// 서버 목록에서 고른 파일을 지웁니다. 한 번 묻고, 파일마다 서버에 삭제를 요청합니다.
        /// 서버가 "누가·언제·무엇을 지웠는지" 기록합니다. (내 기록 창에서 "삭제"로 보임)
        /// </summary>
        private async Task DeleteSelectedRemoteFilesAsync()
        {
            List<FileItem> files = GetSelectedRemoteFiles();
            if (files.Count == 0)
            {
                lblStatus.Text = "지울 파일을 서버 목록에서 먼저 고르세요.";
                return;
            }
            if (!AskDeleteRemoteFiles(files))
            {
                return;
            }

            menuRemoteDelete.Enabled = false;

            int successCount = 0;
            int failCount = 0;
            foreach (FileItem file in files)
            {
                bool deleted = await DeleteOneRemoteFileAsync(file);
                if (deleted)
                {
                    successCount++;
                }
                else
                {
                    failCount++;
                }
            }

            menuRemoteDelete.Enabled = true;

            AddLog("삭제 끝: 성공 " + successCount + "개, 실패 " + failCount + "개");
            if (failCount > 0)
            {
                tabTransfer.SelectedTab = tabLog; // 실패 이유를 바로 볼 수 있게
            }
            await RefreshCurrentRemoteFolderAsync();
        }

        private bool AskDeleteRemoteFiles(List<FileItem> files)
        {
            var names = new List<string>();
            foreach (FileItem file in files)
            {
                names.Add(file.FileName);
            }

            DialogResult answer = MessageBox.Show(this,
                "서버에서 파일 " + files.Count + "개를 지웁니다. 되돌릴 수 없습니다.\n\n"
                + MakeNameListText(names) + "\n\n"
                + "누가·언제 지웠는지 기록이 남습니다. 지울까요?",
                "삭제 확인", MessageBoxButtons.YesNo, MessageBoxIcon.Warning, MessageBoxDefaultButton.Button2);
            return answer == DialogResult.Yes;
        }

        /// <summary>파일 하나를 지웁니다. 성공하면 true. 결과는 [작업 메시지]에 남깁니다.</summary>
        private async Task<bool> DeleteOneRemoteFileAsync(FileItem file)
        {
            lblStatus.Text = "지우는 중: " + file.FileName;
            try
            {
                await _api.DeleteFileAsync(file.FolderPath, file.FileName);
            }
            catch (ApiException ex)
            {
                AddLog("삭제 실패: " + file.FileName + " - " + ex.Message);
                return false;
            }

            AddLog("삭제: " + file.FileName + "  (서버 " + file.FolderPath + ")");
            return true;
        }

        // ═════════════════════════ 옮기기 (기록 남기기) ═════════════════════════

        /// <summary>
        /// 서버 목록에서 고른 파일·폴더를 targetFolderPath 로 옮깁니다. 한 번 묻고, 하나씩 서버에 요청합니다.
        /// 서버가 옮긴 파일마다 "누가·언제·어디에서 어디로" 기록합니다. (폴더면 안의 파일 수만큼)
        /// </summary>
        private async Task MoveSelectedRemoteItemsAsync(string targetFolderPath)
        {
            List<object> items = GetSelectedRemoteItemsToMove(targetFolderPath);
            if (items.Count == 0)
            {
                return;
            }
            if (!AskMoveRemoteItems(items, targetFolderPath))
            {
                return;
            }

            int successCount = 0;
            int failCount = 0;
            foreach (object item in items)
            {
                bool moved = await MoveOneRemoteItemAsync(item, targetFolderPath);
                if (moved)
                {
                    successCount++;
                }
                else
                {
                    failCount++;
                }
            }

            AddLog("옮기기 끝: 성공 " + successCount + "개, 실패 " + failCount + "개");
            if (failCount > 0)
            {
                tabTransfer.SelectedTab = tabLog; // 실패 이유를 바로 볼 수 있게
            }
            await RefreshCurrentRemoteFolderAsync();
        }

        /// <summary>
        /// 서버 목록에서 고른 줄 중 옮길 것들 (FileItem 또는 FolderItem).
        /// 폴더를 자기 자신 위에 놓은 경우는 뺍니다.
        /// </summary>
        private List<object> GetSelectedRemoteItemsToMove(string targetFolderPath)
        {
            var items = new List<object>();
            foreach (DataGridViewRow row in gridRemote.SelectedRows)
            {
                if (row.Tag is FileItem file)
                {
                    items.Add(file);
                }
                else if (row.Tag is FolderItem folder && folder.Path != targetFolderPath)
                {
                    items.Add(folder);
                }
            }
            items.Reverse(); // SelectedRows 는 나중에 고른 줄이 앞에 와서, 고른 순서대로 되돌립니다.
            return items;
        }

        private bool AskMoveRemoteItems(List<object> items, string targetFolderPath)
        {
            var names = new List<string>();
            foreach (object item in items)
            {
                names.Add(RemoteItemName(item));
            }

            DialogResult answer = MessageBox.Show(this,
                items.Count + "개를 서버 " + targetFolderPath + " 폴더로 옮깁니다.\n"
                + "폴더는 안의 파일과 하위 폴더까지 통째로 옮겨집니다.\n\n"
                + MakeNameListText(names) + "\n\n"
                + "옮긴 파일마다 누가·언제 옮겼는지 기록이 남습니다. 옮길까요?",
                "옮기기 확인", MessageBoxButtons.YesNo, MessageBoxIcon.Question, MessageBoxDefaultButton.Button2);
            return answer == DialogResult.Yes;
        }

        /// <summary>파일 또는 폴더 하나를 옮깁니다. 성공하면 true. 결과는 [작업 메시지]에 남깁니다.</summary>
        private async Task<bool> MoveOneRemoteItemAsync(object item, string targetFolderPath)
        {
            string name = RemoteItemName(item);
            lblStatus.Text = "옮기는 중: " + name;

            MoveResult result;
            try
            {
                if (item is FolderItem folder)
                {
                    result = await _api.MoveAsync(folder.Path, null, targetFolderPath);
                }
                else
                {
                    FileItem file = (FileItem)item;
                    result = await _api.MoveAsync(file.FolderPath, file.FileName, targetFolderPath);
                }
            }
            catch (ApiException ex)
            {
                AddLog("옮기기 실패: " + name + " - " + ex.Message);
                return false;
            }

            AddLog("옮김: " + name + " → 서버 " + result.NewPath + "  (파일 " + result.FileCount + "개)");
            return true;
        }

        /// <summary>목록에 보여줄 이름: 폴더면 "사진/", 파일이면 "계약서.pdf"</summary>
        private static string RemoteItemName(object item)
        {
            if (item is FolderItem folder)
            {
                return folder.Name + "/";
            }
            return ((FileItem)item).FileName;
        }

        // ═════════════════════════ 보기 / 도움말 ═════════════════════════

        private void menuViewLocal_CheckedChanged(object? sender, EventArgs e)
        {
            splitPanes.Panel1Collapsed = !menuViewLocal.Checked;
        }

        private void menuViewTransfers_CheckedChanged(object? sender, EventArgs e)
        {
            splitMain.Panel2Collapsed = !menuViewTransfers.Checked;
        }

        private void menuHelpUsage_Click(object? sender, EventArgs e)
        {
            string usage =
                "■ 파일 올리기\n"
                + "  · 왼쪽(내 PC)이나 Windows 탐색기에서 파일·폴더를 오른쪽(서버) 목록으로 끌어다 놓으세요.\n"
                + "  · 서버 목록의 폴더 줄이나 서버 트리의 폴더 위에 놓으면 그 폴더에 올라갑니다.\n"
                + "  · 내 PC 목록에서 파일을 두 번 누르거나, 오른쪽 클릭 → [서버에 올리기] 해도 됩니다.\n"
                + "  · 툴바의 [파일 올리기] / [폴더 올리기] 로 골라서 올릴 수도 있습니다.\n\n"
                + "■ 접속 (오른쪽 위)\n"
                + "  · 일반: 저장소로 바로 올립니다. 동영상이 변환되지 않습니다.\n"
                + "  · 트랜스코딩: 동영상을 변환해야 할 때 고릅니다. 어느 쪽으로 올려도 같은 폴더에 보입니다.\n\n"
                + "■ 파일 내려받기\n"
                + "  · 오른쪽(서버) 목록의 파일을 왼쪽(내 PC) 목록으로 끌어다 놓으세요.\n"
                + "  · 서버 목록에서 파일을 두 번 누르거나 [내려받기] 하면 왼쪽에 열린 내 PC 폴더로 받습니다.\n\n"
                + "■ 파일 지우기\n"
                + "  · 서버 목록에서 파일을 고르고 오른쪽 클릭 → [삭제]. 누가·언제 지웠는지 기록이 남습니다.\n\n"
                + "■ 전송 창 (아래)\n"
                + "  · [전송 대기열]: 보낼 파일. [전송] 메뉴에서 \"목록에 넣으면 바로 전송\"을 끄면 [전송 시작]을 눌러야 보냅니다.\n"
                + "  · [끝난 전송]: 성공/실패와 실패 이유. 오른쪽 클릭 → [실패한 전송 다시 시도]\n"
                + "  · [작업 메시지]: 프로그램이 한 일\n\n"
                + "■ 기록\n"
                + "  · 서버가 누가·언제·무엇을·어디에 올렸는지(내려받았는지, 옮겼는지, 지웠는지) 기록합니다. [업로드 기록] (Ctrl+H)\n\n"
                + "■ 단축키\n"
                + "  · F5 새로고침, Ctrl+U 파일 올리기, Backspace 상위 폴더";
            MessageBox.Show(this, usage, "사용법", MessageBoxButtons.OK, MessageBoxIcon.Information);
        }

        private void menuHelpAbout_Click(object? sender, EventArgs e)
        {
            MessageBox.Show(this,
                "FTP Updater  버전 " + Application.ProductVersion + "\n\n"
                + "누가·언제·무엇을·어디에·어떻게 파일을 올리고 내려받고 옮기고 지웠는지 기록하고 관리하는 프로그램입니다.\n\n"
                + "서버: " + _api.BaseUrl,
                "프로그램 정보", MessageBoxButtons.OK, MessageBoxIcon.Information);
        }
    }
}
