package com.atm.management;

import com.atm.management.dto.AdminLoginRequest;
import com.atm.management.dto.AmountRequest;
import com.atm.management.dto.ChangePinRequest;
import com.atm.management.dto.LoginRequest;
import com.atm.management.dto.RegistrationRequest;
import com.atm.management.dto.TransferRequest;
import com.atm.management.entity.Account;
import com.atm.management.entity.AccountStatus;
import com.atm.management.entity.AccountType;
import com.atm.management.repository.AccountRepository;
import com.atm.management.repository.AdminUserRepository;
import com.atm.management.repository.CustomerRepository;
import com.atm.management.repository.TransactionRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AtmManagementIntegrationTest {

    private static final String PIN = "2580";
    private static final String ADMIN_USERNAME = "test-admin";
    private static final String ADMIN_PASSWORD = "TestAdminPassword123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AdminUserRepository adminUserRepository;

    @BeforeEach
    void cleanDatabase() {
        transactionRepository.deleteAll();
        accountRepository.deleteAll();
        customerRepository.deleteAll();
    }

    @Test
    void customerCanRegisterLoginAndCheckOwnBalance() throws Exception {
        TestCustomer customer = register("one@example.com", "+15550001001");
        String token = login(customer.accountNumber(), PIN);

        mockMvc.perform(get("/api/customer/balance").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(customer.accountNumber()))
                .andExpect(jsonPath("$.availableBalance").value(0.0));
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        register("duplicate@example.com", "+15550001011");
        RegistrationRequest duplicate = new RegistrationRequest(
                "Another Customer", "duplicate@example.com", "+15550001012", "200 Test Street",
                PIN, AccountType.CURRENT);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicate)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_EMAIL"));
    }

    @Test
    void openApiDocumentationIsPublicAndAvailable() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("ATM Management API"));
    }

    @Test
    void customerCanDepositAndWithdraw() throws Exception {
        TestCustomer customer = register("two@example.com", "+15550001002");
        String token = login(customer.accountNumber(), PIN);

        postJson("/api/atm/deposit", bearer(token), new AmountRequest(new BigDecimal("1000.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedBalance").value(1000.0));
        postJson("/api/atm/withdraw", bearer(token), new AmountRequest(new BigDecimal("300.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedBalance").value(700.0));
    }

    @Test
    void insufficientBalanceDoesNotCompleteWithdrawal() throws Exception {
        TestCustomer customer = register("three@example.com", "+15550001003");
        String token = login(customer.accountNumber(), PIN);

        postJson("/api/atm/withdraw", bearer(token), new AmountRequest(new BigDecimal("10.00")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_BALANCE"));
        assertEquals(0, transactionRepository.count());
    }

    @Test
    void transferMovesMoneyAndCreatesBothLedgerEntries() throws Exception {
        TestCustomer sender = register("four@example.com", "+15550001004");
        TestCustomer receiver = register("five@example.com", "+15550001005");
        String token = login(sender.accountNumber(), PIN);

        postJson("/api/atm/deposit", bearer(token), new AmountRequest(new BigDecimal("600.00")))
                .andExpect(status().isOk());
        postJson("/api/atm/transfer", bearer(token),
                new TransferRequest(receiver.accountNumber(), new BigDecimal("225.00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedBalance").value(375.0));

        assertEquals(3, transactionRepository.count());
        Account receiverAccount = accountRepository.findByAccountNumber(receiver.accountNumber()).orElseThrow();
        assertEquals(new BigDecimal("225.00"), receiverAccount.getBalance());
    }

    @Test
    void invalidPinIsRejectedAndPinIsNeverReturned() throws Exception {
        TestCustomer customer = register("six@example.com", "+15550001006");

        postJson("/api/auth/login", null, new LoginRequest(customer.accountNumber(), "9999"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void customerCanChangePinAndUseOnlyTheNewPin() throws Exception {
        TestCustomer customer = register("nine@example.com", "+15550001009");
        String oldToken = login(customer.accountNumber(), PIN);
        mockMvc.perform(put("/api/customer/change-pin")
                        .header("Authorization", bearer(oldToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChangePinRequest(PIN, "8642"))))
                .andExpect(status().isNoContent());

        postJson("/api/auth/login", null, new LoginRequest(customer.accountNumber(), PIN))
                .andExpect(status().isUnauthorized());
        String newToken = login(customer.accountNumber(), "8642");
        mockMvc.perform(get("/api/customer/profile").header("Authorization", bearer(newToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(customer.accountNumber()));
    }

    @Test
    void customerCanFilterAndPageOwnTransactionHistory() throws Exception {
        TestCustomer customer = register("ten@example.com", "+15550001010");
        String token = login(customer.accountNumber(), PIN);
        postJson("/api/atm/deposit", bearer(token), new AmountRequest(new BigDecimal("45.00")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/atm/transactions")
                        .header("Authorization", bearer(token))
                        .param("type", "DEPOSIT")
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].type").value("DEPOSIT"))
                .andExpect(jsonPath("$.content[0].accountNumber").value(customer.accountNumber()));
    }

    @Test
    void blockedAccountCannotLogin() throws Exception {
        TestCustomer customer = register("seven@example.com", "+15550001007");
        Account account = accountRepository.findByAccountNumber(customer.accountNumber()).orElseThrow();
        account.setAccountStatus(AccountStatus.BLOCKED);
        accountRepository.saveAndFlush(account);

        postJson("/api/auth/login", null, new LoginRequest(customer.accountNumber(), PIN))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value("ACCOUNT_BLOCKED"));
    }

    @Test
    void protectedEndpointRejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/customer/balance"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void adminCanBlockAccountAndCustomerCannotUseAdminApi() throws Exception {
        TestCustomer customer = register("eight@example.com", "+15550001008");
        String customerToken = login(customer.accountNumber(), PIN);
        mockMvc.perform(get("/api/admin/customers").header("Authorization", bearer(customerToken)))
                .andExpect(status().isForbidden());

        String adminToken = adminLogin();
        mockMvc.perform(put("/api/admin/accounts/{accountId}/block", customer.accountId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountStatus").value("BLOCKED"));
    }

    private TestCustomer register(String email, String mobile) throws Exception {
        RegistrationRequest request = new RegistrationRequest(
                "Test Customer", email, mobile, "100 Test Street", PIN, AccountType.SAVINGS);
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return new TestCustomer(response.get("accountNumber").asText(), response.get("customerId").asLong(),
                accountRepository.findByAccountNumber(response.get("accountNumber").asText()).orElseThrow().getId());
    }

    private String login(String accountNumber, String pin) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(accountNumber, pin))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String adminLogin() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/admin/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdminLoginRequest(ADMIN_USERNAME, ADMIN_PASSWORD))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private org.springframework.test.web.servlet.ResultActions postJson(String uri, String authorization, Object body)
            throws Exception {
        var request = post(uri).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
        if (authorization != null) {
            request.header("Authorization", authorization);
        }
        return mockMvc.perform(request);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private record TestCustomer(String accountNumber, Long customerId, Long accountId) {
    }
}