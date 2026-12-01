package handler;

import chess.ChessGame;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import dataaccess.DataAccess;
import dataaccess.DataAccessException;
import io.javalin.websocket.WsMessageContext;
import model.GameData;
import websocket.commands.MakeMoveCommand;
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
                MakeMoveCommand moveCommand = gson.fromJson(
                        ctx.message(),
                        MakeMoveCommand.class
                );

                var move = moveCommand.getMove();

                var auth = dataAccess.getAuth(command.getAuthToken());
                var connection = connections.get(ctx.sessionId());

                if (move == null) {
                    ctx.send(gson.toJson(new ErrorMessage("Error: No move provided")));
                    return;
                }

                if (auth == null || connection == null
                        || command.getGameID() == null
                        || connection.gameID() != command.getGameID()
                        || !connection.username().equals(auth.username())) {
                    ctx.send(gson.toJson(new ErrorMessage("Error: Cannot resign")));
                    return;
                }

                var gameData = dataAccess.getGame(command.getGameID());

                if (gameData == null) {
                    ctx.send(gson.toJson(new ErrorMessage("Error: Game not found")));
                    return;
                }

                String username = auth.username();

                boolean isPlayer = username.equals(gameData.whiteUsername()) || username.equals(gameData.blackUsername());


                if(!isPlayer) {
                    ctx.send(gson.toJson(new ErrorMessage("Error: Observers cannot make moves")));
                    return;
                }

                var game = gameData.game();

                if (game.isGameOver()) {
                    ctx.send(gson.toJson(new ErrorMessage("Error: Game is already over")));
                    return;
                }


                // Checking turn
                String currentPlayer;
                ChessGame.TeamColor turn = game.getTeamTurn();

                if(turn == ChessGame.TeamColor.WHITE) {
                    currentPlayer = gameData.whiteUsername();
                } else {
                    currentPlayer = gameData.blackUsername();
                }

                if(!username.equals(currentPlayer)) {
                    ctx.send(gson.toJson(new ErrorMessage("Error: It is not your turn")));
                    return;
                }

                //Checking if in checkmate or stalemate
                if (game.isInCheckmate(turn) || game.isInStalemate(turn)) {
                    ctx.send(gson.toJson(new ErrorMessage("Error: Game is already over")));
                    return;
                }

                try {
                    game.makeMove(move);
                } catch (InvalidMoveException e) {
                    ctx.send(gson.toJson(new ErrorMessage("Error: " + e.getMessage())));
                    return;
                }

                dataAccess.updateGame(gameData);

                var loadGame = new LoadGameMessage(game);

                for (var otherConnection : connections.values()) {
                    if (otherConnection.gameID() == command.getGameID()) {
                        otherConnection.context().send(gson.toJson(loadGame));
                    }
                }

                var moveNotification = new NotificationMessage(
                        username + " made the move: " + move
                );

                for (var otherConnection : connections.values()) {
                    if (otherConnection.gameID() == command.getGameID()
                            && !otherConnection.context().sessionId().equals(ctx.sessionId())) {
                        otherConnection.context().send(gson.toJson(moveNotification));
                    }
                }

                var nextTurn = game.getTeamTurn();

                String nextPlayer;
                if(nextTurn == ChessGame.TeamColor.WHITE) {
                    nextPlayer = gameData.whiteUsername();
                } else {
                    nextPlayer = gameData.blackUsername();
                }

                if (game.isInCheckmate(nextTurn) ) {
                    notifyGame(command.getGameID(), "Game over:" + nextPlayer + " is in checkmate");
                }
                else if(game.isInStalemate(nextTurn)) {
                    notifyGame(command.getGameID(), "Game over: stalemate");
                } else if(game.isInCheck(nextTurn)) {
                    notifyGame(command.getGameID(),  nextPlayer + " is in check");
                }
            }


            case LEAVE -> {
                var auth = dataAccess.getAuth(command.getAuthToken());
                var connection = connections.get(ctx.sessionId());

                if(auth == null || connection == null
                        || command.getGameID() == null || connection.gameID() != command.getGameID()
                        || !connection.username().equals(auth.username())) {
                    ctx.send(gson.toJson(new ErrorMessage("Error: Cannot Leave game")));
                    return;
                }

                var gameData = dataAccess.getGame(command.getGameID());

                if (gameData == null) {
                    ctx.send(gson.toJson(new ErrorMessage("Error: game not found")));
                    return;
                }

                String username = auth.username();
                String white = gameData.whiteUsername();
                String black = gameData.blackUsername();

                if (username.equals(white)) {
                    white = null;
                } else if (username.equals(black)) {
                    black = null;
                }

                GameData updatedGame = new GameData(
                        gameData.gameID(),
                        white,
                        black,
                        gameData.gameName(),
                        gameData.game()
                );
                dataAccess.updateGame(updatedGame);

                connections.remove(ctx.sessionId());

                var notification = new NotificationMessage(username + " left the game");

                for (var otherConnection : connections.values()) {
                    if (otherConnection.gameID() == command.getGameID()) {
                        otherConnection.context().send(gson.toJson(notification));
                    }
                }
            }



            case RESIGN -> {
                var auth = dataAccess.getAuth(command.getAuthToken());
                var connection = connections.get(ctx.sessionId());

                if (auth == null || connection == null
                        || command.getGameID() == null
                        || connection.gameID() != command.getGameID()
                        || !connection.username().equals(auth.username())) {
                    ctx.send(gson.toJson(new ErrorMessage("Error: Cannot resign")));
                    return;
                }

                var gameData = dataAccess.getGame(command.getGameID());

                if (gameData == null) {
                    ctx.send(gson.toJson(new ErrorMessage("Error: Game not found")));
                    return;
                }

                String username = auth.username();

                boolean isPlayer = username.equals(gameData.whiteUsername()) || username.equals(gameData.blackUsername());


                if(!isPlayer) {
                    ctx.send(gson.toJson(new ErrorMessage("Error: Observers cannot resign")));
                    return;
                }

                var game = gameData.game();

                if (game.isGameOver()) {
                    ctx.send(gson.toJson(new ErrorMessage("Error: Game is already over")));
                    return;
                }

                game.setGameOver(true);
                dataAccess.updateGame(gameData);

                var notification = new NotificationMessage(username + " resigned");

                for (var otherConnection : connections.values()) {
                    if (otherConnection.gameID() == command.getGameID()) {
                        otherConnection.context().send(gson.toJson(notification));
                    }
                }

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

    public void handleClose(String sessionID) {
        connections.remove(sessionID);
    }

    private void notifyGame(int gameID, String message) {
        var notification = new NotificationMessage(message);

        for (var connection : connections.values()) {
            if (connection.gameID() == gameID) {
                connection.context().send(gson.toJson(notification));
            }
        }
    }
}