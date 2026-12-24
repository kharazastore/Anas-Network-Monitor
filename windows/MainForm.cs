using System;
using System.Drawing;
using System.IO;
using System.Linq;
using System.Net.NetworkInformation;
using System.Diagnostics;
using System.Text.RegularExpressions;
using System.Windows.Forms;

namespace AnasNetworkMonitor
{
    public class MainForm : Form
    {
        private readonly Label network = MakeLabel("Network: Checking…", 15);
        private readonly Label signal = MakeLabel("Signal: —", 13);
        private readonly Label down = MakeLabel("Download: 0 B", 18);
        private readonly Label up = MakeLabel("Upload: 0 B", 18);
        private readonly Label total = MakeLabel("Saved total: 0 B", 18);
        private readonly Label today = MakeLabel("Today: 0 B", 13);
        private readonly Timer timer = new Timer();
        private readonly string store = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "AnasNetworkMonitor", "usage.txt");
        private long lastRx = -1, lastTx = -1, savedRx, savedTx;
        private long todayBytes;
        private string dayKey = DateTime.Now.ToString("yyyy-MM-dd");

        public MainForm()
        {
            Text = "Anas Network Monitor";
            Width = 650; Height = 520;
            MinimumSize = new Size(520, 420);
            BackColor = Color.FromArgb(8, 20, 38);
            ForeColor = Color.White;
            StartPosition = FormStartPosition.CenterScreen;

            var panel = new FlowLayoutPanel { Dock = DockStyle.Fill, FlowDirection = FlowDirection.TopDown, WrapContents = false, Padding = new Padding(28), BackColor = BackColor, AutoScroll = true };
            Controls.Add(panel);
            panel.Controls.Add(MakeLabel("ANAS NETWORK MONITOR", 25));
            panel.Controls.Add(MakeLabel("By : Eng Anas Helmy", 11));
            panel.Controls.Add(Spacer());
            panel.Controls.Add(network);
            panel.Controls.Add(signal);
            panel.Controls.Add(Spacer());
            panel.Controls.Add(down);
            panel.Controls.Add(up);
            panel.Controls.Add(total);
            panel.Controls.Add(today);
            LoadSaved();
            timer.Interval = 1000;
            timer.Tick += (s, e) => Sample();
            timer.Start();
            Sample();
        }

        private static Label MakeLabel(string text, int size)
        {
            return new Label { Text = text, AutoSize = true, Font = new Font("Segoe UI", size, FontStyle.Regular), ForeColor = Color.FromArgb(235, 243, 255), Margin = new Padding(0, 7, 0, 7) };
        }

        private static Control Spacer() { return new Panel { Height = 10, Width = 10 }; }

        private void LoadSaved()
        {
            try
            {
                Directory.CreateDirectory(Path.GetDirectoryName(store));
                var lines = File.Exists(store) ? File.ReadAllLines(store) : new string[0];
                if (lines.Length >= 2) { long.TryParse(lines[0], out savedRx); long.TryParse(lines[1], out savedTx); }
                if (lines.Length >= 4 && lines[2] == dayKey) long.TryParse(lines[3], out todayBytes);
                if (lines.Length >= 6) { long.TryParse(lines[4], out lastRx); long.TryParse(lines[5], out lastTx); }
            }
            catch { }
        }

        private void Save()
        {
            try { File.WriteAllLines(store, new[] { savedRx.ToString(), savedTx.ToString(), dayKey, todayBytes.ToString(), lastRx.ToString(), lastTx.ToString() }); } catch { }
        }

        private void Sample()
        {
            long rx = 0, tx = 0;
            foreach (var nic in NetworkInterface.GetAllNetworkInterfaces())
            {
                if (nic.OperationalStatus != OperationalStatus.Up || nic.NetworkInterfaceType == NetworkInterfaceType.Loopback) continue;
                try { var s = nic.GetIPv4Statistics(); rx += s.BytesReceived; tx += s.BytesSent; } catch { }
            }
            if (lastRx >= 0 && rx >= lastRx && tx >= lastTx)
            {
                long dr = rx - lastRx, dt = tx - lastTx;
                savedRx += dr; savedTx += dt;
                if (dayKey != DateTime.Now.ToString("yyyy-MM-dd")) { dayKey = DateTime.Now.ToString("yyyy-MM-dd"); todayBytes = 0; }
                todayBytes += dr + dt;
                Save();
            }
            lastRx = rx; lastTx = tx;
            Save();
            down.Text = "Download (saved): " + Format(savedRx);
            up.Text = "Upload (saved): " + Format(savedTx);
            total.Text = "Saved total: " + Format(savedRx + savedTx);
            today.Text = "Today: " + Format(todayBytes);
            ReadWifi();
        }

        private void ReadWifi()
        {
            try
            {
                var p = new Process();
                p.StartInfo = new ProcessStartInfo("netsh", "wlan show interfaces") { UseShellExecute = false, RedirectStandardOutput = true, CreateNoWindow = true };
                p.Start(); string output = p.StandardOutput.ReadToEnd(); p.WaitForExit(1500);
                var ssid = Regex.Match(output, @"(?im)^\s*SSID\s*:\s*(.+)$");
                var sig = Regex.Match(output, @"(?im)^\s*Signal\s*:\s*(.+)$");
                network.Text = "Network: " + (ssid.Success ? ssid.Groups[1].Value.Trim() : "Wi-Fi unavailable / Ethernet");
                signal.Text = "Wi-Fi signal: " + (sig.Success ? sig.Groups[1].Value.Trim() : "Unavailable");
            }
            catch { network.Text = "Network: unavailable"; signal.Text = "Wi-Fi signal: unavailable"; }
        }

        private static string Format(long bytes)
        {
            string[] units = { "B", "KB", "MB", "GB", "TB" };
            double value = Math.Max(0, bytes); int i = 0;
            while (value >= 1024 && i < units.Length - 1) { value /= 1024; i++; }
            return value.ToString("0.##") + " " + units[i];
        }

        protected override void OnFormClosed(FormClosedEventArgs e) { timer.Stop(); Save(); base.OnFormClosed(e); }
    }
}
