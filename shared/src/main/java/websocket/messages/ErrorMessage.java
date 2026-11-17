package websocket.messages;

import com.google.gson.annotations.SerializedName;

public class ErrorMessage extends ServerMessage{

    @SerializedName("errorMessage")
    private final String error;

    public ErrorMessage(String error) {
        super(ServerMessageType.ERROR);
        this.error = error;
    }

    public String getError() {
        return error;
    }
}
