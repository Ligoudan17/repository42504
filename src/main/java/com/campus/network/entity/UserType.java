package com.campus.network.entity;

public enum UserType {
    STUDENT("学生"),
    TEACHER("教师"),
    ADMIN("管理员");

    private String description;

    UserType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
