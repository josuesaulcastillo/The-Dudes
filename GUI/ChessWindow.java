package GUI;

import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;

import GameState.Color;
import Pieces.Piece;

public final class ChessWindow extends JFrame {
    private final ChessBoardGUI boardView;
    private ChessSession session = new ChessSession();
    private final GameHistoryPanel history = new GameHistoryPanel(this::undo);
    private final JLabel status = new JLabel();
    private String selected;

    public ChessWindow() {
        super("The Dudes - Chess");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);

        Color white = new Color("white");
        Color black = new Color("black");
        setJMenuBar(new GameMenuBar(
                () -> newGame(false),
                () -> newGame(true, white),
                () -> newGame(true, black),
                () -> saveGame(),
                this::loadGame,
                this::settings));

        boardView = new ChessBoardGUI();
        add(boardView, BorderLayout.CENTER);
        add(history, BorderLayout.EAST);

        status.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        add(status, BorderLayout.SOUTH);

        boardView.setSquareClickListener(
                position -> click(position.toString()));

        boardView.setSquareDragListener(
                (from, to) -> move(from.toString(), to.toString()));

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                if (mayDiscard()) {
                    dispose();
                }
            }
        });

        setResizable(false);
        applyAppearance();
        refresh();
        setLocationRelativeTo(null);
    }

    public ChessBoardGUI getBoardGUI() {
        return boardView;
    }

    private void click(String square) {
        if (session.finished()) return;

        Piece piece = session.board().getPiece(ChessSession.position(square));

        boolean humanTurn = !session.computerMode()
                || session.computerColor() == null
                || !session.computerColor().isColor(
                        session.whiteTurn() ? "white" : "black");

        if (piece != null && humanTurn
                && piece.getColor().isColor(humanWhite()
                        ? "white" : "black")) {
            selected = square.equals(selected) ? null : square;
            refresh();
        } else if (selected != null) {
            move(selected, square);
        }
    }

    private boolean humanWhite() {
        return !session.computerMode()
                || session.computerColor() == null
                || session.computerColor().isColor("black");
    }

    // Clicks and drags both come through this method.
    private void move(String from, String to) {
        if (session.finished()) return;
        if (session.computerMode()
                && session.computerColor() != null
                && session.computerColor().isColor(
                session.whiteTurn() ? "white" : "black")) {
            return;
        }

        selected = null;

        if (!session.move(from, to)) {
            refresh();
            status.setText("Choose a legal move for your piece.");
            return;
        }

        // The session checks the mode, turn, and game result before playing.
        session.playComputerTurn();
        refresh();

        if (session.finished()) {
            finishGame();
        }
    }

    private void finishGame() {
        Color nextPlayer = new Color(session.whiteTurn() ? "white" : "black");
        String winner = session.whiteTurn() ? "Black" : "White";

        String message = session.board().isCheck(nextPlayer)
                ? "Checkmate. " + winner + " wins!"
                : "Stalemate. Draw.";

        JOptionPane.showMessageDialog(
                this, message, "Game Over", JOptionPane.INFORMATION_MESSAGE);

        dispose();
    }

    private void undo() {
        if (session.finished()) return;

        session.undo();
        selected = null;
        refresh();
    }

    private void newGame(boolean againstComputer) {
        if (!mayDiscard()) return;

        session.newGame(againstComputer);
        selected = null;
        refresh();
    }

    private void newGame(boolean againstComputer, Color computerColor) {
        if (!mayDiscard()) return;

        session.newGame(againstComputer, computerColor);
        selected = null;
        refresh();
    }

    private boolean mayDiscard() {
        if (!session.dirty()) return true;

        int answer = JOptionPane.showOptionDialog(
                this,
                "Save your changes first?",
                "Unsaved game",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                new String[] {"Save", "Discard", "Cancel"},
                "Save");

        return answer == 1 || (answer == 0 && saveGame());
    }

    private JFileChooser chooser() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter(
                "Chess saves (*.chess)", "chess"));
        return chooser;
    }

    private boolean saveGame() {
        JFileChooser chooser = chooser();

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return false;
        }

        Path path = chooser.getSelectedFile().toPath();

        if (!path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".chess")) {
            path = path.resolveSibling(path.getFileName() + ".chess");
        }

        if (Files.exists(path)) {
            int answer = JOptionPane.showConfirmDialog(
                    this,
                    "Replace " + path.getFileName() + "?",
                    "Overwrite save",
                    JOptionPane.YES_NO_OPTION);

            if (answer != JOptionPane.YES_OPTION) return false;
        }

        try {
            session.save(path);
            refresh();
            status.setText("Game saved.");
            return true;
        } catch (IOException | SecurityException ex) {
            showError("Could not save game", ex);
            return false;
        }
    }

    private void loadGame() {
        JFileChooser chooser = chooser();

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try {
            ChessSession loaded = ChessSession.load(chooser.getSelectedFile().toPath());
            if (!mayDiscard()) return;

            session = loaded;
            selected = null;

            // A saved computer game can resume with Black to move.
            session.playComputerTurn();
            applyAppearance();
            refresh();

            if (session.finished()) {
                finishGame();
            }
        } catch (IOException | SecurityException ex) {
            showError("Could not load game", ex);
        }
    }

    private void settings() {
        new SettingsDialog(
                this,
                session.options(),
                options -> {
                    boolean resized = options.size() != session.options().size();
                    session.setOptions(options);

                    boardView.setBoardColors(options.light(), options.dark());
                    SettingsDialog.stylePieces(boardView, options.pieces());

                    if (resized) {
                        boardView.setSquareSize(options.pixels());
                        pack();
                    }

                    refresh();
                }).setVisible(true);
    }

    private void applyAppearance() {
        SettingsDialog.Options options = session.options();

        boardView.setBoardColors(options.light(), options.dark());
        boardView.setSquareSize(options.pixels());
        SettingsDialog.stylePieces(boardView, options.pieces());
        pack();
    }

    private void refresh() {
        boardView.refresh(session.board());
        boardView.clearHighlights();

        if (selected != null) {
            boardView.highlightSquare(ChessSession.position(selected), 1);
        }

        String side = session.whiteTurn() ? "White" : "Black";
        Color currentPlayer = new Color(side.toLowerCase(Locale.ROOT));
        boolean inCheck = session.board().isCheck(currentPlayer);

        if (inCheck) {
            boardView.highlightSquare(session.board().getKingPosition(currentPlayer), 2);
        }

        history.refresh(session);

        if (session.finished()) {
            status.setText("Game over");
        } else if (inCheck) {
            status.setText(side + " is in check.");
        } else {
            status.setText(side + " to move - click or drag a piece.");
        }

        String computerTitle = "";
        if (session.computerMode() && session.computerColor() != null) {
            boolean computerWhite = session.computerColor().isColor("white");
            computerTitle = computerWhite
                    ? " | You: Black vs. Computer: White"
                    : " | You: White vs. Computer: Black";
        }
        setTitle("The Dudes - Chess" + computerTitle
                + (session.dirty() ? " *" : ""));
    }

    private void showError(String title, Exception error) {
        JOptionPane.showMessageDialog(
                this, error.getMessage(), title, JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ChessWindow().setVisible(true));
    }
}
