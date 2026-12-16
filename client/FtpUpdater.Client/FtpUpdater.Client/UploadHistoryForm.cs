using FtpUpdater.Client.Services;

namespace FtpUpdater.Client
{
    /// <summary>
    /// 업로드 기록 창: 누가 · 언제 · 무엇을 · 어디에 · 어떻게 올렸는지 검색해서 봅니다.
    ///
    ///   위    : 검색 조건 (올린 사람, 폴더, 파일 이름, 기간)
    ///   가운데: 기록 목록 (최근 것부터). 줄을 두 번 누르면 자세한 내용
    ///   아래  : 몇 건인지, [더 보기] 버튼
    ///
    /// 화면 모양은 UploadHistoryForm.Designer.cs 에 있습니다. (Visual Studio 디자이너에서 수정)
    /// </summary>
    public partial class UploadHistoryForm : Form
    {
        // 한 번에 불러올 기록 수
        private const int PageSize = 100;

        private readonly ApiClient _api;

        // 지금 보고 있는 검색 조건. [더 보기]는 입력 칸이 아니라 이 조건으로 이어서 불러옵니다.
        private UploadSearchOptions _currentSearch = new UploadSearchOptions();

        // 마지막으로 불러온 기록 번호 (다음 페이지는 이보다 작은 번호부터)
        private long? _lastRecordId;

        public UploadHistoryForm(ApiClient api)
        {
            InitializeComponent();
            _api = api;
        }

        /// <summary>
        /// 창을 열기 전에 검색 조건(폴더, 파일 이름)을 미리 채웁니다.
        /// 메인 화면에서 "이 파일의 업로드 기록 보기"를 누르면 씁니다.
        /// </summary>
        public void SetSearchCondition(string folderPath, string fileName)
        {
            txtFolder.Text = folderPath;
            txtFileName.Text = fileName;
        }

        /// <summary>창이 열리면 조건 없이 최근 기록부터 보여줍니다.</summary>
        private async void UploadHistoryForm_Load(object? sender, EventArgs e)
        {
            await SearchAsync();
        }

        /// <summary>[검색] 버튼 (엔터 키도 같음)</summary>
        private async void btnSearch_Click(object? sender, EventArgs e)
        {
            await SearchAsync();
        }

        /// <summary>[더 보기] 버튼: 같은 조건으로 다음 기록들을 이어서 불러옵니다.</summary>
        private async void btnMore_Click(object? sender, EventArgs e)
        {
            await LoadNextPageAsync();
        }

        /// <summary>입력 칸의 조건으로 처음부터 다시 검색합니다.</summary>
        private async Task SearchAsync()
        {
            _currentSearch = ReadSearchOptions();
            _lastRecordId = null;
            gridRecords.Rows.Clear();

            await LoadNextPageAsync();
        }

        /// <summary>입력 칸에서 검색 조건을 읽습니다. 비워 둔 칸은 조건에서 빠집니다.</summary>
        private UploadSearchOptions ReadSearchOptions()
        {
            var options = new UploadSearchOptions();
            options.Username = txtUsername.Text;
            options.FolderPath = txtFolder.Text;
            options.FileName = txtFileName.Text;
            options.Size = PageSize;

            // 날짜 칸은 왼쪽 체크 상자를 켰을 때만 씁니다.
            if (dtpFrom.Checked)
            {
                options.From = dtpFrom.Value.Date;
            }
            if (dtpTo.Checked)
            {
                options.To = dtpTo.Value.Date;
            }
            return options;
        }

        /// <summary>서버에서 다음 기록 100건을 불러와 목록 아래에 붙입니다.</summary>
        private async Task LoadNextPageAsync()
        {
            _currentSearch.BeforeId = _lastRecordId;
            btnSearch.Enabled = false;
            btnMore.Enabled = false;
            lblCount.Text = "불러오는 중...";

            List<UploadRecord> records;
            try
            {
                records = await _api.SearchUploadsAsync(_currentSearch);
            }
            catch (ApiException ex)
            {
                lblCount.Text = "불러오지 못했습니다: " + ex.Message;
                btnSearch.Enabled = true;
                return;
            }

            foreach (UploadRecord record in records)
            {
                AddRecordRow(record);
            }
            if (records.Count > 0)
            {
                _lastRecordId = records[records.Count - 1].Id;
            }

            bool hasMore = records.Count == PageSize; // 꽉 차게 왔으면 더 있을 수 있음
            btnSearch.Enabled = true;
            btnMore.Enabled = hasMore;
            ShowCountText(hasMore);
        }

        private void AddRecordRow(UploadRecord record)
        {
            string who = record.DisplayName + " (" + record.Username + ")";

            int rowIndex = gridRecords.Rows.Add(
                DisplayText.DateTime(record.StartedAt),
                who,
                DisplayText.UploadAction(record.Action),
                record.FileName,
                DisplayText.FileSize(record.FileSize),
                record.FolderPath,
                DisplayText.UploadStatus(record.Status),
                record.ClientIp ?? "-");

            gridRecords.Rows[rowIndex].Tag = record; // 두 번 눌렀을 때 자세히 보여주려고 붙여둠
        }

        private void ShowCountText(bool hasMore)
        {
            if (gridRecords.RowCount == 0)
            {
                lblCount.Text = "조건에 맞는 업로드 기록이 없습니다.";
                return;
            }

            lblCount.Text = gridRecords.RowCount.ToString("N0") + "건 표시 · 줄을 두 번 누르면 자세히 봅니다";
            if (hasMore)
            {
                lblCount.Text += " · [더 보기]로 이어서 볼 수 있습니다";
            }
        }

        /// <summary>줄을 두 번 눌렀을 때: 그 기록의 모든 내용을 보여줍니다.</summary>
        private void gridRecords_CellDoubleClick(object? sender, DataGridViewCellEventArgs e)
        {
            if (e.RowIndex < 0)
            {
                return; // 제목 줄을 누른 경우
            }

            UploadRecord record = (UploadRecord)gridRecords.Rows[e.RowIndex].Tag!;
            MessageBox.Show(this, MakeDetailText(record), "업로드 기록 #" + record.Id,
                MessageBoxButtons.OK, MessageBoxIcon.Information);
        }

        private static string MakeDetailText(UploadRecord record)
        {
            string finishedAt = "-";
            if (record.FinishedAt != null)
            {
                finishedAt = DisplayText.DateTime(record.FinishedAt.Value);
            }

            string text =
                "[누가]  " + record.DisplayName + " (" + record.Username + ")\n" +
                "[언제]  시작 " + DisplayText.DateTime(record.StartedAt) + " / 끝 " + finishedAt + "\n" +
                "[무엇을]  " + record.FileName + "  (" + DisplayText.FileSize(record.FileSize) + ", " + record.FileSize.ToString("N0") + " 바이트)\n" +
                "    파일 해시(SHA-256): " + record.FileHash + "\n" +
                "[어디에]  " + record.FolderPath + "\n" +
                "[어떻게]  " + DisplayText.UploadAction(record.Action) + ", 접속 IP " + record.ClientIp + ", 프로그램 버전 " + record.ClientVersion + "\n" +
                "[결과]  " + DisplayText.UploadStatus(record.Status);

            if (!string.IsNullOrEmpty(record.FailReason))
            {
                text += "\n    실패 이유: " + record.FailReason;
            }
            return text;
        }
    }
}
