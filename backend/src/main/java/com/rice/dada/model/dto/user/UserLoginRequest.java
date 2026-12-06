package com.rice.dada.model.dto.user;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import lombok.Data;

/** 用户登录请求。 */
@Data
public class UserLoginRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank
    @Size(max = 128)
    private String userAccount;

    @NotBlank
    @Size(max = 72)
    private String userPassword;
}
