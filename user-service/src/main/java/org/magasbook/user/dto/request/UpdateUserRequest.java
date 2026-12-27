package org.magasbook.user.dto.request;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.magasbook.user.model.Preferences;

@Getter
@Setter
public class UpdateUserRequest {
    @NotNull
    private UUID id;
    @NotNull @Valid
    private FullnameRequest fullname;
    @NotBlank @Size(min = 5, max = 25)
    private String nickname;
    @NotNull @Min(14) @Max(120)
    private Byte age;
    @Size(max = 50)
    private List<@NotNull Preferences> preferences;
    @Email @Size(min = 1, max = 255)
    private String email;
    private Long telegramChatId;

    // Omitted contacts stay unchanged. Explicit null removes a contact.
    @JsonIgnore @Setter(AccessLevel.NONE)
    private boolean emailProvided;
    @JsonIgnore @Setter(AccessLevel.NONE)
    private boolean telegramChatIdProvided;

    public void setEmail(String email) {
        this.email = email;
        emailProvided = true;
    }

    public void setTelegramChatId(Long telegramChatId) {
        this.telegramChatId = telegramChatId;
        telegramChatIdProvided = true;
    }
}
