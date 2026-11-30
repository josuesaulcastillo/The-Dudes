package GUI;

import javax.swing.*;

public final class GameMenuBar extends JMenuBar {

    public GameMenuBar(Runnable fresh, Runnable computerWhite, Runnable computerBlack, Runnable save,
                       Runnable load, Runnable settings) {
        JMenu game = new JMenu("Game");
        addItem(game, "New Game", fresh);
        addItem(game, "Play vs. Computer as White", computerWhite);
        addItem(game, "Play vs. Computer as Black", computerBlack);
        addItem(game, "Save Game", save);
        addItem(game, "Load Game", load);

        JMenu appearance = new JMenu("Settings");
        addItem(appearance, "Customize Board", settings);

        add(game);
        add(appearance);
    }

    private void addItem(JMenu menu, String title, Runnable action) {
        JMenuItem item = new JMenuItem(title);
        item.addActionListener(event -> action.run());
        menu.add(item);
    }
}
