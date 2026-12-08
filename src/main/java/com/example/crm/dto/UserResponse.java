package com.example.crm.dto;

import com.example.crm.model.Client;
import com.example.crm.model.user.CustomerUser;
import com.example.crm.model.user.User;
import com.example.crm.model.user.UserRole;

public record UserResponse(Long id, String login, String fullName, UserRole role, String accessDescription,
                           Client client) {
    public static UserResponse from(User user) {
        Client client = user instanceof CustomerUser customer ? customer.getClient() : null;
        return new UserResponse(user.getId(), user.getLogin(), user.getFullName(), user.getRole(),
                user.getAccessDescription(), client);
    }
}
