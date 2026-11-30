package GameState;

import java.util.Collections;
import java.util.List;
import Pieces.*;

/** Plays Black and considers what White could capture on the next turn. */
public final class ComputerPlayer {
    public Board.Move chooseMove(Board board, Color color) {
        List<Board.Move> moves = board.legalMoves(color);
        Collections.shuffle(moves);

        Board.Move best = null;
        int bestScore = Integer.MIN_VALUE;
        Color otherColor = new Color("white");
        if (color.isColor("white")) {
            otherColor.setColor("black");
        }

        for (Board.Move move : moves) {
            int captured = value(board.getPiece(move.to()));
            int score = board.preview(move, () -> scorePosition(board, move, captured, otherColor));

            if (score > bestScore) {
                best = move;
                bestScore = score;
            }
        }

        return best;
    }

    private int scorePosition(Board board, Board.Move move, int captured, Color otherColor) {
        List<Board.Move> replies = board.legalMoves(otherColor);
        boolean check = board.isCheck(otherColor);

        if (replies.isEmpty()) {
            return check ? 10000 : 0;
        }

        int worstLoss = 0;
        for (Board.Move reply : replies) {
            worstLoss = Math.max(worstLoss, value(board.getPiece(reply.to())));
        }

        // Material comes first. Center control and check break close ties.
        return 100 * (captured - worstLoss)
                + center(move.to()) - center(move.from())
                + (check ? 3 : 0);
    }

    private int center(Position square) {
        int file = square.getFile().charAt(0) - 'A';
        return 14 - Math.abs(2 * file - 7)
                - Math.abs(2 * square.getRank() - 9);
    }

    private int value(Piece piece) {
        if (piece instanceof Queen) return 9;
        if (piece instanceof Rook) return 5;
        if (piece instanceof Bishop || piece instanceof Knight) return 3;
        if (piece instanceof Pawn) return 1;
        return 0;
    }
}
