package GUI;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

import GameState.Board;
import GameState.Color;
import GameState.ComputerPlayer;
import GameState.Position;
import Pieces.Piece;

public final class ChessSession {
    private final Board board = new Board();
    private final List<Move> moves = new ArrayList<>();

    private boolean whiteTurn = true;
    private boolean finished;
    private boolean computerMode;
    private Color computerColor;

    private SettingsDialog.Options options =
            new SettingsDialog.Options(0, 0, 1);

    private String savedState = document();

    public record Move(
            String from,
            String to,
            String pieceName,
            boolean white,
            Piece captured) {

        public String description() {
            return (white ? "White " : "Black ")
                    + pieceName + " " + from + " -> " + to
                    + (captured == null
                    ? ""
                    : " captures " + captured.getClass().getSimpleName());
        }
    }

    public Board board() {
        return board;
    }

    public boolean whiteTurn() {
        return whiteTurn;
    }

    public boolean finished() {
        return finished;
    }

    public boolean computerMode() {
        return computerMode;
    }

    public List<Move> moves() {
        return List.copyOf(moves);
    }

    public SettingsDialog.Options options() {
        return options;
    }
    
    public Color computerColor() {
        return computerColor;
    }

    public void setOptions(SettingsDialog.Options value) {
        options = java.util.Objects.requireNonNull(value);
    }

    public boolean dirty() {
        return !document().equals(savedState);
    }

    public static Position position(String square) {
        if (square == null || !square.matches("[A-H][1-8]")) {
            throw new IllegalArgumentException("Expected a square such as E2.");
        }

        return new Position(square.substring(0, 1), square.charAt(1) - '0');
    }

    public void newGame() {
        newGame(false);
    }

    public void newGame(boolean againstComputer) {
        if (againstComputer) {
            Color defaultColor = new Color("black");
            computerColor = defaultColor;
        } else {
            computerColor = null;
        }
        computerMode = againstComputer;
        board.initializePieces();
        moves.clear();
        whiteTurn = true;
        finished = false;
        savedState = document();
    }

    public void newGame(boolean againstComputer, Color computerColor) {
        newGame(againstComputer);
        java.util.Objects.requireNonNull(computerColor,
                "Computer color cannot be null.");
        if (!againstComputer) {
            this.computerColor = null;
            return;
        }
        this.computerColor = computerColor;
        if (computerColor.isColor("white")) {
            playComputerTurn();
        }
    }

    public boolean playComputerTurn() {
        if (!computerMode || computerColor == null || finished
                || (whiteTurn != computerColor.isColor("white"))) {
            return false;
        }

        Board.Move reply = new ComputerPlayer().chooseMove(board, computerColor);
        return reply != null && move(reply.from().toString(), reply.to().toString());
    }

    // Human and computer moves use the same board and history.
    public boolean move(String from, String to) {
        Position source = position(from);
        Position destination = position(to);

        if (finished || from.equals(to)) {
            return false;
        }

        Piece moving = board.getPiece(source);
        Piece target = board.getPiece(destination);

        if (moving == null || moving.getColor().isColor("white") != whiteTurn) {
            return false;
        }

        if (target != null && moving.getColor().isColor(target.getColor())) {
            return false;
        }

        Piece captured;
        try {
            captured = board.movePiece(source, destination);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return false;
        }

        moves.add(new Move(from, to, moving.getClass().getSimpleName(),
                whiteTurn, captured));

        whiteTurn = !whiteTurn;
        Color nextPlayer = new Color(whiteTurn ? "white" : "black");
        finished = board.legalMoves(nextPlayer).isEmpty();
        return true;
    }

    public boolean undo() {
        if (moves.isEmpty()) {
            return false;
        }

        // Undo a human move together with the computer reply that follows it.
        int count = 1;
        Move last = moves.get(moves.size() - 1);
        if (computerMode && computerColor != null
                && last.white == computerColor.isColor("white")
                && moves.size() >= 2) {
            count = 2;
        }
        List<Move> remaining =
                new ArrayList<>(moves.subList(0, moves.size() - count));

        board.initializePieces();
        moves.clear();
        whiteTurn = true;
        finished = false;

        for (Move previous : remaining) {
            move(previous.from(), previous.to());
        }

        return true;
    }

    private String document() {
        StringBuilder text = new StringBuilder(
                computerMode ? "DUDES_AI_1\n" : "DUDES_GUI_2\n");

        text.append(options.theme()).append(' ')
                .append(options.pieces()).append(' ')
                .append(options.size());
        if (computerMode) {
            text.append(' ').append(
                    computerColor != null
                            && computerColor.isColor("white")
                            ? "white" : "black");
        }
        text.append('\n');

        for (Move move : moves) {
            text.append(move.from()).append(' ')
                    .append(move.to()).append('\n');
        }

        return text.toString();
    }

    public void save(Path destination) throws IOException {
        Path target = destination.toAbsolutePath();
        Path temporary = Files.createTempFile(target.getParent(), ".chess-", ".tmp");
        String text = document();

        try {
            Files.writeString(temporary, text, StandardCharsets.UTF_8);
            Files.move(temporary, target,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
            savedState = text;
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public static ChessSession load(Path path) throws IOException {
        if (Files.size(path) > 1_000_000) {
            throw new IOException("Save file is too large.");
        }

        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);

        if (lines.size() < 2
                || !(lines.get(0).equals("DUDES_GUI_2")
                || lines.get(0).equals("DUDES_AI_1"))) {
            throw new IOException("Not a supported chess save file.");
        }

        ChessSession candidate = new ChessSession();
        candidate.computerMode = lines.get(0).equals("DUDES_AI_1");

        try {
            String[] settings = lines.get(1).trim().split("\\s+");

            if (settings.length != 3
                    && !(candidate.computerMode && settings.length == 4)) {
                throw new IllegalArgumentException();
            }

            candidate.setOptions(new SettingsDialog.Options(
                    Integer.parseInt(settings[0]),
                    Integer.parseInt(settings[1]),
                    Integer.parseInt(settings[2])));

            int moveStart = 2;
            if (candidate.computerMode) {
                candidate.computerColor = new Color("black");
                if (settings.length == 4) {
                    if (!settings[3].equals("white")
                            && !settings[3].equals("black")) {
                        throw new IllegalArgumentException();
                    }
                    candidate.computerColor = new Color(settings[3]);
                } else if (lines.size() >= 3
                        && (lines.get(2).equals("DUDES_AI_WHITE")
                        || lines.get(2).equals("DUDES_AI_BLACK"))) {
                    candidate.computerColor = new Color(
                            lines.get(2).equals("DUDES_AI_WHITE")
                                    ? "white" : "black");
                    moveStart = 3;
                }
            }

            for (int i = moveStart; i < lines.size(); i++) {
                String[] move = lines.get(i).trim().split("\\s+");

                if (move.length != 2 || !candidate.move(move[0], move[1])) {
                    throw new IllegalArgumentException();
                }
            }
        } catch (IllegalArgumentException ex) {
            throw new IOException("Invalid settings or moves in save file.", ex);
        }

        candidate.savedState = candidate.document();
        return candidate;
    }
}
