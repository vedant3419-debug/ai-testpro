package com.aitestpro.backend.dto.connect;

public class ConnectGroupResponse {

    private final long id;
    private final String name;
    private final String description;

    public ConnectGroupResponse(long id, String name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}
