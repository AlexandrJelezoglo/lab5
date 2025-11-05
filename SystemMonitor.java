import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import com.sun.management.OperatingSystemMXBean;

public class SystemMonitor extends JFrame {
    private static final File FIRST_RUN_FILE = new File("first_run_marker.txt");
    
    private JLabel statsLabel;
    private Timer updateTimer;
    private OperatingSystemMXBean osBean;
    
    public SystemMonitor() {
        // Initialize OS bean
        osBean = ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class);
        
        // Setup window
        setTitle("System Monitor");
        setSize(450, 300);
        setResizable(false);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));
        
        // Stats display panel
        JPanel statsPanel = new JPanel();
        statsPanel.setLayout(new GridBagLayout());
        statsPanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));
        
        statsLabel = new JLabel();
        statsLabel.setFont(new Font("Monospaced", Font.PLAIN, 16));
        statsLabel.setHorizontalAlignment(SwingConstants.CENTER);
        statsPanel.add(statsLabel);
        
        add(statsPanel, BorderLayout.CENTER);
        
        // Stop & Exit button
        JButton exitButton = new JButton("Stop & Exit");
        exitButton.setFont(new Font("Arial", Font.BOLD, 14));
        exitButton.addActionListener(e -> {
            updateTimer.stop();
            System.exit(0);
        });
        
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(0, 20, 20, 20));
        buttonPanel.add(exitButton);
        add(buttonPanel, BorderLayout.SOUTH);
        
        // Update stats immediately
        updateStats();
        
        // Setup timer to update every 5 seconds (5000 milliseconds)
        updateTimer = new Timer(5000, e -> updateStats());
        updateTimer.start();
    }
    
    private void updateStats() {
        try {
            double cpuLoad = osBean.getSystemCpuLoad() * 100;
            
            // Handle negative CPU load (unavailable)
            if (cpuLoad < 0) {
                cpuLoad = 0.0;
            }
            
            long totalMemory = osBean.getTotalPhysicalMemorySize() / (1024 * 1024); // MB
            long freeMemory = osBean.getFreePhysicalMemorySize() / (1024 * 1024); // MB
            long usedMemory = totalMemory - freeMemory;
            double memoryPercent = (usedMemory * 100.0) / totalMemory;
            String stats = String.format(
                "<html><center>" +
                "System Resources<br><br>" +
                "CPU Load: %.2f%%<br><br>" +
                "Memory: %d MB / %d MB (%.2f%%)" +
                "</center></html>",
                cpuLoad, usedMemory, totalMemory, memoryPercent
            );
            
            statsLabel.setText(stats);
        } catch (Exception e) {
            statsLabel.setText("<html><center>Error reading system stats</center></html>");
            e.printStackTrace();
        }
    }
    
    private static void addToAutostart() {
        try {
            String jarPath = new File(SystemMonitor.class
                .getProtectionDomain()
                .getCodeSource()
                .getLocation()
                .toURI())
                .getAbsolutePath();
            
            // Windows registry command
            String command = String.format(
                "reg add HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run " +
                "/v SystemMonitor /t REG_SZ /d \"javaw -jar \\\"%s\\\"\" /f",
                jarPath
            );
            
            Process process = Runtime.getRuntime().exec(command);
            int exitCode = process.waitFor();
            
            if (exitCode == 0) {
                System.out.println("Successfully added to Windows autostart");
            } else {
                System.out.println("Failed to add to autostart. Exit code: " + exitCode);
            }
            
        } catch (Exception e) {
            System.err.println("Error adding to autostart: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public static void main(String[] args) {
        // Check if this is first run
        if (!FIRST_RUN_FILE.exists()) {
            System.out.println("First run detected. Adding to autostart...");
            addToAutostart();
            
            try {
                FIRST_RUN_FILE.createNewFile();
                System.out.println("First run marker created.");
            } catch (IOException e) {
                System.err.println("Could not create first run marker file.");
                e.printStackTrace();
            }
        } else {
            System.out.println("Already configured for autostart.");
        }
        
        // Launch GUI on Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            SystemMonitor monitor = new SystemMonitor();
            monitor.setVisible(true);
        });
    }
}