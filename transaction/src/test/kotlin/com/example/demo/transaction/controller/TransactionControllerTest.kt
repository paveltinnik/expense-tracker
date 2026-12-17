package com.example.demo.transaction.controller

import com.example.demo.account.entity.AccountEntity
import com.example.demo.category.entity.CategoryEntity
import com.example.demo.category.entity.CategoryType
import com.example.demo.common.exception.NotFoundException
import com.example.demo.transaction.entity.TransactionEntity
import com.example.demo.transaction.service.TransactionService
import com.example.demo.user.entity.UserEntity
import com.example.demo.user.security.AppUserDetails
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import java.math.BigDecimal
import java.time.Instant
import java.util.*

@WebMvcTest(TransactionController::class)
@AutoConfigureMockMvc(addFilters = false)
@Import(TransactionControllerTest.MvcConfig::class, TransactionControllerTest.MockConfig::class)
class TransactionControllerTest {

    @TestConfiguration
    class MockConfig {
        @Bean
        fun transactionService(): TransactionService = mockk(relaxed = true)
    }

    @TestConfiguration
    class MvcConfig : WebMvcConfigurer {
        override fun addArgumentResolvers(
            resolvers: MutableList<HandlerMethodArgumentResolver>
        ) {
            resolvers.add(AuthenticationPrincipalArgumentResolver())
        }
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var transactionService: TransactionService

    private val testUserId: UUID = UUID.randomUUID()
    private lateinit var user: UserEntity
    private lateinit var account: AccountEntity
    private lateinit var expenseCategory: CategoryEntity
    private lateinit var incomeCategory: CategoryEntity
    private lateinit var transaction: TransactionEntity

    @BeforeEach
    fun setUp() {
        user = UserEntity(
            id = testUserId,
            login = "testuser",
            passwordHash = "hashed"
        )
        account = AccountEntity(
            id = UUID.randomUUID(), user = user,
            name = "Main Account", currency = "USD",
            balance = BigDecimal("1000.00")
        )
        expenseCategory = CategoryEntity(
            id = UUID.randomUUID(), user = user,
            name = "Food", type = CategoryType.EXPENSE
        )
        incomeCategory = CategoryEntity(
            id = UUID.randomUUID(), user = user,
            name = "Salary", type = CategoryType.INCOME
        )
        transaction = TransactionEntity(
            id = UUID.randomUUID(), account = account,
            category = expenseCategory, amount = BigDecimal("-100.00"),
            occurredAt = Instant.parse("2026-12-13T10:00:00Z")
        )

        SecurityContextHolder.getContext().authentication = buildAuthentication()
    }

    @AfterEach
    fun tearDown() {
        SecurityContextHolder.clearContext()
    }

    private fun buildAuthentication(): UsernamePasswordAuthenticationToken {
        val authorities = listOf(SimpleGrantedAuthority("ROLE_USER"))
        val principal = mockk<AppUserDetails>(relaxed = true) {
            every { userId } returns testUserId
            every { this@mockk.authorities } returns authorities
        }
        return UsernamePasswordAuthenticationToken(principal, null, authorities)
    }

    // ---------- GET /api/v1/transactions ----------

    @Test
    fun `findAll returns 200 with list`() {
        every { transactionService.findAll(testUserId) } returns listOf(transaction)

        mockMvc.perform(get("/api/v1/transactions"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(transaction.id.toString()))
            .andExpect(jsonPath("$[0].amount").value(-100.0))
            .andExpect(jsonPath("$[0].account.id").value(account.id.toString()))
            .andExpect(jsonPath("$[0].category.id").value(expenseCategory.id.toString()))
    }

    @Test
    fun `findAll returns 200 with empty list`() {
        every { transactionService.findAll(testUserId) } returns emptyList()

        mockMvc.perform(get("/api/v1/transactions"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(0))
    }

    @Test
    fun `findAll calls findAllByPeriod when both bounds present`() {
        val from = Instant.parse("2026-01-01T00:00:00Z")
        val to = Instant.parse("2026-12-31T23:59:59Z")
        every { transactionService.findAllByPeriod(testUserId, from, to) } returns listOf(transaction)

        mockMvc.perform(
            get("/api/v1/transactions")
                .param("from", "2026-01-01T00:00:00Z")
                .param("to", "2026-12-31T23:59:59Z")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(1))
    }

    @Test
    fun `findAll ignores date range when only one bound present`() {
        every { transactionService.findAll(testUserId) } returns listOf(transaction)

        mockMvc.perform(
            get("/api/v1/transactions").param("from", "2026-01-01T00:00:00Z")
        )
            .andExpect(status().isOk)
    }

    @Test
    fun `findAll returns 400 on malformed from`() {
        mockMvc.perform(
            get("/api/v1/transactions")
                .param("from", "not-a-date")
                .param("to", "2026-12-31T23:59:59Z")
        )
            .andExpect(status().isBadRequest)
    }

    // ---------- GET /api/v1/transactions/{id} ----------

    @Test
    fun `findById returns 200`() {
        every { transactionService.getById(transaction.id, testUserId) } returns transaction

        mockMvc.perform(get("/api/v1/transactions/{id}", transaction.id))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(transaction.id.toString()))
            .andExpect(jsonPath("$.amount").value(-100.0))
    }

    @Test
    fun `findById returns 404 when missing`() {
        val missingId = UUID.randomUUID()
        every { transactionService.getById(missingId, testUserId) } throws
                NotFoundException("Transaction not found")

        mockMvc.perform(get("/api/v1/transactions/{id}", missingId))
            .andExpect(status().isNotFound)
    }

    @Test
    fun `findById returns 400 on malformed UUID`() {
        mockMvc.perform(get("/api/v1/transactions/{id}", "not-a-uuid"))
            .andExpect(status().isBadRequest)
    }

    // ---------- POST /api/v1/transactions ----------

    @Test
    fun `create returns 201`() {
        every { transactionService.create(any(), testUserId) } returns transaction

        val body = """
            {
              "accountId": "${account.id}",
              "categoryId": "${expenseCategory.id}",
              "amount": -100.00,
              "occurredAt": "2026-12-13T10:00:00Z",
              "description": "Lunch"
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/v1/transactions")
                .contentType(MediaType.APPLICATION_JSON).content(body).with(csrf())
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").value(transaction.id.toString()))
    }

    @Test
    fun `create accepts null description`() {
        every { transactionService.create(any(), testUserId) } returns transaction

        val body = """
            {
              "accountId": "${account.id}",
              "categoryId": "${expenseCategory.id}",
              "amount": -100.00,
              "occurredAt": "2026-12-13T10:00:00Z"
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/v1/transactions")
                .contentType(MediaType.APPLICATION_JSON).content(body).with(csrf())
        )
            .andExpect(status().isCreated)
    }

    @Test
    fun `create returns 400 when accountId missing`() {
        val body = """
            {
              "categoryId": "${expenseCategory.id}",
              "amount": -100.00,
              "occurredAt": "2026-12-13T10:00:00Z"
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/v1/transactions")
                .contentType(MediaType.APPLICATION_JSON).content(body).with(csrf())
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `create returns 400 when categoryId missing`() {
        val body = """
            {
              "accountId": "${account.id}",
              "amount": -100.00,
              "occurredAt": "2026-12-13T10:00:00Z"
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/v1/transactions")
                .contentType(MediaType.APPLICATION_JSON).content(body).with(csrf())
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `create returns 400 when amount missing`() {
        val body = """
            {
              "accountId": "${account.id}",
              "categoryId": "${expenseCategory.id}",
              "occurredAt": "2026-12-13T10:00:00Z"
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/v1/transactions")
                .contentType(MediaType.APPLICATION_JSON).content(body).with(csrf())
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `create returns 400 when occurredAt missing`() {
        val body = """
            {
              "accountId": "${account.id}",
              "categoryId": "${expenseCategory.id}",
              "amount": -100.00
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/v1/transactions")
                .contentType(MediaType.APPLICATION_JSON).content(body).with(csrf())
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `create returns 400 when occurredAt malformed`() {
        val body = """
            {
              "accountId": "${account.id}",
              "categoryId": "${expenseCategory.id}",
              "amount": -100.00,
              "occurredAt": "2026-12-13"
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/v1/transactions")
                .contentType(MediaType.APPLICATION_JSON).content(body).with(csrf())
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `create returns 404 when account missing`() {
        every { transactionService.create(any(), testUserId) } throws
                NotFoundException("Account not found")

        val body = """
            {
              "accountId": "${UUID.randomUUID()}",
              "categoryId": "${expenseCategory.id}",
              "amount": -100.00,
              "occurredAt": "2026-12-13T10:00:00Z"
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/v1/transactions")
                .contentType(MediaType.APPLICATION_JSON).content(body).with(csrf())
        )
            .andExpect(status().isNotFound)
    }

    @Test
    fun `create returns 404 when category missing`() {
        every { transactionService.create(any(), testUserId) } throws
                NotFoundException("Category not found")

        val body = """
            {
              "accountId": "${account.id}",
              "categoryId": "${UUID.randomUUID()}",
              "amount": -100.00,
              "occurredAt": "2026-12-13T10:00:00Z"
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/v1/transactions")
                .contentType(MediaType.APPLICATION_JSON).content(body).with(csrf())
        )
            .andExpect(status().isNotFound)
    }

    // ---------- PATCH /api/v1/transactions/{id} ----------

    @Test
    fun `update returns 200 when only amount changes`() {
        every { transactionService.update(eq(transaction.id), any(), testUserId) } returns transaction

        mockMvc.perform(
            patch("/api/v1/transactions/{id}", transaction.id)
                .contentType(MediaType.APPLICATION_JSON).content("""{"amount": -150.00}""").with(csrf())
        )
            .andExpect(status().isOk)
    }

    @Test
    fun `update returns 200 when only accountId changes`() {
        every { transactionService.update(eq(transaction.id), any(), testUserId) } returns transaction

        mockMvc.perform(
            patch("/api/v1/transactions/{id}", transaction.id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"accountId": "${UUID.randomUUID()}"}""").with(csrf())
        )
            .andExpect(status().isOk)
    }

    @Test
    fun `update returns 200 when only categoryId changes`() {
        every { transactionService.update(eq(transaction.id), any(), testUserId) } returns transaction

        mockMvc.perform(
            patch("/api/v1/transactions/{id}", transaction.id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"categoryId": "${incomeCategory.id}"}""").with(csrf())
        )
            .andExpect(status().isOk)
    }

    @Test
    fun `update returns 200 with empty body`() {
        every { transactionService.update(eq(transaction.id), any(), testUserId) } returns transaction

        mockMvc.perform(
            patch("/api/v1/transactions/{id}", transaction.id)
                .contentType(MediaType.APPLICATION_JSON).content("{}").with(csrf())
        )
            .andExpect(status().isOk)
    }

    @Test
    fun `update returns 400 when description over 500 chars`() {
        val body = """{"description": "${"x".repeat(501)}"}"""

        mockMvc.perform(
            patch("/api/v1/transactions/{id}", transaction.id)
                .contentType(MediaType.APPLICATION_JSON).content(body).with(csrf())
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `update accepts description at 500 chars`() {
        every { transactionService.update(eq(transaction.id), any(), testUserId) } returns transaction

        val body = """{"description": "${"x".repeat(500)}"}"""

        mockMvc.perform(
            patch("/api/v1/transactions/{id}", transaction.id)
                .contentType(MediaType.APPLICATION_JSON).content(body).with(csrf())
        )
            .andExpect(status().isOk)
    }

    @Test
    fun `update returns 404 when transaction missing`() {
        every { transactionService.update(any(), any(), testUserId) } throws
                NotFoundException("Transaction not found")

        mockMvc.perform(
            patch("/api/v1/transactions/{id}", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON).content("""{"amount": -150.00}""").with(csrf())
        )
            .andExpect(status().isNotFound)
    }

    @Test
    fun `update returns 400 on malformed UUID`() {
        mockMvc.perform(
            patch("/api/v1/transactions/{id}", "not-a-uuid")
                .contentType(MediaType.APPLICATION_JSON).content("""{"amount": -150.00}""").with(csrf())
        )
            .andExpect(status().isBadRequest)
    }

    // ---------- DELETE /api/v1/transactions/{id} ----------

    @Test
    fun `delete returns 204`() {
        every { transactionService.delete(transaction.id, testUserId) } returns Unit

        mockMvc.perform(
            delete("/api/v1/transactions/{id}", transaction.id).with(csrf())
        )
            .andExpect(status().isNoContent)
            .andExpect(content().string(""))
    }

    @Test
    fun `delete returns 404 when missing`() {
        every { transactionService.delete(any(), testUserId) } throws
                NotFoundException("Transaction not found")

        mockMvc.perform(
            delete("/api/v1/transactions/{id}", UUID.randomUUID()).with(csrf())
        )
            .andExpect(status().isNotFound)
    }

    @Test
    fun `delete returns 400 on malformed UUID`() {
        mockMvc.perform(
            delete("/api/v1/transactions/{id}", "not-a-uuid").with(csrf())
        )
            .andExpect(status().isBadRequest)
    }
}