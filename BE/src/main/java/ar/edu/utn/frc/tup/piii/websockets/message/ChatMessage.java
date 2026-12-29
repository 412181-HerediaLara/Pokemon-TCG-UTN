package ar.edu.utn.frc.tup.piii.websockets.message;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {
    private String gameId;
    private String senderId;
    private String senderName;
    private String message;
    private Instant timestamp;
}
