import java.io.*;
import java.net.*;
import java.util.*;

public class Server {
    static final int PORT = 5000;
    static final int TIME_LIMIT = 60; // seconds
    static boolean finished = false;
    static final String TEXT = "Programming is the art of telling a computer what to do. "
            + "A good programmer writes code that humans can read and machines can run. "
            + "Practice every day, learn from your mistakes, and never stop building.";

    static class Player {
        String name; PrintWriter out;
        int wpm = 0, acc = 100, pct = 0; boolean done = false;
    }

    static final List<Player> players = new ArrayList<>();
    static boolean started = false;

    public static void main(String[] args) throws Exception {
        ServerSocket ss = new ServerSocket(PORT);
        System.out.println("Server running on port " + PORT);
        Thread acceptor = new Thread(() -> {
            try {
                while (true) {
                    Socket s = ss.accept();
                    new Thread(() -> handle(s)).start();
                }
            } catch (IOException e) { }
        });
        acceptor.setDaemon(true);
        acceptor.start();

        boolean gui = args.length > 0 && args[0].equals("gui");
        Scanner sc = gui ? null : new Scanner(System.in);
        while (true) {
            if (gui) {
                javax.swing.JOptionPane.showMessageDialog(null,
                    "Server running. Tell players to join with this IP:\n"
                    + InetAddress.getLocalHost().getHostAddress()
                    + "\n\nWhen everyone has joined, click OK to start the race.",
                    "Typing Server", javax.swing.JOptionPane.INFORMATION_MESSAGE);
            } else {
                System.out.println("Press ENTER to start the race (players joined: " + count() + ")");
                sc.nextLine();
            }
            if (count() > 0) break;
        }
        started = true;
        broadcast("TEXT|" + TEXT);
        for (int i = 3; i >= 1; i--) {
            broadcast("COUNT|" + i);
            Thread.sleep(1000);
        }
        broadcast("START");
        System.out.println("Race started!");
        new Thread(() -> {
            try {
                for (int t = TIME_LIMIT; t >= 0; t--) {
                    if (finished) return;
                    broadcast("TIME|" + t);
                    Thread.sleep(1000);
                }
            } catch (InterruptedException e) { }
            endRace();
        }).start();
    }

    static synchronized int count() { return players.size(); }

    static void handle(Socket s) {
        Player p = new Player();
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
            p.out = new PrintWriter(s.getOutputStream(), true);
            String line = in.readLine();
            if (line == null || !line.startsWith("JOIN|") || started) { s.close(); return; }
            p.name = line.substring(5).replaceAll("[|,;]", "").trim();
            if (p.name.isEmpty()) p.name = "Player";
            synchronized (players) { players.add(p); }
            System.out.println(p.name + " joined");
            broadcast("LOBBY|" + count() + " player(s) in lobby. Waiting for host...");

            while ((line = in.readLine()) != null) {
                String[] f = line.split("\\|");
                if (f[0].equals("P")) {
                    p.wpm = Integer.parseInt(f[1]);
                    p.acc = Integer.parseInt(f[2]);
                    p.pct = Integer.parseInt(f[3]);
                    broadcast("RANK|" + rankString());
                } else if (f[0].equals("DONE")) {
                    p.done = true;
                    broadcast("RANK|" + rankString());
                    checkAllDone();
                }
            }
        } catch (Exception e) {
        } finally {
            synchronized (players) { players.remove(p); }
        }
    }

    static void checkAllDone() {
        synchronized (players) {
            for (Player p : players) if (!p.done) return;
        }
        endRace();
    }

    static synchronized void endRace() {
        if (finished) return;
        finished = true;
        broadcast("FINAL|" + rankString());
        System.out.println("Race finished.");
    }

    static String rankString() {
        synchronized (players) {
            List<Player> l = new ArrayList<>(players);
            l.sort((a, b) -> a.pct != b.pct ? b.pct - a.pct : b.wpm - a.wpm);
            StringBuilder sb = new StringBuilder();
            for (Player p : l)
                sb.append(p.name).append(',').append(p.wpm).append(',')
                  .append(p.acc).append(',').append(p.pct).append(';');
            return sb.toString();
        }
    }

    static void broadcast(String msg) {
        synchronized (players) {
            for (Player p : players) p.out.println(msg);
        }
    }
}