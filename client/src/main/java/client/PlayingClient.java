package client;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPiece;
import chess.ChessPosition;
import com.google.gson.Gson;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class PlayingClient implements ServerMessageObserver{

    private final String color;
    private WebSocketCommunicator communicator;
    private String authToken;
    private int gameID;
    private volatile ChessGame currentGame;
    public PlayingClient(String color, Boolean playing) {
        this.color = color;

    }

    public void setConnection(WebSocketCommunicator communicator, String authToken, int gameID) {
        this.communicator = communicator;
        this.authToken = authToken;
        this.gameID = gameID;
    }

    @Override
    public void notify(String message) {
        Gson gson = new Gson();

        ServerMessage serverMessage = gson.fromJson(message, ServerMessage.class);

        if(serverMessage.getServerMessageType() == ServerMessage.ServerMessageType.LOAD_GAME) {
            LoadGameMessage loadGameMessage = gson.fromJson(message, LoadGameMessage.class);
            System.out.println(); // Start the board on a new line

            currentGame = loadGameMessage.getGame();

            BoardRenderer.draw(currentGame.getBoard(), color);
        } else  if(serverMessage.getServerMessageType() == ServerMessage.ServerMessageType.ERROR) {
            ErrorMessage error = gson.fromJson(message, ErrorMessage.class);
            System.out.println("\n" + error.getError());

        } else if (serverMessage.getServerMessageType() == ServerMessage.ServerMessageType.NOTIFICATION){
            NotificationMessage notification = gson.fromJson(message, NotificationMessage.class);
            System.out.println("\n" + notification.getError());
        }
    }

    public void printHelp() {
        System.out.println("""
            help - show gameplay commands
            redraw - redraw the board
            leave - leave the game
            move - make a move
            resign - resign from the game
            highlight <square> - show legal moves for a piece
            
            * Observers cannot move or resign *
            """);
    }

    public void leave() {
        communicator.leave(authToken, gameID);
    }

    public void move(String[] parts) {
        if (parts.length != 3  && parts.length != 4) {
            System.out.println("Usage: move <start> <end> [[queen|rook|bishop|knight] (If promoting a pawn)");
            return;
        }


        ChessPosition start = parsePosition(parts[1]);
        ChessPosition end = parsePosition(parts[2]);

        if(start == null || end == null) {
            System.out.println("Please input a valid command");
            return;
        }

        ChessPiece.PieceType promotion = null;

        if (parts.length == 4) {
            switch (parts[3].toLowerCase(Locale.ROOT)) {
                case "queen" -> promotion = ChessPiece.PieceType.QUEEN;
                case "rook" -> promotion = ChessPiece.PieceType.ROOK;
                case "knight" -> promotion = ChessPiece.PieceType.KNIGHT;
                case "bishop" -> promotion = ChessPiece.PieceType.BISHOP;
                default -> {
                    System.out.println("Choose queen, rook, bishop, or knight");
                    return;
                }
            }
        }

        ChessMove move = new ChessMove(start, end, promotion);
        communicator.move(authToken, gameID, move);

    }

    public void resign() {
        communicator.resign(authToken, gameID);
    }

    public void redraw() {
        ChessGame game = currentGame;

        if(game == null) {
            System.out.println("Can't load game");
            return;
        }

        BoardRenderer.draw(game.getBoard(), color);
    }

    private ChessPosition parsePosition(String square) {
        square = square.toLowerCase();

        if (square.length() != 2) {
            return null;
        }

        char file = square.charAt(0);
        char rank = square.charAt(1);

        if (file < 'a' || file > 'h' || rank < '1' || rank > '8') {
            return null;
        }

        int column = file - 'a' + 1;
        int row = rank - '0';

        return new ChessPosition(row, column);
    }

    public void highlight(String[] parts) {
        if (parts.length != 2) {
            System.out.println("Usage: highlight <square>");
            return;
        }
        ChessPosition start = parsePosition(parts[1]);

        if(start == null) {
            System.out.println("Please put a valid square");
            return;
        }

        ChessGame game = currentGame;
        if (game == null) {
            System.out.println("can't load game");
            return;
        }

        Gson gson = new Gson();
        ChessGame gameCopy = gson.fromJson(gson.toJson(game), ChessGame.class);

        var moves = gameCopy.validMoves(start);
        if(moves == null) {
            System.out.println("There is no piece on that square.");
            return;
        }

        Set<ChessPosition> highlights = new HashSet<>();
        for (ChessMove move: moves) {
            highlights.add(move.getEndPosition());
        }

        BoardRenderer.draw(gameCopy.getBoard(), color, highlights, start);
    }
}
