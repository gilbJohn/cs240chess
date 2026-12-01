package client;

import chess.ChessBoard;
import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;

import java.util.Set;

public class BoardRenderer {

    public static void draw(ChessBoard board, String color) {
        draw(board, color, Set.of(), null);
    }

    public static void draw(ChessBoard board, String color, Set<ChessPosition> highlights, ChessPosition selected) {
        boolean blackPerspective = "BLACK".equals(color);

        System.out.println(blackPerspective ? "   h  g  f  e  d  c  b  a" : "   a  b  c  d  e  f  g  h");

        for (int row = 0; row < 8; row++) {
            int rank = blackPerspective ? row + 1 : 8 - row;
            System.out.print(rank + " ");

            for (int col = 0; col < 8; col++) {
                int file = blackPerspective ? 8 - col : col + 1;
                ChessPosition position = new ChessPosition(rank, file);
                ChessPiece piece = board.getPiece(position);
                String background;

                if (position.equals(selected)) {
                    background = "\\033[48;5;226m";
                } else if(highlights.contains(position)) {
                    background = "\033[48;5;46m";
                } else if((rank + file) % 2 == 0) {
                    background = "\033[48;5;245m";
                } else {
                    background = "\033[48;5;252m";
                }

                System.out.print(background + "\033[30m" + " " + pieceSymbol(piece) + " " + "\033[0m");
            }

            System.out.println();
        }
    }

    private static char pieceSymbol(ChessPiece piece) {
        if (piece == null) {
            return ' ';
        }

        char symbol = switch (piece.getPieceType()) {
            case KNIGHT -> 'N';
            case BISHOP -> 'B';
            case KING -> 'K';
            case QUEEN -> 'Q';
            case ROOK -> 'R';
            case PAWN -> 'P';
        };
        if(piece.getTeamColor() == ChessGame.TeamColor.BLACK) {
            return Character.toLowerCase(symbol);
        }

        return symbol;
    }


}
