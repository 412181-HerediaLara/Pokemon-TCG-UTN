package ar.edu.utn.frc.tup.piii.dtos.common;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class FriendDTO {
    private String friendshipId;
    private String userId;
    private String username;
    private String avatarUrl;
    private String rank;
    private String rankIcon;
    private boolean online;
}
