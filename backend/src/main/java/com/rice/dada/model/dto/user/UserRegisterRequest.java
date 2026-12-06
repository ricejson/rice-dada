package com.rice.dada.model.dto.user;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import lombok.Data;

/** 用户注册请求。 */
@Data
public class UserRegisterRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @Pattern(regexp = "[a-zA-Z0-9_]{4,32}", message = "账号应为4-32位字母、数字或下划线")
    @NotBlank
    private String userAccount;

    @NotBlank
    @Size(min = 8, max = 72)
    private String userPassword;

    @NotBlank
    private String checkPassword;
}
