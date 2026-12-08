package com.example.demo

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.client.RestTestClient
import java.time.Instant
import java.util.*

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("test")
class ExpenseTrackerE2ETest {

    @LocalServerPort
    private var port: Int = 0

    @Test
    fun `full user journey - register, create account, add transaction`() {
        val client = RestTestClient.bindToServer()
            .baseUrl("http://localhost:$port")
            .build()

        val user = "user_${UUID.randomUUID()}"
        val password = "password"
        val uniqueCategoryName = "category_${UUID.randomUUID()}"

        // 1. Register
        val registerReq = mapOf("login" to user, "password" to password)
        client.post()
            .uri("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .body(registerReq)
            .exchange()
            .expectStatus().isCreated

        // 2. Create account
        val accountReq = mapOf("name" to "My Wallet", "currency" to "USD", "balance" to 1000)
        val accountId = client.post()
            .uri("/api/v1/accounts")
            .headers { it.setBasicAuth(user, password) }
            .contentType(MediaType.APPLICATION_JSON)
            .body(accountReq)
            .exchange()
            .expectStatus().isCreated
            .expectBody(Map::class.java)
            .returnResult()
            .responseBody!!["id"] as String

        // 3. Create category (for income)
        val incomeCategoryReq = mapOf("name" to uniqueCategoryName, "type" to "INCOME")
        val incomeCategoryId = client.post()
            .uri("/api/v1/categories")
            .headers { it.setBasicAuth(user, password) }
            .contentType(MediaType.APPLICATION_JSON)
            .body(incomeCategoryReq)
            .exchange()
            .expectStatus().isCreated
            .expectBody(Map::class.java)
            .returnResult()
            .responseBody!!["id"] as String

        // 4. Add +1000 Income Transaction
        val incomeTxReq = mapOf(
            "accountId" to accountId,
            "categoryId" to incomeCategoryId,
            "amount" to 1000.00, // Пополняем на 1000
            "occurredAt" to Instant.now().toString()
        )
        client.post()
            .uri("/api/v1/transactions")
            .headers { it.setBasicAuth(user, password) }
            .contentType(MediaType.APPLICATION_JSON)
            .body(incomeTxReq)
            .exchange()
            .expectStatus().isCreated

        // 5. Create category (for expense)
        val expenseCategoryReq = mapOf("name" to "Food_${UUID.randomUUID()}", "type" to "EXPENSE")
        val expenseCategoryId = client.post()
            .uri("/api/v1/categories")
            .headers { it.setBasicAuth(user, password) }
            .contentType(MediaType.APPLICATION_JSON)
            .body(expenseCategoryReq)
            .exchange()
            .expectStatus().isCreated
            .expectBody(Map::class.java)
            .returnResult()
            .responseBody!!["id"] as String

        // 6. Add -100 Expense Transaction
        val expenseTxReq = mapOf(
            "accountId" to accountId,
            "categoryId" to expenseCategoryId,
            "amount" to -100.00, // Тратим 100
            "occurredAt" to Instant.now().toString()
        )
        client.post()
            .uri("/api/v1/transactions")
            .headers { it.setBasicAuth(user, password) }
            .contentType(MediaType.APPLICATION_JSON)
            .body(expenseTxReq)
            .exchange()
            .expectStatus().isCreated

        // 7. Verify balance (Теперь он должен быть 900)
        val updatedAccount = client.get()
            .uri("/api/v1/accounts/$accountId")
            .headers { it.setBasicAuth(user, password) }
            .exchange()
            .expectStatus().isOk
            .expectBody(Map::class.java)
            .returnResult()
            .responseBody!!

        val balance = (updatedAccount["balance"] as Number).toDouble()
        assertEquals(900.0, balance, 0.001)
    }
}