package handler;

import com.google.gson.Gson;
import dataaccess.DataAccess;
import dataaccess.DataAccessException;
import io.javalin.websocket.WsMessageContext;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class WebSocketHandler {

    private final DataAccess dataAccess;
    private final Gson gson = new Gson();
    private final Map<String, GameConnection> connections = new ConcurrentHashMap<>();

    public WebSocketHandler(DataAccess dataAccess) {
        this.dataAccess = dataAccess;
    }

    public void handleMessage(WsMessageContext ctx) throws DataAccessException {
        UserGameCommand command = gson.fromJson(
                ctx.message(),
                UserGameCommand.class
        );

        switch (command.getCommandType()) {
            case CONNECT -> {
                var auth = getDataAccess().getAuth(command.getAuthToken());

                if (auth == null) {
                    var error = new ErrorMessage("Error: Invalid auth token");
                    ctx.send(new Gson().toJson(error));
                    return;
                }

                if(command.getGameID() == null) {
                    var error = new ErrorMessage("Error: Invalid Game ID");
                    ctx.send(new Gson().toJson(error));
                    return;
                }

                var gameData = dataAccess.getGame(command.getGameID());

                if(gameData == null) {
                    var error = new ErrorMessage("Error: Game Not Found");
                    ctx.send(new Gson().toJson(error));
                    return;
                }
                connections.put(ctx.sessionId(), new GameConnection(command.getGameID(), auth.username(), ctx));

                var message = new LoadGameMessage(gameData.game());
                ctx.send(new Gson().toJson(message));

                String username = auth.username();
                String role;

                if(username.equals(gameData.whiteUsername())) {
                    role = "White";
                } else if (username.equals(gameData.blackUsername())) {
                    role = "Black";
                } else {
                    role = "Observer";
                }

                var notification = new NotificationMessage(username + " connected as " + role);

                for (var connection: connections.values()) {
                    if(connection.gameID() == command.getGameID() && !connection.context().sessionId().equals(ctx.sessionId())) {
                        connection.context().send(gson.toJson(notification));
                    }
                }
            }

            case MAKE_MOVE -> {

            }
            case LEAVE -> {

            }
            case RESIGN -> {
            }
        }

        System.out.println("Command received: " + command.getCommandType());

    }

    public DataAccess getDataAccess() {
        return dataAccess;
    }

    private record GameConnection(
            int gameID,
            String username,
            WsMessageContext context
    ) {}
}