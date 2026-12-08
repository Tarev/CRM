package com.example.crm.security;

import com.example.crm.model.user.CustomerUser;
import com.example.crm.model.user.User;
import org.springframework.security.core.authority.AuthorityUtils;

final class CrmPrincipal extends org.springframework.security.core.userdetails.User {
    private final Long userId;
    private final Long clientId;

    CrmPrincipal(User user) {
        super(user.getLogin(), user.getPasswordHash() == null ? "" : user.getPasswordHash(),
                user.getPasswordHash() != null, true, true, true,
                AuthorityUtils.createAuthorityList("ROLE_" + user.getRole().name()));
        this.userId = user.getId();
        this.clientId = user instanceof CustomerUser customer && customer.getClient() != null
                ? customer.getClient().getId() : null;
    }

    Long userId() {
        return userId;
    }

    Long clientId() {
        return clientId;
    }
}
