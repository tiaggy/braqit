package me.tiaggy.braqit.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import me.tiaggy.braqit.domain.model.enums.Role;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {
    private Long id;
    private String username;
    private String passwordHash;
    private String salt;
    private Role role;
    private String locale;
    private Long playerId;
    private Boolean mustChangePassword;
    private String initialPasswordPlaintext;
}
