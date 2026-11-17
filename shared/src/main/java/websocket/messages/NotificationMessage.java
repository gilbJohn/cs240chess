package websocket.messages;

import com.google.gson.annotations.SerializedName;

public class NotificationMessage extends ServerMessage {

    @SerializedName("message")
    private String notification = "";

    public NotificationMessage(String notification) {
        super(ServerMessageType.NOTIFICATION);
        this.notification = notification;
    }

    public String getError() {
        return notification;
    }
}
