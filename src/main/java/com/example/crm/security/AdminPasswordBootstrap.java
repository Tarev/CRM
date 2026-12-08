package com.example.crm.security;

import com.example.crm.model.user.AdminUser;
import com.example.crm.model.user.User;
import com.example.crm.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "crm.bootstrap.admin-password")
public class AdminPasswordBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminPasswordBootstrap.class);

    private final UserRepository users;
    private final AccountPasswords passwords;
    private final String login;
    private final String password;

    public AdminPasswordBootstrap(UserRepository users, AccountPasswords passwords,
                                  @Value("${crm.bootstrap.admin-login:admin}") String login,
                                  @Value("${crm.bootstrap.admin-password}") String password) {
        this.users = users;
        this.passwords = passwords;
        this.login = login;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        User user = users.findByLogin(login)
                .orElseThrow(() -> new IllegalStateException("Аккаунт для настройки первого администратора не найден."));
        if (!(user instanceof AdminUser)) {
            throw new IllegalStateException("Аккаунт для настройки первого администратора должен иметь роль ADMIN.");
        }
        if (user.getPasswordHash() == null && users.initializeAdminPassword(login, passwords.hash(password)) > 0) {
            log.info("Первый пароль администратора установлен, userId={}", user.getId());
        }
    }
}
