package handler;

import com.google.gson.Gson;
import dataaccess.DataAccess;
import io.javalin.websocket.WsMessageContext;
import websocket.commands.UserGameCommand;

public class WebSocketHandler {

    private final DataAccess dataAccess;
    private final Gson gson = new Gson();

    public WebSocketHandler(DataAccess dataAccess) {
        this.dataAccess = dataAccess;
    }

    public void handleMessage(WsMessageContext ctx) {
        UserGameCommand command = gson.fromJson(
                ctx.message(),
                UserGameCommand.class
        );

        System.out.println("Command received: " + command.getCommandType());
    }
}