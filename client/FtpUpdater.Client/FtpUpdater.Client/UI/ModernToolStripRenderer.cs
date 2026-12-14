using System.Drawing.Drawing2D;

namespace FtpUpdater.Client.UI;

/// <summary>
/// 툴바, 상태바, 팝업 메뉴를 어두운 테마로 그려주는 클래스.
/// 항목의 Tag 값에 따라 모양이 달라집니다.
///   "primary"  : 파란색 주요 버튼
///   "activity" : 맨 왼쪽 아이콘 줄의 버튼 (선택되면 왼쪽에 흰 막대)
///   "tab"      : 탭 (가운데 배경색과 같은 색으로 칠해서 "열린 탭"처럼 보이게)
///   "paneltab" : 아래 패널의 제목 (밑줄)
/// </summary>
internal sealed class ModernToolStripRenderer : ToolStripProfessionalRenderer
{
    public ModernToolStripRenderer()
    {
        RoundedEdges = false;
    }

    private static string? Kind(ToolStripItem item) => item.Tag as string;

    protected override void OnRenderToolStripBackground(ToolStripRenderEventArgs e)
    {
        Color back = e.ToolStrip is ToolStripDropDown ? Theme.MenuBackground : e.ToolStrip.BackColor;
        using var brush = new SolidBrush(back);
        e.Graphics.FillRectangle(brush, e.AffectedBounds);
    }

    protected override void OnRenderToolStripBorder(ToolStripRenderEventArgs e)
    {
        // 팝업 메뉴에만 테두리를 그리고, 나머지는 테두리 없이 평평하게 둡니다.
        if (e.ToolStrip is ToolStripDropDown)
        {
            var r = e.ToolStrip.ClientRectangle;
            using var pen = new Pen(Theme.MenuBorder);
            e.Graphics.DrawRectangle(pen, 0, 0, r.Width - 1, r.Height - 1);
        }
    }

    protected override void OnRenderImageMargin(ToolStripRenderEventArgs e)
    {
        using var brush = new SolidBrush(Theme.MenuBackground);
        e.Graphics.FillRectangle(brush, e.AffectedBounds);
    }

    protected override void OnRenderButtonBackground(ToolStripItemRenderEventArgs e)
    {
        var item = e.Item;
        var g = e.Graphics;
        g.SmoothingMode = SmoothingMode.AntiAlias;
        int Scale(int value) => item.Owner?.LogicalToDeviceUnits(value) ?? value;

        switch (Kind(item))
        {
            case "primary":
            {
                var color = item.Pressed ? Theme.ButtonPressed
                          : item.Selected ? Theme.ButtonHover
                          : Theme.ButtonBackground;
                using var path = Theme.RoundedRect(new RectangleF(0, 0, item.Width, item.Height), Scale(2));
                using var brush = new SolidBrush(color);
                g.FillPath(brush, path);
                break;
            }
            case "activity":
            {
                if (item is ToolStripButton { Checked: true })
                {
                    using var brush = new SolidBrush(Theme.TextBright);
                    g.FillRectangle(brush, 0, 0, Scale(2), item.Height);
                }
                break;
            }
            default:
            {
                if (item.Pressed || item.Selected)
                {
                    using var path = Theme.RoundedRect(new RectangleF(0, 0, item.Width, item.Height), Scale(4));
                    using var brush = new SolidBrush(Theme.ToolbarHover);
                    g.FillPath(brush, path);
                }
                break;
            }
        }
    }

    protected override void OnRenderLabelBackground(ToolStripItemRenderEventArgs e)
    {
        var item = e.Item;
        switch (Kind(item))
        {
            case "tab":
            {
                using var brush = new SolidBrush(Theme.EditorBackground);
                e.Graphics.FillRectangle(brush, 0, 0, item.Width, item.Height);
                break;
            }
            case "paneltab":
            {
                using var pen = new Pen(Theme.TextPrimary);
                int y = item.Height - item.Padding.Bottom / 2;
                e.Graphics.DrawLine(pen, item.Padding.Left, y, item.Width - item.Padding.Right, y);
                break;
            }
            default:
                base.OnRenderLabelBackground(e);
                break;
        }
    }

    protected override void OnRenderItemText(ToolStripItemTextRenderEventArgs e)
    {
        switch (Kind(e.Item))
        {
            case "primary":
            case "tab":
            case "paneltab":
                e.TextColor = Theme.TextBright;
                break;
            default:
                if (e.Item is ToolStripMenuItem menuItem)
                    e.TextColor = menuItem.Enabled ? Theme.TextPrimary : Theme.TextSecondary;
                break;
        }
        base.OnRenderItemText(e);
    }

    protected override void OnRenderMenuItemBackground(ToolStripItemRenderEventArgs e)
    {
        if (!e.Item.Selected || !e.Item.Enabled) return;
        using var brush = new SolidBrush(Theme.ListSelection);
        e.Graphics.FillRectangle(brush, 2, 0, e.Item.Width - 4, e.Item.Height);
    }

    protected override void OnRenderSeparator(ToolStripSeparatorRenderEventArgs e)
    {
        using var pen = new Pen(Theme.MenuBorder);
        if (e.Vertical)
        {
            int x = e.Item.Width / 2;
            e.Graphics.DrawLine(pen, x, 4, x, e.Item.Height - 4);
        }
        else
        {
            int y = e.Item.Height / 2;
            e.Graphics.DrawLine(pen, 4, y, e.Item.Width - 4, y);
        }
    }
}
