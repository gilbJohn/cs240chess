package handler;

import com.google.gson.Gson;
import dataaccess.DataAccess;
import dataaccess.DataAccessException;
import io.javalin.websocket.WsMessageContext;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;

public class WebSocketHandler {

    private final DataAccess dataAccess;
    private final Gson gson = new Gson();

    public WebSocketHandler(DataAccess dataAccess) {
        this.dataAccess = dataAccess;
    }

    public void handleMessage(WsMessageContext ctx) throws DataAccessException {
        UserGameCommand command = gson.fromJson(
                ctx.message(),
                UserGameCommand.class
        );

        if (command.getCommandType() == UserGameCommand.CommandType.CONNECT) {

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
            var message = new LoadGameMessage(gameData.game());
            ctx.send(new Gson().toJson(message));
        }
        System.out.println("Command received: " + command.getCommandType());
    }

    public DataAccess getDataAccess() {
        return dataAccess;
    }
}