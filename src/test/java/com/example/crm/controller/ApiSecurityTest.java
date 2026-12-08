package com.example.crm.controller;

import com.example.crm.MockRepositoriesTest;
import com.example.crm.model.Client;
import com.example.crm.model.Deal;
import com.example.crm.model.Task;
import com.example.crm.model.user.AdminUser;
import com.example.crm.model.user.CustomerUser;
import com.example.crm.model.user.ManagerUser;
import com.example.crm.model.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiSecurityTest extends MockRepositoriesTest {
    private static final String PASSWORD = "Test-password-123";
    private static final String NEW_PASSWORD = "Another-test-password";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PasswordEncoder encoder;

    private final Client client = new Client();
    private final ManagerUser manager = new ManagerUser("manager", "Manager");

    @BeforeEach
    void setUpAccounts() {
        client.setId(11L);
        String hash = encoder.encode(PASSWORD);
        stubAccount(1L, new AdminUser("admin", "Admin"), hash);
        stubAccount(2L, manager, hash);
        stubAccount(3L, new CustomerUser("customer", "Customer", client), hash);
        stubAccount(4L, new CustomerUser("unlinked", "Unlinked", null), hash);
        stubAccount(5L, new ManagerUser("legacy", "Legacy manager"), null);
    }

    @Test
    void anonymousAndInvalidCredentialsReturn401() throws Exception {
        mvc.perform(delete("/api/deals/20"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
        mvc.perform(get("/api/deals").with(httpBasic("manager", "wrong")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
        mvc.perform(get("/api/deals").with(httpBasic("legacy", PASSWORD)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/deals").with(httpBasic("manager", "x".repeat(73))))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(dealRepository);
    }

    @Test
    void managerReadsAndUpdatesDealsButCannotDeleteOrManageAccounts() throws Exception {
        Deal deal = deal(20L);
        when(dealRepository.findById(20L)).thenReturn(Optional.of(deal));
        when(dealRepository.save(deal)).thenReturn(deal);

        mvc.perform(get("/api/deals/20").with(httpBasic("manager", PASSWORD)))
                .andExpect(status().isOk());
        mvc.perform(patch("/api/deals/20/status?status=WON").with(httpBasic("manager", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WON"));
        mvc.perform(delete("/api/deals/20").with(httpBasic("manager", PASSWORD)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        mvc.perform(get("/api/users").with(httpBasic("manager", PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanDelete() throws Exception {
        when(dealRepository.existsById(20L)).thenReturn(true);
        mvc.perform(delete("/api/deals/20").with(httpBasic("admin", PASSWORD)))
                .andExpect(status().isNoContent());
        verify(dealRepository).deleteById(20L);
    }

    @Test
    void crossOriginBrowserRequestCannotStartDealProcessing() throws Exception {
        mvc.perform(post("/api/deals/process-new")
                        .header(HttpHeaders.ORIGIN, "https://other.example")
                        .with(httpBasic("manager", PASSWORD)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(dealRepository);
    }

    @Test
    void customerOnlyReadsOwnDealsAndClientCard() throws Exception {
        Deal ownDeal = deal(20L);
        when(dealRepository.search(null, 11L, null, null)).thenReturn(List.of(ownDeal));
        when(dealRepository.findByIdAndClientId(20L, 11L)).thenReturn(Optional.of(ownDeal));
        when(clientRepository.findById(11L)).thenReturn(Optional.of(client));

        mvc.perform(get("/api/deals").with(httpBasic("customer", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].client.id").value(11));
        mvc.perform(get("/api/deals/20").with(httpBasic("customer", PASSWORD)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/clients/11").with(httpBasic("customer", PASSWORD)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/deals/21").with(httpBasic("customer", PASSWORD)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        mvc.perform(get("/api/deals?clientId=12").with(httpBasic("customer", PASSWORD)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/clients/12").with(httpBasic("customer", PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerCannotAccessStaffOperationsOrReadWithoutAClientLink() throws Exception {
        mvc.perform(get("/api/deals/total?status=WON").with(httpBasic("customer", PASSWORD)))
                .andExpect(status().isForbidden());
        mvc.perform(head("/api/deals/total?status=WON").with(httpBasic("customer", PASSWORD)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/clients").with(httpBasic("customer", PASSWORD)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/deals/process-new").with(httpBasic("customer", PASSWORD)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/deals").with(httpBasic("unlinked", PASSWORD)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(dealRepository, clientRepository);
    }

    @Test
    void accountCreationHashesPasswordAndRequiresIt() throws Exception {
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        mvc.perform(post("/api/users").with(httpBasic("admin", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"new","fullName":"New Manager","role":"MANAGER","password":"%s"}
                                """.formatted(NEW_PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        verify(userRepository).save(argThat(user -> encoder.matches(NEW_PASSWORD, user.getPasswordHash())));

        mvc.perform(post("/api/users").with(httpBasic("admin", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"missing","fullName":"Missing Password","role":"MANAGER"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"));
    }

    @Test
    void updatePreservesOmittedPasswordAndReplacesSuppliedPassword() throws Exception {
        when(userRepository.findForUpdate(2L)).thenReturn(Optional.of(manager));
        when(userRepository.save(manager)).thenReturn(manager);

        mvc.perform(put("/api/users/2").with(httpBasic("admin", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"manager","fullName":"Updated Manager","role":"MANAGER"}
                                """))
                .andExpect(status().isOk());
        assertTrue(encoder.matches(PASSWORD, manager.getPasswordHash()));

        mvc.perform(put("/api/users/2").with(httpBasic("admin", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"manager","fullName":"Updated Manager","role":"MANAGER","password":"%s"}
                                """.formatted(NEW_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mvc.perform(get("/api/deals").with(httpBasic("manager", PASSWORD)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/deals").with(httpBasic("manager", NEW_PASSWORD)))
                .andExpect(status().isOk());
    }

    @Test
    void nestedAssigneeDoesNotExposePasswordHash() throws Exception {
        Task task = new Task();
        task.setAssignee(manager);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));

        mvc.perform(get("/api/tasks/7").with(httpBasic("admin", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignee.login").value("manager"))
                .andExpect(jsonPath("$.assignee.passwordHash").doesNotExist());
    }

    private void stubAccount(Long id, User user, String hash) {
        user.setId(id);
        user.setPasswordHash(hash);
        when(userRepository.findByLogin(user.getLogin())).thenReturn(Optional.of(user));
    }

    private Deal deal(Long id) {
        Deal deal = new Deal();
        deal.setId(id);
        deal.setClient(client);
        return deal;
    }
}
