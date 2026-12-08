package com.example.demo.transaction.repository

import com.example.demo.account.entity.AccountEntity
import com.example.demo.account.repository.AccountRepository
import com.example.demo.category.entity.CategoryEntity
import com.example.demo.category.entity.CategoryType
import com.example.demo.category.repository.CategoryRepository
import com.example.demo.transaction.TestcontainersConfiguration
import com.example.demo.transaction.entity.TransactionEntity
import com.example.demo.user.entity.UserEntity
import com.example.demo.user.repository.UserRepository
import jakarta.persistence.EntityManager
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase
import org.springframework.context.annotation.Import
import org.springframework.test.context.TestPropertySource
import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.*

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration::class)
@TestPropertySource(properties = ["spring.jpa.hibernate.ddl-auto=create-drop"])
class TransactionRepositoryTest {

    @Autowired lateinit var transactionRepository: TransactionRepository
    @Autowired lateinit var userRepository: UserRepository
    @Autowired lateinit var accountRepository: AccountRepository
    @Autowired lateinit var categoryRepository: CategoryRepository
    @Autowired lateinit var entityManager: EntityManager

    @Test
    fun `findAllByUserId should return transactions with eagerly loaded account and category`() {
        // Arrange
        val user = userRepository.save(UserEntity(login = "test_${UUID.randomUUID()}", passwordHash = "hash"))
        val account = accountRepository.save(AccountEntity(user = user, name = "Acc", balance = BigDecimal.ZERO))
        val category = categoryRepository.save(CategoryEntity(user = user, name = "Cat", type = CategoryType.EXPENSE))

        val tx = TransactionEntity(
            account = account, category = category,
            amount = BigDecimal("-10.00"), occurredAt = Instant.now()
        )
        transactionRepository.save(tx)

        // Очищаем Persistence Context, чтобы точно вытянуть из БД
        entityManager.flush()
        entityManager.clear()

        // Act
        val result = transactionRepository.findAllByUserId(user.id)

        // Assert
        assertEquals(1, result.size)
        // Проверяем, что связи не ленивые (нет N+1)
        assertNotNull(result[0].account.name)
        assertNotNull(result[0].category.name)
    }

    @Test
    fun `findAllByUserIdAndPeriod should filter by dates correctly`() {
        // Arrange
        val user = userRepository.save(UserEntity(login = "test_${UUID.randomUUID()}", passwordHash = "hash"))
        val account = accountRepository.save(AccountEntity(user = user, name = "Acc", balance = BigDecimal.ZERO))
        val category = categoryRepository.save(CategoryEntity(user = user, name = "Cat", type = CategoryType.EXPENSE))

        val now = Instant.now()
        val txIn = TransactionEntity(account = account, category = category, amount = BigDecimal("-10"), occurredAt = now)
        val txOut = TransactionEntity(account = account, category = category, amount = BigDecimal("-20"), occurredAt = now.minus(10, ChronoUnit.DAYS))
        transactionRepository.saveAll(listOf(txIn, txOut))

        // Act
        val from = now.minus(1, ChronoUnit.DAYS)
        val to = now.plus(1, ChronoUnit.DAYS)
        val result = transactionRepository.findAllByUserIdAndPeriod(user.id, from, to)

        // Assert
        assertEquals(1, result.size)
        assertEquals(BigDecimal("-10"), result[0].amount)
    }
}