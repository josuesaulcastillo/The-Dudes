package GUI;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.SwingUtilities;

import GameState.Color;
import GameState.ComputerPlayer;
import GameState.Position;
import Pieces.King;
import Pieces.Pawn;
import Pieces.Piece;

public final class GuiFeaturesTest {
    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("chess-tests-");

        Color white = new Color("white");
        Color black = new Color("black");
        try {
            checkComputerPlayer(directory, white);
            checkComputerPlayer(directory, black);
            checkTwoPlayerGame(directory);
            checkSaveErrors(directory);

            SwingUtilities.invokeAndWait(() -> {
                checkBoardInput();
                checkAppearance();
                checkPieceImages(directory);
            });

            System.out.println("All GUI-feature regression checks passed.");
        } finally {
            try (var paths = Files.walk(directory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }

    private static void checkComputerPlayer(Path directory, Color computerColor) throws IOException {
        ChessSession game = new ChessSession();
        game.newGame(true, computerColor);

        if (computerColor.isColor("white")) {
            check(game.computerMode(), "Computer mode starts");
            check(game.moves().size() == 1,
                    "Computer starts with one opening move");
            check(!game.whiteTurn() && game.computerColor().isColor("white"),
                    "White computer opening leaves Black to move");
            check(!game.playComputerTurn(),
                    "Computer cannot take a second turn");

            check(game.move("E7", "E5"), "Human Black opens with E5");
            check(game.playComputerTurn(),
                    "Computer replies as White");
            check(game.moves().size() == 3 && !game.whiteTurn(),
                    "Human turn returns after the reply");

            check(game.undo() && game.moves().size() == 1 && !game.whiteTurn(),
                    "Undo removes the human move and computer reply");

            Path file = directory.resolve("computer-white.chess");
            game.save(file);
            ChessSession loaded = ChessSession.load(file);
            check(loaded.computerMode()
                            && loaded.computerColor().isColor("white")
                            && !loaded.whiteTurn(),
                    "Loading restores computer-White mode and turn");
            check(snapshot(loaded).equals(snapshot(game)),
                    "Computer-White save round trip");
            loaded.newGame();
            check(!loaded.computerMode() && !loaded.playComputerTurn(),
                    "New Game returns to two-player mode");
            return;
        }

        check(game.computerMode(), "Computer mode starts");
        check(!game.playComputerTurn(), "Computer waits for White");
        check(!game.move("E2", "E5"), "Illegal human move is rejected");
        check(game.whiteTurn() && game.moves().isEmpty(),
                "Illegal move preserves the turn and history");

        check(game.move("E2", "E4"), "White opens with E4");

        // Choosing a move should leave the board exactly as it was.
        String before = snapshot(game);
        var choice = new ComputerPlayer().chooseMove(game.board(), computerColor);
        check(choice != null, "Black has an opening reply");
        check(before.equals(snapshot(game)), "Thinking preserves the board and history");
        check(game.board().legalMoves(new Color("black")).contains(choice),
                "Computer chooses a legal move");

        check(game.playComputerTurn(), "Black plays its reply");
        check(game.whiteTurn() && game.moves().size() == 2,
                "One computer reply returns the turn to White");
        check(!game.playComputerTurn(), "Computer cannot take a second turn");
        check(game.undo() && game.moves().isEmpty() && game.whiteTurn(),
                "Undo takes back the human move and computer reply");

        // Black has mate in one after F3, E5, G4.
        check(game.move("F2", "F3"), "White plays F3");
        check(game.move("E7", "E5"), "Black plays E5");
        check(game.move("G2", "G4"), "White plays G4");

        Path file = directory.resolve("computer.chess");
        game.save(file);
        ChessSession loaded = ChessSession.load(file);

        check(loaded.computerMode() && !loaded.whiteTurn(),
                "Loading restores computer mode and Black's turn");
        check(snapshot(loaded).equals(snapshot(game)),
                "Loading restores the position and history");

        check(loaded.playComputerTurn(), "Computer plays the mating move");
        ChessSession.Move last = loaded.moves().get(3);
        check(last.from().equals("D8") && last.to().equals("H4"),
                "Computer finds Qh4 checkmate");
        check(loaded.finished() && loaded.board().isCheckmate(new Color("white")),
                "Checkmate ends the game");
        check(!loaded.playComputerTurn() && !loaded.move("A2", "A3"),
                "Game over blocks further moves");

        loaded.save(file);
        check(ChessSession.load(file).finished(),
                "Checkmate survives saving and loading");

        check(loaded.undo() && !loaded.finished() && loaded.whiteTurn()
                        && loaded.moves().size() == 2,
                "Model undo restores the position before G4");

        loaded.newGame();
        check(!loaded.computerMode() && !loaded.playComputerTurn(),
                "New Game returns to two-player mode");
    }

    private static void checkTwoPlayerGame(Path directory) throws IOException {
        ChessSession game = new ChessSession();
        check(!game.dirty(), "Fresh game starts clean");
        check(!game.move("A8", "A6"), "Black cannot move first");
        check(!game.move("A1", "B1"), "Cannot capture a friendly piece");

        check(game.move("E2", "E4"), "White pawn moves");
        check(!game.playComputerTurn(), "Two-player mode waits for Black");
        check(game.move("D7", "D5"), "Black pawn moves");
        check(game.move("E4", "D5"), "White pawn captures");

        Piece captured = game.moves().get(2).captured();
        check(captured instanceof Pawn && captured.getPosition() == null,
                "Captured pawn leaves the board");

        game.setOptions(new SettingsDialog.Options(2, 2, 2));
        Path file = directory.resolve("two-player.chess");
        game.save(file);
        check(!game.dirty(), "Successful save marks the game clean");

        ChessSession loaded = ChessSession.load(file);
        check(snapshot(loaded).equals(snapshot(game)), "Two-player save round trip");
        check(!loaded.computerMode(), "Two-player save keeps its mode");

        check(loaded.undo() && loaded.whiteTurn(), "Undo restores White's turn");
        check(loaded.board().getPiece(ChessSession.position("D5")) instanceof Pawn,
                "Undo restores captured pawn");
        check(loaded.board().getPiece(ChessSession.position("E4")) instanceof Pawn,
                "Undo restores moving pawn");

        check(loaded.move("E4", "E5"), "White can make a different move after Undo");
        loaded.save(file);
        check(snapshot(loaded).equals(snapshot(ChessSession.load(file))),
                "Revised history loads correctly");

        while (loaded.undo()) {
            // Rewind to the starting position.
        }

        check(loaded.whiteTurn() && loaded.moves().isEmpty(), "Repeated Undo");
        check(!loaded.undo(), "Undo stops at the starting position");

        loaded.newGame();
        check(!loaded.dirty() && !loaded.finished(), "New Game resets play");
        check(loaded.options().equals(game.options()), "New Game keeps appearance");
    }

    private static void checkSaveErrors(Path directory) throws IOException {
        ChessSession game = new ChessSession();
        game.move("E2", "E4");

        Path occupied = Files.createDirectory(directory.resolve("existing.chess"));
        Path sentinel = occupied.resolve("keep.txt");
        Files.writeString(sentinel, "keep");

        try {
            game.save(occupied);
            throw new AssertionError("Saving over a nonempty directory should fail");
        } catch (IOException expected) {
            check(game.dirty() && Files.readString(sentinel).equals("keep"),
                    "Failed save preserves existing data");
        }

        Path file = directory.resolve("invalid.chess");
        String[] invalid = {
                "bad",
                "DUDES_GUI_2\n9 0 0\n",
                "DUDES_GUI_2\n0 0 0\nZ9 E4\n",
                "DUDES_GUI_2\n0 0 0\nA8 A6\n"
        };

        String before = snapshot(game);
        for (String contents : invalid) {
            Files.writeString(file, contents);
            try {
                ChessSession.load(file);
                throw new AssertionError("Invalid save should be rejected");
            } catch (IOException expected) {
                check(before.equals(snapshot(game)), "Invalid load preserves active game");
            }
        }
    }

    private static void checkBoardInput() {
        ChessBoardGUI view = new ChessBoardGUI();
        view.setSize(640, 640);
        layout(view);

        List<String> clicks = new ArrayList<>();
        List<String> drags = new ArrayList<>();
        view.setSquareClickListener(square -> clicks.add(square.toString()));
        view.setSquareDragListener((from, to) -> drags.add(from + "->" + to));

        Container source = (Container) view.getComponent(0);
        Component sourcePiece = source.getComponent(0);
        Container target = (Container) view.getComponent(1);
        Component targetPiece = target.getComponent(0);

        sendMouseEvent(sourcePiece, MouseEvent.MOUSE_PRESSED,
                sourcePiece.getWidth() / 2, sourcePiece.getHeight() / 2);
        sendMouseEvent(source, MouseEvent.MOUSE_RELEASED, 2, 2);
        check(clicks.equals(List.of("A8")) && drags.isEmpty(), "Click selects A8");

        sendMouseEvent(source, MouseEvent.MOUSE_PRESSED, 2, 2);
        sendMouseEvent(targetPiece, MouseEvent.MOUSE_RELEASED,
                targetPiece.getWidth() / 2, targetPiece.getHeight() / 2);
        check(drags.equals(List.of("A8->B8")), "Drag identifies both squares");
    }

    private static void sendMouseEvent(Component component, int id, int x, int y) {
        MouseEvent event = new MouseEvent(component, id, System.currentTimeMillis(),
                0, x, y, 1, false, MouseEvent.BUTTON1);

        for (MouseListener listener : component.getMouseListeners()) {
            if (id == MouseEvent.MOUSE_PRESSED) {
                listener.mousePressed(event);
            } else {
                listener.mouseReleased(event);
            }
        }
    }

    private static void checkAppearance() {
        ChessSession game = new ChessSession();
        game.move("E2", "E4");
        game.move("D7", "D5");
        game.move("E4", "D5");

        ChessBoardGUI view = new ChessBoardGUI(game.board());
        GameHistoryPanel history = new GameHistoryPanel(() -> {});
        String before = boardText(game);

        for (int theme = 0; theme < 3; theme++) {
            for (int pieces = 0; pieces < 3; pieces++) {
                for (int size = 0; size < 3; size++) {
                    var options = new SettingsDialog.Options(theme, pieces, size);
                    game.setOptions(options);
                    view.setBoardColors(options.light(), options.dark());
                    view.setSquareSize(options.pixels());
                    SettingsDialog.stylePieces(view, pieces);
                    view.refresh(game.board());
                    history.refresh(game);

                    check(boardText(game).equals(before), "Appearance preserves the board");
                    check(view.getPreferredSize().width == options.pixels() * 8,
                            "Selected size applies to the board");
                    check(countPieces(view) == 31 && countPieces(history) == 1,
                            "Board and captured-piece panel agree");

                    view.setSize(view.getPreferredSize());
                    layout(view);
                    BufferedImage image = new BufferedImage(view.getWidth(),
                            view.getHeight(), BufferedImage.TYPE_INT_RGB);
                    Graphics2D graphics = image.createGraphics();
                    try {
                        view.printAll(graphics);
                    } finally {
                        graphics.dispose();
                    }
                }
            }
        }
    }

    private static void checkPieceImages(Path directory) {
        try {
            Path images = Files.createDirectory(directory.resolve("piece-images"));
            BufferedImage source = new BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB);
            source.setRGB(12, 12, 0xFF00FF00);
            ImageIO.write(source, "png", images.resolve("white_king.png").toFile());

            ChessPieceDisplay display = new ChessPieceDisplay();
            check(display.getImageDirectory().equals(Path.of("Pieces", "Images")),
                    "Default piece image folder");
            display.setImageDirectory(images);
            display.setPieceSize(48);
            display.setColorStyle(2);
            display.setPiece(new King(new Color("white"), null));

            Icon icon = display.getIcon();
            check(icon instanceof ImageIcon && icon.getIconWidth() == 48,
                    "Custom king image loads at the selected size");
            display.setPiece(new King(new Color("white"), null));
            check(display.getIcon() == icon, "Piece image is reused on redraw");
            display.setColorStyle(0);
            check(display.getIcon() != icon, "Classic style uses its own icon");
        } catch (IOException ex) {
            throw new AssertionError("Could not create the test image", ex);
        }
    }

    private static void layout(Container parent) {
        parent.doLayout();
        for (Component child : parent.getComponents()) {
            if (child instanceof Container nested) {
                layout(nested);
            }
        }
    }

    private static int countPieces(Component component) {
        int count = 0;
        if (component instanceof ChessPieceDisplay display
                && display.getDisplayedPiece() != null) {
            count++;
        }

        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                count += countPieces(child);
            }
        }
        return count;
    }

    private static String boardText(ChessSession game) {
        StringBuilder text = new StringBuilder();

        for (int rank = 1; rank <= 8; rank++) {
            for (char file = 'A'; file <= 'H'; file++) {
                Piece piece = game.board().getPiece(new Position(String.valueOf(file), rank));
                if (piece == null) {
                    text.append('.');
                } else {
                    text.append(piece.getClass().getSimpleName())
                            .append(piece.getColor().color)
                            .append(piece.getPosition());
                }
            }
        }

        text.append(game.whiteTurn()).append(game.finished());
        for (ChessSession.Move move : game.moves()) {
            text.append(move.description());
        }
        return text.toString();
    }

    private static String snapshot(ChessSession game) {
        return boardText(game) + game.options() + game.computerMode()
                + (game.computerColor() == null
                ? ""
                : game.computerColor().color);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
