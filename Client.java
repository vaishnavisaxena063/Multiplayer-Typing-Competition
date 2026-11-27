import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;

public class Client extends JFrame {
    static final Color MAUVE = new Color(0x86576B), MIST = new Color(0xDBCFD1),
            LAVENDER = new Color(0x8A7C9D), GLIMMER = new Color(0xF6E9DA),
            SNOW = new Color(0xD0D7E4), DARK = new Color(0x3E2C37);

    JTextField ip = new JTextField("localhost", 10), name = new JTextField("Player", 8);
    JButton join = new JButton("Join");
    JLabel status = new JLabel("Enter server IP and name, then Join", SwingConstants.CENTER);
    JLabel timer = new JLabel("Time left: --", SwingConstants.CENTER);
    JLabel stats = new JLabel("WPM: 0 | Accuracy: 100%", SwingConstants.CENTER);
    JTextArea para = new JTextArea(4, 45), input = new JTextArea(4, 45), rank = new JTextArea(8, 45);
    PrintWriter out;
    String text = "";
    long startTime;
    boolean running = false;

    public Client() {
        super("Multiplayer Typing Competition");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 10));
        top.setBackground(MAUVE);
        JLabel l1 = new JLabel("Server IP:"), l2 = new JLabel("Name:");
        l1.setForeground(Color.WHITE); l2.setForeground(Color.WHITE);
        top.add(l1); top.add(ip); top.add(l2); top.add(name); top.add(join);
        join.setBackground(LAVENDER); join.setForeground(Color.WHITE);
        join.setOpaque(true); join.setBorderPainted(false); join.setFocusPainted(false);
        join.setFont(new Font("SansSerif", Font.BOLD, 14));

        status.setFont(new Font("SansSerif", Font.BOLD, 22));
        status.setForeground(MAUVE);
        timer.setFont(new Font("SansSerif", Font.BOLD, 16)); timer.setForeground(LAVENDER);
        stats.setFont(new Font("SansSerif", Font.BOLD, 15)); stats.setForeground(Color.WHITE);
        stats.setOpaque(true); stats.setBackground(LAVENDER);
        stats.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        status.setAlignmentX(CENTER_ALIGNMENT); timer.setAlignmentX(CENTER_ALIGNMENT);
        stats.setAlignmentX(CENTER_ALIGNMENT);

        style(para, SNOW, new Font("Monospaced", Font.PLAIN, 17));
        para.setEditable(false); para.setLineWrap(true); para.setWrapStyleWord(true);
        style(input, Color.WHITE, new Font("Monospaced", Font.PLAIN, 17));
        input.setLineWrap(true); input.setEnabled(false);
        input.setDisabledTextColor(DARK);
        input.setCaretColor(MAUVE);
        style(rank, MIST, new Font("Monospaced", Font.PLAIN, 14));
        rank.setEditable(false);

        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBackground(GLIMMER);
        center.setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));
        center.add(status);
        center.add(timer);
        center.add(Box.createVerticalStrut(8));
        center.add(box(para)); center.add(Box.createVerticalStrut(8));
        center.add(box(input)); center.add(Box.createVerticalStrut(8));
        center.add(stats); center.add(Box.createVerticalStrut(8));
        center.add(box(rank));

        add(top, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(null);

        join.addActionListener(e -> connect());
        input.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) { update(); }
        });
    }

    void style(JTextArea a, Color bg, Font f) {
        a.setBackground(bg); a.setForeground(DARK); a.setFont(f);
        a.setMargin(new Insets(8, 10, 8, 10));
    }

    JScrollPane box(JTextArea a) {
        JScrollPane sp = new JScrollPane(a);
        sp.setBorder(BorderFactory.createLineBorder(LAVENDER, 2));
        return sp;
    }

    void connect() {
        try {
            Socket s = new Socket(ip.getText().trim(), 5000);
            out = new PrintWriter(s.getOutputStream(), true);
            out.println("JOIN|" + name.getText().trim());
            join.setEnabled(false); ip.setEnabled(false); name.setEnabled(false);
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
            new Thread(() -> {
                try {
                    String line;
                    while ((line = in.readLine()) != null) handle(line);
                } catch (IOException e) { }
                SwingUtilities.invokeLater(() -> status.setText("Disconnected"));
            }).start();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Cannot connect: " + e.getMessage());
        }
    }

    void handle(String line) {
        String[] f = line.split("\\|", 2);
        String arg = f.length > 1 ? f[1] : "";
        SwingUtilities.invokeLater(() -> {
            switch (f[0]) {
                case "LOBBY": status.setText(arg); break;
                case "TEXT": text = arg; para.setText(arg); status.setText("Get ready!"); break;
                case "COUNT": status.setText("Starting in " + arg + "..."); break;
                case "START":
                    status.setText("GO! Type now!");
                    input.setEnabled(true); input.requestFocus();
                    startTime = System.currentTimeMillis(); running = true;
                    break;
                case "TIME": timer.setText("Time left: " + arg + "s"); break;
                case "RANK": rank.setText(format(arg, "LIVE RANKING")); break;
                case "FINAL":
                    status.setText("Race finished!");
                    running = false; input.setEnabled(false);
                    rank.setText(format(arg, "FINAL SCOREBOARD"));
                    break;
            }
        });
    }

    String format(String data, String title) {
        StringBuilder sb = new StringBuilder(title + "\n");
        sb.append(String.format("%-4s%-14s%-6s%-6s%s%n", "#", "Name", "WPM", "Acc%", "Progress"));
        int i = 1;
        for (String p : data.split(";")) {
            if (p.isEmpty()) continue;
            String[] x = p.split(",");
            sb.append(String.format("%-4d%-14s%-6s%-6s%s%%%n", i++, x[0], x[1], x[2], x[3]));
        }
        return sb.toString();
    }

    void update() {
        if (!running) return;
        String t = input.getText();
        int n = Math.min(t.length(), text.length());
        int correct = 0;
        for (int i = 0; i < n; i++) if (t.charAt(i) == text.charAt(i)) correct++;
        double minutes = Math.max((System.currentTimeMillis() - startTime) / 60000.0, 0.02);
        int wpm = (int) Math.round(correct / 5.0 / minutes);
        int acc = t.length() == 0 ? 100 : correct * 100 / t.length();
        int pct = Math.min(100, t.length() * 100 / text.length());
        stats.setText("WPM: " + wpm + " | Accuracy: " + acc + "%");
        out.println("P|" + wpm + "|" + acc + "|" + pct);
        if (t.length() >= text.length()) {
            running = false;
            input.setEnabled(false);
            status.setText("Done! Waiting for others...");
            out.println("DONE");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Client().setVisible(true));
    }
}