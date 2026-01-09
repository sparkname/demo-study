package com.lin.userservice.dto;

/**
 * 用户注册请求 DTO
 */
public class RegisterDTO {
    private String username; // 学号/用户名
    private String password; // 密码
    private String nickname; // 昵称（可选）
    private String phone; // 手机号（可选）
    private String inviteCode; // 邀请码（可选）

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getInviteCode() {
        return inviteCode;
    }

    public void setInviteCode(String inviteCode) {
        this.inviteCode = inviteCode;
    }
}
