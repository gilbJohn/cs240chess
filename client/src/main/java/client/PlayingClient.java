package client;

import chess.ChessGame;
import com.google.gson.Gson;
import websocket.messages.LoadGameMessage;
import websocket.messages.ServerMessage;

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
        } else  {
            System.out.println("\nPlaying client received: " + message);

        }

    }

    public void printHelp() {
        System.out.println("""
            help - show gameplay commands
            redraw - redraw the board
            leave - leave the game
            move - make a move
            resign - resign from the game
            """);
    }

    public void leave() {
        communicator.leave(authToken, gameID);
    }

    public void move() {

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
}
