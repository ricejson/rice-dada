package com.rice.dada.model.dto.user;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import lombok.Data;

/** 管理员创建用户请求。 */
@Data
public class UserAddRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @Pattern(regexp = "[a-zA-Z0-9_]{4,32}")
    @NotBlank
    private String userAccount;

    @NotBlank
    @Size(min = 8, max = 72)
    private String userPassword;

    @NotBlank
    @Size(max = 128)
    private String userName;

    @NotBlank
    @Pattern(regexp = "user|admin|ban")
    private String userRole;
}
