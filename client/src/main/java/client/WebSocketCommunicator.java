package client;

import chess.ChessMove;
import com.google.gson.Gson;
import jdk.jshell.spi.ExecutionControl;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;

public class WebSocketCommunicator implements WebSocket.Listener {
    private final WebSocket webSocket;
    private final ServerMessageObserver observer;
    private final Gson gson = new Gson();
    private final StringBuilder messageParts = new StringBuilder();

    public WebSocketCommunicator(ServerMessageObserver observer) {
        this.observer = observer;

        this.webSocket = HttpClient.newHttpClient()
                .newWebSocketBuilder()
                .buildAsync(URI.create("ws://localhost:8080/ws"), this)
                .join();
    }

    public void connect(String authToken, int gameID) {
        UserGameCommand command = new UserGameCommand(
                UserGameCommand.CommandType.CONNECT,
                authToken,
                gameID
        );

        System.out.println("Connecting to Game...");
        webSocket.sendText(gson.toJson(command), true).join();
    }

    public void leave(String authToken, int gameID) {
        UserGameCommand command = new UserGameCommand(
                UserGameCommand.CommandType.LEAVE,
                authToken,
                gameID
        );

        webSocket.sendText(gson.toJson(command), true).join();
        webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "Leaving Game");
    }

    public void move(String authToken, int gameID, ChessMove move) {
        MakeMoveCommand command = new MakeMoveCommand(
                authToken,
                gameID,
                move
        );

        webSocket.sendText(gson.toJson(command), true).join();
    }

    public void resign(String authToken, int gameID) {
        UserGameCommand command = new UserGameCommand(
                UserGameCommand.CommandType.RESIGN,
                authToken,
                gameID
        );

        webSocket.sendText(gson.toJson(command), true).join();
    }




    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {

        messageParts.append(data);

        if(last) {
            String completeMessage = messageParts.toString();
            messageParts.setLength(0);
            observer.notify(completeMessage);
        }
        webSocket.request(1);
        return null;
    }
}
