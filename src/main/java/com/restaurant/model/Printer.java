package com.restaurant.model;

import java.time.OffsetDateTime;

public class Printer {
    private Long id;
    private String name;
    private String ip;
    private int port;
    private String role; // KITCHEN, BAR, CASHIER
    private boolean active;
    private OffsetDateTime createdAt;

    public Printer() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }

    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return name + " [" + role + "] " + ip + ":" + port;
    }
}
