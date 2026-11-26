package client;

import com.google.gson.Gson;
import websocket.messages.LoadGameMessage;
import websocket.messages.ServerMessage;

public class PlayingClient implements ServerMessageObserver{

    private final String color;
    public PlayingClient(String color, Boolean playing) {
        this.color = color;
    }

    @Override
    public void notify(String message) {
        Gson gson = new Gson();

        ServerMessage serverMessage = gson.fromJson(message, ServerMessage.class);

        if(serverMessage.getServerMessageType() == ServerMessage.ServerMessageType.LOAD_GAME) {
            LoadGameMessage loadGameMessage = gson.fromJson(message, LoadGameMessage.class);
            System.out.println(); // Start the board on a new line

            BoardRenderer.draw(loadGameMessage.getGame().getBoard(), color);
        } else  {
            System.out.println("\nPlaying client received: " + message);

        }

    }
}
