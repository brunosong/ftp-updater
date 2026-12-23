using FtpUpdater.Client.Models;
using FtpUpdater.Client.Services;

namespace FtpUpdater.Client
{
    /// <summary>
    /// 내 기록 창: 내가 언제 · 무엇을 · 어디에 · 어떻게 올렸는지(내려받았는지, 옮겼는지, 지웠는지) 검색해서 봅니다.
    /// 서버가 로그인한 사람의 기록만 돌려줍니다. 다른 사람의 기록은 관리자 페이지에서 관리자만 봅니다.
    ///
    /// 여는 방법이 둘입니다.
    ///   기록 검색   : 툴바 [업로드 기록]. 기간 안에서 폴더·파일 이름으로 찾습니다. 기간은 최대 한 달(31일)
    ///   파일 이력   : 서버 목록 오른쪽 클릭 → [이 파일의 업로드 기록 보기]. 그 파일 하나를 전체 기간에서 봅니다.
    ///                 (검색 조건 칸은 숨깁니다)
    ///
    ///   위    : 검색 조건 (폴더, 파일 이름, 기간)
    ///   가운데: 기록 목록 (최근 것부터). 줄을 두 번 누르면 자세한 내용
    ///   아래  : 몇 건인지, [더 보기] 버튼
    ///
    /// 화면 모양은 UploadHistoryForm.Designer.cs 에 있습니다. (Visual Studio 디자이너에서 수정)
    /// </summary>
    public partial class UploadHistoryForm : Form
    {
        // 한 번에 불러올 기록 수
        private const int PageSize = 100;

        // 한 번에 검색할 수 있는 가장 긴 기간. 서버도 같은 기준으로 확인합니다.
        private const int MaxSearchDays = 31;

        private readonly ApiClient _api;

        // 지금 보고 있는 검색 조건. [더 보기]는 입력 칸이 아니라 이 조건으로 이어서 불러옵니다.
        private RecordSearchOptions _currentSearch = new RecordSearchOptions();

        // 이력을 볼 파일. null 이면 보통의 기록 검색
        private FileItem? _historyFile;

        // 마지막으로 불러온 기록 (다음 페이지는 이 기록 다음부터)
        private FileRecord? _lastRecord;

        public UploadHistoryForm(ApiClient api)
        {
            InitializeComponent();
            _api = api;

            // 처음에는 오늘까지 한 달
            dtpTo.Value = DateTime.Today;
            dtpFrom.Value = DateTime.Today.AddDays(1 - MaxSearchDays);
        }

        /// <summary>
        /// 창을 열기 전에 부르면, 검색 대신 이 파일 하나의 이력을 전체 기간에서 보여줍니다.
        /// 메인 화면에서 "이 파일의 업로드 기록 보기"를 누르면 씁니다.
        /// </summary>
        public void ShowFileHistory(FileItem file)
        {
            _historyFile = file;
            pnlFilter.Visible = false;
            Text = "이 파일에 내가 한 일 (전체 기간): " + file.FolderPath.TrimEnd('/') + "/" + file.FileName;
        }

        /// <summary>창이 열리면 최근 한 달 기록(또는 고른 파일의 이력)을 보여줍니다.</summary>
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
            if (_historyFile == null)
            {
                string? problem = FindPeriodProblem();
                if (problem != null)
                {
                    lblCount.Text = problem;
                    return;
                }
                _currentSearch = ReadSearchOptions();
            }

            _lastRecord = null;
            gridRecords.Rows.Clear();

            await LoadNextPageAsync();
        }

        /// <summary>입력 칸에서 검색 조건을 읽습니다. 비워 둔 칸은 조건에서 빠집니다.</summary>
        private RecordSearchOptions ReadSearchOptions()
        {
            var options = new RecordSearchOptions();
            options.FolderPath = txtFolder.Text;
            options.FileName = txtFileName.Text;
            options.From = dtpFrom.Value.Date;
            options.To = dtpTo.Value.Date;
            return options;
        }

        /// <summary>고른 기간이 잘못됐으면 알려줄 글자, 괜찮으면 null</summary>
        private string? FindPeriodProblem()
        {
            int days = (dtpTo.Value.Date - dtpFrom.Value.Date).Days + 1; // 끝 날짜 하루도 포함
            if (days < 1)
            {
                return "시작 날짜가 끝 날짜보다 늦습니다.";
            }
            if (days > MaxSearchDays)
            {
                return "기간은 최대 한 달(31일)입니다. 지금 고른 기간은 " + days.ToString("N0") + "일입니다.";
            }
            return null;
        }

        /// <summary>서버에서 다음 기록 100건을 불러와 목록 아래에 붙입니다.</summary>
        private async Task LoadNextPageAsync()
        {
            btnSearch.Enabled = false;
            btnMore.Enabled = false;
            lblCount.Text = "불러오는 중...";

            List<FileRecord> records;
            try
            {
                if (_historyFile != null)
                {
                    records = await _api.GetFileHistoryAsync(_historyFile.FolderPath, _historyFile.FileName, _lastRecord, PageSize);
                }
                else
                {
                    records = await _api.SearchRecordsAsync(_currentSearch, _lastRecord, PageSize);
                }
            }
            catch (ApiException ex)
            {
                lblCount.Text = "불러오지 못했습니다: " + ex.Message;
                btnSearch.Enabled = true;
                return;
            }

            foreach (FileRecord record in records)
            {
                AddRecordRow(record);
            }
            if (records.Count > 0)
            {
                _lastRecord = records[records.Count - 1];
            }

            bool hasMore = records.Count == PageSize; // 꽉 차게 왔으면 더 있을 수 있음
            btnSearch.Enabled = true;
            btnMore.Enabled = hasMore;
            ShowCountText(hasMore);
        }

        private void AddRecordRow(FileRecord record)
        {
            int rowIndex = gridRecords.Rows.Add(
                DisplayText.DateTime(record.RecordedAt),
                ActionText(record),
                record.FileName,
                DisplayText.FileSize(record.FileSize),
                FolderText(record),
                record.ClientVersion ?? "-",
                record.ClientIp ?? "-");

            gridRecords.Rows[rowIndex].Tag = record; // 두 번 눌렀을 때 자세히 보여주려고 붙여둠
        }

        /// <summary>폴더 칸 글자. 옮김이면 "원래 폴더 → 옮겨 간 폴더", 아니면 폴더 그대로</summary>
        private static string FolderText(FileRecord record)
        {
            if (record.Action == "MOVE")
            {
                return record.FromFolderPath + " → " + record.FolderPath;
            }
            return record.FolderPath;
        }

        private void ShowCountText(bool hasMore)
        {
            if (gridRecords.RowCount == 0)
            {
                lblCount.Text = "조건에 맞는 내 기록이 없습니다.";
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

            FileRecord record = (FileRecord)gridRecords.Rows[e.RowIndex].Tag!;
            MessageBox.Show(this, MakeDetailText(record), "기록 #" + record.Id,
                MessageBoxButtons.OK, MessageBoxIcon.Information);
        }

        /// <summary>작업. 올리기면 어느 접속으로 올렸는지도. 예: "새로 올림 (트랜스코딩)"</summary>
        private static string ActionText(FileRecord record)
        {
            string text = DisplayText.FileAction(record.Action);
            if (record.UploadMode != null)
            {
                text += " (" + DisplayText.UploadMode(record.UploadMode) + ")";
            }
            return text;
        }

        private static string MakeDetailText(FileRecord record)
        {
            return
                "[누가]  " + record.DisplayName + " (" + record.Username + ")\n" +
                "[언제]  " + DisplayText.DateTime(record.RecordedAt) + "\n" +
                "[무엇을]  " + record.FileName + "  (" + DisplayText.FileSize(record.FileSize) + ", " + record.FileSize.ToString("N0") + " 바이트)\n" +
                "[어디에]  " + FolderText(record) + "\n" +
                "[어떻게]  " + ActionText(record) + ", 접속 IP " + record.ClientIp + ", 프로그램 버전 " + record.ClientVersion;
        }
    }
}
