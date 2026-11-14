package com.example.shop.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "账号不能为空")
        @Size(min = 3, max = 20, message = "账号长度需为 3~20 位")
        @Pattern(regexp = "^[A-Za-z0-9_]+$", message = "账号只能包含字母、数字和下划线")
        String username,

        @NotBlank(message = "邮箱不能为空")
        @Email(message = "邮箱格式不正确")
        @Size(max = 120, message = "邮箱过长")
        String email,

        /** 上限 72：BCrypt 只取前 72 字节。 */
        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 72, message = "密码长度需为 6~72 位")
        String password
) {
}
