namespace FtpUpdater.Client.Services
{
    /// <summary>
    /// 폴더 트리와 파일 목록에 보여줄 작은 아이콘. 탐색기와 같은 Windows 아이콘을 씁니다.
    ///
    /// 그림은 프로그램을 켤 때 한 번만 읽어 두고 모든 줄이 같이 씁니다. (줄마다 새로 만들면 파일이 많을 때 느려짐)
    /// 파일은 확장자로 동영상·그림·소리·압축·그 밖의 파일로만 나눕니다.
    /// </summary>
    public static class FileIcons
    {
        // 아이콘 이름. 트리에서는 ImageKey 로 씁니다.
        public const string Folder = "folder";
        public const string Desktop = "desktop";
        public const string Drive = "drive";
        public const string RemovableDrive = "removable-drive";
        public const string NetworkDrive = "network-drive";
        public const string Server = "server";

        private const string Empty = "empty"; // "더 보기..." 처럼 아이콘이 없는 줄
        private const string Document = "document";
        private const string Video = "video";
        private const string Picture = "picture";
        private const string Audio = "audio";
        private const string Zip = "zip";

        private static readonly Dictionary<string, Bitmap> _images = new Dictionary<string, Bitmap>();

        /// <summary>아이콘을 모두 읽어서 트리가 쓰는 목록에 넣습니다. size 는 화면 배율에 맞춘 크기</summary>
        public static void AddTo(ImageList imageList, int size)
        {
            if (_images.Count == 0)
            {
                _images[Empty] = new Bitmap(size, size);
                Load(Folder, StockIconId.Folder, size);
                Load(Desktop, StockIconId.DesktopPC, size);
                Load(Drive, StockIconId.DriveFixed, size);
                Load(RemovableDrive, StockIconId.DriveRemovable, size);
                Load(NetworkDrive, StockIconId.DriveNet, size);
                Load(Server, StockIconId.Server, size);
                Load(Document, StockIconId.DocumentNoAssociation, size);
                Load(Video, StockIconId.VideoFiles, size);
                Load(Picture, StockIconId.ImageFiles, size);
                Load(Audio, StockIconId.AudioFiles, size);
                Load(Zip, StockIconId.ZipFile, size);
            }

            imageList.ImageSize = new Size(size, size);
            imageList.Images.Add(Empty, _images[Empty]); // 맨 앞(0번)은 아이콘을 정하지 않은 줄에 쓰임
            foreach (string name in _images.Keys)
            {
                if (name != Empty)
                {
                    imageList.Images.Add(name, _images[name]);
                }
            }
        }

        public static Image GetImage(string name)
        {
            return _images[name];
        }

        public static string ForDrive(DriveType driveType)
        {
            switch (driveType)
            {
                case DriveType.Removable:
                    return RemovableDrive;
                case DriveType.Network:
                    return NetworkDrive;
                default:
                    return Drive;
            }
        }

        public static string ForFile(string fileName)
        {
            switch (Path.GetExtension(fileName).ToLowerInvariant())
            {
                case ".mp4":
                case ".mov":
                case ".avi":
                case ".mkv":
                case ".wmv":
                case ".webm":
                case ".m4v":
                case ".mxf":
                case ".ts":
                    return Video;
                case ".jpg":
                case ".jpeg":
                case ".png":
                case ".gif":
                case ".bmp":
                case ".webp":
                case ".svg":
                    return Picture;
                case ".mp3":
                case ".wav":
                case ".m4a":
                case ".flac":
                    return Audio;
                case ".zip":
                case ".7z":
                case ".rar":
                    return Zip;
                default:
                    return Document;
            }
        }

        private static void Load(string name, StockIconId iconId, int size)
        {
            using (Icon icon = SystemIcons.GetStockIcon(iconId, size))
            {
                _images[name] = icon.ToBitmap();
            }
        }
    }
}
