package com.example.demo.transaction.controller

import com.example.demo.transaction.service.TransactionService
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.util.*

@WebMvcTest(controllers = [TransactionController::class])
@AutoConfigureMockMvc(addFilters = false) // Отключаем Security для простоты
class TransactionControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var transactionService: TransactionService // Заглушка сервиса

    @Test
    fun `create transaction should return 400 Bad Request when amount is missing`() {
        val invalidJson = """{"accountId":"${UUID.randomUUID()}","categoryId":"${UUID.randomUUID()}","occurredAt":"2026-01-01T10:00:00Z"}"""

        mockMvc.perform(
            post("/api/v1/transactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson)
        ).andExpect(status().isBadRequest)
    }
}