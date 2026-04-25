package com.campus.network.entity;

public enum AlertType {
    TRAFFIC_EXCEEDED("流量超额"),
    BANDWIDTH_EXCEEDED("带宽超限"),
    SYSTEM_ERROR("系统错误");

    private String description;

    AlertType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
