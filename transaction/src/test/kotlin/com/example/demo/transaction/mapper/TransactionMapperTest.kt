package com.example.demo.transaction.mapper

import com.example.demo.account.entity.AccountEntity
import com.example.demo.category.entity.CategoryEntity
import com.example.demo.category.entity.CategoryType
import com.example.demo.transaction.entity.TransactionEntity
import com.example.demo.user.entity.UserEntity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.util.*

class TransactionMapperTest {

    @Test
    fun `toResponse should map currency from account`() {
        // Arrange
        val user = UserEntity(id = UUID.randomUUID(), login = "test", passwordHash = "hash")
        val account = AccountEntity(id = UUID.randomUUID(), user = user, name = "Acc", currency = "EUR")
        val category = CategoryEntity(id = UUID.randomUUID(), user = user, name = "Cat", type = CategoryType.EXPENSE)

        val entity = TransactionEntity(
            id = UUID.randomUUID(),
            account = account,
            category = category,
            amount = BigDecimal("100.00"),
            occurredAt = Instant.now()
        )

        // Act
        val response = entity.toResponse()

        // Assert
        assertEquals("EUR", response.account.currency) // Проверяем, что валюта взялась из счета
        assertEquals(BigDecimal("100.00"), response.amount)
    }
}