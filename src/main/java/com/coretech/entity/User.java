package com.coretech.entity;

import java.io.Serializable;

// Entity ánh xạ bảng Users kèm role_name từ bảng Roles
public class User implements Serializable {
    private static final long serialVersionUID = 1L;

    private int userId;
    private int roleId;
    private String username;
    private String password;
    private String fullname;
    private String email;
    private String phone;
    private boolean isActive;
    private String roleName;

    public User() {
    }

    public User(int userId, int roleId, String username, String password,
                String fullname, String email, String phone, boolean isActive, String roleName) {
        this.userId = userId;
        this.roleId = roleId;
        this.username = username;
        this.password = password;
        this.fullname = fullname;
        this.email = email;
        this.phone = phone;
        this.isActive = isActive;
        this.roleName = roleName;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getRoleId() {
        return roleId;
    }

    public void setRoleId(int roleId) {
        this.roleId = roleId;
    }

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

    public String getFullname() {
        return fullname;
    }

    public void setFullname(String fullname) {
        this.fullname = fullname;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public boolean isIsActive() {
        return isActive;
    }

    public void setIsActive(boolean isActive) {
        this.isActive = isActive;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }
}
