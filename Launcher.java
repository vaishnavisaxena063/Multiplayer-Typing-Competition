import javax.swing.*;

public class Launcher {
    public static void main(String[] args) throws Exception {
        String[] options = {"Join a race", "Host a race"};
        int c = JOptionPane.showOptionDialog(null, "Multiplayer Typing Competition",
                "Welcome", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, options, options[0]);
        if (c == 0) Client.main(args);
        else if (c == 1) Server.main(new String[]{"gui"});
    }
}