package com.coachhub.user.account.dto;

import com.coachhub.user.account.entity.UserRole;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;

public record AddRoleRequest(

        @NotNull(message = "Необходимо указать роль")
        UserRole role

) {

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static AddRoleRequest fromJson(JsonNode body) {

        if (body == null
                || !body.isObject()
                || body.size() != 1
                || !body.has("role")
                || !body.get("role").isTextual()) {

            throw new IllegalArgumentException(
                    "Request must contain a role"
            );
        }

        return new AddRoleRequest(
                UserRole.valueOf(body.get("role").textValue())
        );
    }
}