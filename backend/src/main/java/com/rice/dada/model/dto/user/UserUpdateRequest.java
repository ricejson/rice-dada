package com.rice.dada.model.dto.user;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import lombok.Data;

/** 管理员更新用户请求。 */
@Data
public class UserUpdateRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank
    @Size(max = 128)
    private String userName;

    @Size(max = 1024)
    private String userAvatar;

    @Size(max = 512)
    private String userProfile;

    @NotBlank
    @Pattern(regexp = "user|admin|ban")
    private String userRole;
}
