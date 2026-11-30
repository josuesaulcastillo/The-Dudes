package GameState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import Pieces.Bishop;
import Pieces.King;
import Pieces.Knight;
import Pieces.Pawn;
import Pieces.Piece;
import Pieces.Queen;
import Pieces.Rook;

public class Board {
    private Position[][] board;

    public Board() {
        board = new Position[8][8];

        for (int file = 0; file < 8; file++) {
            for (int rank = 1; rank <= 8; rank++) {
                board[file][rank - 1] =
                        new Position(String.valueOf((char) ('A' + file)), rank);
            }
        }

        initializePieces();
    }

    /**
     * Sets up both sides in their starting positions.
     */
    public void initializePieces() {
        clearBoard();

        Color white = new Color("white");
        Color black = new Color("black");

        placePiece(new Rook(white, new Position("A", 1)), "A", 1);
        placePiece(new Knight(white, new Position("B", 1)), "B", 1);
        placePiece(new Bishop(white, new Position("C", 1)), "C", 1);
        placePiece(new Queen(white, new Position("D", 1)), "D", 1);
        placePiece(new King(white, new Position("E", 1)), "E", 1);
        placePiece(new Bishop(white, new Position("F", 1)), "F", 1);
        placePiece(new Knight(white, new Position("G", 1)), "G", 1);
        placePiece(new Rook(white, new Position("H", 1)), "H", 1);

        for (char file = 'A'; file <= 'H'; file++) {
            String name = String.valueOf(file);
            placePiece(new Pawn(white, new Position(name, 2)), name, 2);
        }

        placePiece(new Rook(black, new Position("A", 8)), "A", 8);
        placePiece(new Knight(black, new Position("B", 8)), "B", 8);
        placePiece(new Bishop(black, new Position("C", 8)), "C", 8);
        placePiece(new Queen(black, new Position("D", 8)), "D", 8);
        placePiece(new King(black, new Position("E", 8)), "E", 8);
        placePiece(new Bishop(black, new Position("F", 8)), "F", 8);
        placePiece(new Knight(black, new Position("G", 8)), "G", 8);
        placePiece(new Rook(black, new Position("H", 8)), "H", 8);

        for (char file = 'A'; file <= 'H'; file++) {
            String name = String.valueOf(file);
            placePiece(new Pawn(black, new Position(name, 7)), name, 7);
        }
    }

    private void clearBoard() {
        for (Position[] file : board) {
            for (Position square : file) {
                square.setPiece(null);
            }
        }
    }

    private void placePiece(Piece piece, String file, int rank) {
        Position location = getBoardPosition(new Position(file, rank));

        if (location == null || location.getPiece() != null) {
            return;
        }

        location.setPiece(piece);
        piece.setPosition(location);
    }

    private Position getBoardPosition(Position position) {
        if (position == null) return null;

        String file = position.getFile();
        int rank = position.getRank();

        if (file == null || file.length() != 1) return null;

        int fileIndex = Character.toUpperCase(file.charAt(0)) - 'A';
        if (fileIndex < 0 || fileIndex > 7 || rank < 1 || rank > 8) {
            return null;
        }

        return board[fileIndex][rank - 1];
    }

    public Piece getPiece(Position position) {
        Position square = getBoardPosition(position);
        return square == null ? null : square.getPiece();
    }

    public record Move(Position from, Position to) {}

    /**
     * Makes a legal move and returns the captured piece, if any.
     */
    public Piece movePiece(Position from, Position to) {
        Position source = getBoardPosition(from);
        Position destination = getBoardPosition(to);

        if (source == null || destination == null) {
            throw new IllegalArgumentException("Both positions must be on the board.");
        }
        if (source == destination) return null;

        Piece piece = source.getPiece();
        if (piece == null) {
            throw new IllegalStateException("There is no piece at the source position.");
        }

        Move move = new Move(source, destination);

        if (!piece.possibleMoves(this).contains(destination) || !kingSafe(move, piece)) {
            throw new IllegalArgumentException("Illegal chess move.");
        }

        return relocate(source, destination);
    }

    private Piece relocate(Position from, Position to) {
        Piece moving = from.getPiece();
        Piece captured = to.getPiece();

        from.setPiece(null);
        to.setPiece(moving);
        moving.setPosition(to);

        if (captured != null) {
            captured.setPosition(null);
        }

        return captured;
    }

    /**
     * Tries a move, evaluates the resulting position, then restores the board.
     */
    <T> T preview(Move move, Supplier<T> evaluation) {
        Position from = getBoardPosition(move.from());
        Position to = getBoardPosition(move.to());
        Piece captured = relocate(from, to);

        try {
            return evaluation.get();
        } finally {
            relocate(to, from);
            to.setPiece(captured);

            if (captured != null) {
                captured.setPosition(to);
            }
        }
    }

    private boolean kingSafe(Move move, Piece piece) {
        return !(getPiece(move.to()) instanceof King)
                && preview(move, () -> !isCheck(piece.getColor()));
    }

    /**
     * Finds every move this side can make while keeping its king safe.
     */
    public List<Move> legalMoves(Color color) {
        List<Move> moves = new ArrayList<>();

        for (Position[] file : board) {
            for (Position from : file) {
                Piece piece = from.getPiece();

                if (piece == null || !piece.getColor().isColor(color)) {
                    continue;
                }

                for (Position to : piece.possibleMoves(this)) {
                    Move move = new Move(from, to);

                    if (kingSafe(move, piece)) {
                        moves.add(move);
                    }
                }
            }
        }

        return moves;
    }

    public Position getKingPosition(Color color) {
        if (color == null) {
            throw new IllegalArgumentException("King color is undefined.");
        }

        for (Position[] file : board) {
            for (Position square : file) {
                Piece piece = square.getPiece();

                if (piece instanceof King && piece.getColor() != null
                        && piece.getColor().isColor(color)) {
                    return square;
                }
            }
        }

        throw new IllegalStateException(color + " has no king.");
    }

    public boolean isCheck(Color color) {
        if (color == null) {
            throw new IllegalArgumentException("Check color is undefined.");
        }

        Position king = getKingPosition(color);

        for (Position[] file : board) {
            for (Position square : file) {
                Piece piece = square.getPiece();

                if (piece == null || piece.getColor() == null
                        || piece.getColor().isColor(color)) {
                    continue;
                }

                if (piece.possibleMoves(this).contains(king)) {
                    return true;
                }
            }
        }

        return false;
    }

    public boolean isCheckmate(Color color) {
        return isCheck(color) && legalMoves(color).isEmpty();
    }

    public void placePiece(Piece piece) {
        if (piece == null || piece.getPosition() == null) {
            throw new IllegalArgumentException("Piece and position must not be null.");
        }

        Position square = getBoardPosition(piece.getPosition());

        if (square == null) {
            throw new IllegalArgumentException("Position must be on the board.");
        }
        if (square.getPiece() != null) {
            throw new IllegalStateException("Square is already occupied.");
        }

        square.setPiece(piece);
        piece.setPosition(square);
    }

    public void display() {
        for (int rank = board[0].length - 1; rank >= 0; rank--) {
            System.out.print((rank + 1) + " ");

            for (int file = 0; file < board.length; file++) {
                Piece piece = board[file][rank].getPiece();
                char symbol = ' ';

                if (piece != null) {
                    String name = piece.getClass().getSimpleName();
                    symbol = name.isEmpty() ? '?' : name.charAt(0);

                    if (piece.getColor() != null && "black".equals(piece.getColor().color)) {
                        symbol = Character.toLowerCase(symbol);
                    }
                }

                System.out.print("|" + symbol);
            }

            System.out.println("|");
        }

        System.out.println("  A B C D E F G H");
    }
}
