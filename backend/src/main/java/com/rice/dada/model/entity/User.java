package com.rice.dada.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("`user`")
public class User extends BaseEntity {
    private String userAccount;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String userPassword;
    private String userName;
    private String userAvatar;
    private String userProfile;
    private String userRole;
}
