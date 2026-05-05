package me.tiaggy.braqit.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Player {
    private Long id;
    private String fullName;
    private String fideId;
    private Integer rating;
    private String country;
    private String email;
    private String phone;
    private String iban;
    private LocalDateTime createdAt;
}
