package client;

import com.google.gson.Gson;
import jdk.jshell.spi.ExecutionControl;
import websocket.commands.UserGameCommand;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;

public class WebSocketCommunicator implements WebSocket.Listener {
    private final WebSocket webSocket;
    private final ServerMessageObserver observer;
    private final Gson gson = new Gson();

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

        webSocket.sendText(gson.toJson(command), true).join();
    }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
        observer.notify(data.toString());
        webSocket.request(1);
        return null;
    }
}
