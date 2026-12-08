package com.example.demo.transaction.service

import com.example.demo.account.entity.AccountEntity
import com.example.demo.category.entity.CategoryEntity
import com.example.demo.category.entity.CategoryType
import com.example.demo.common.exception.NotFoundException
import com.example.demo.transaction.controller.dto.CreateTransactionRequest
import com.example.demo.transaction.controller.dto.UpdateTransactionRequest
import com.example.demo.transaction.entity.TransactionEntity
import com.example.demo.account.repository.AccountRepository
import com.example.demo.category.repository.CategoryRepository
import com.example.demo.transaction.repository.TransactionRepository
import com.example.demo.user.entity.UserEntity
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import java.math.BigDecimal
import java.time.Instant
import java.util.*

@ExtendWith(MockKExtension::class)
class TransactionServiceTest {

    @MockK
    private lateinit var transactionRepository: TransactionRepository

    @MockK
    private lateinit var accountRepository: AccountRepository

    @MockK
    private lateinit var categoryRepository: CategoryRepository

    @InjectMockKs
    private lateinit var transactionService: TransactionService

    private lateinit var user: UserEntity
    private lateinit var account: AccountEntity
    private lateinit var category: CategoryEntity
    private lateinit var transaction: TransactionEntity

    @BeforeEach
    fun setUp() {
        // Initialize real entities for testing business logic
        user = UserEntity(id = UUID.randomUUID(), login = "testuser", passwordHash = "password")

        account = AccountEntity(
            id = UUID.randomUUID(),
            user = user,
            name = "Main Account",
            currency = "USD",
            balance = BigDecimal("1000.00") // Starting balance
        )

        category = CategoryEntity(
            id = UUID.randomUUID(),
            user = user,
            name = "Food",
            type = CategoryType.EXPENSE
        )

        transaction = TransactionEntity(
            id = UUID.randomUUID(),
            account = account,
            category = category,
            amount = BigDecimal("-100.00"), // Expense of 100
            occurredAt = Instant.now()
        )
    }

    @Test
    fun `create should save transaction and update account balance`() {
        // Arrange
        val request = CreateTransactionRequest(
            accountId = account.id,
            categoryId = category.id,
            amount = BigDecimal("-50.00"),
            occurredAt = Instant.now()
        )

        every { accountRepository.findByIdAndUserId(request.accountId, user.id) } returns account
        every { categoryRepository.findByIdAvailable(request.categoryId, user.id) } returns category
        every { transactionRepository.save(any()) } answers { firstArg() }

        // Act
        val result = transactionService.create(request, user.id)

        // Assert
        assertEquals(BigDecimal("-50.00"), result.amount)
        // 1000.00 + (-50.00) = 950.00
        assertEquals(BigDecimal("950.00"), account.balance)
        verify(exactly = 1) { transactionRepository.save(any()) }
    }

    @Test
    fun `create should throw NotFoundException if account is missing`() {
        // Arrange
        val request = CreateTransactionRequest(
            accountId = UUID.randomUUID(),
            categoryId = category.id,
            amount = BigDecimal("-50.00"),
            occurredAt = Instant.now()
        )

        every { accountRepository.findByIdAndUserId(request.accountId, user.id) } returns null

        // Act & Assert
        assertThrows<NotFoundException> {
            transactionService.create(request, user.id)
        }
    }

    @Test
    fun `update should correctly recalculate balance when only amount changes`() {
        // Arrange
        val request = UpdateTransactionRequest(amount = BigDecimal("-150.00")) // Was -100, now -150

        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns transaction
        every { transactionRepository.save(any()) } answers { firstArg() }

        // Act
        transactionService.update(transaction.id, request, user.id)

        // Assert
        // Old amount: -100. New amount: -150. Diff: -50.
        // Balance: 1000.00 + (-50.00) = 950.00
        assertEquals(BigDecimal("950.00"), account.balance)
        assertEquals(BigDecimal("-150.00"), transaction.amount)
    }

    @Test
    fun `update should move transaction and correct balances when account changes`() {
        // Arrange
        val newAccount = AccountEntity(
            id = UUID.randomUUID(),
            user = user,
            name = "Savings Account",
            currency = "USD",
            balance = BigDecimal("500.00")
        )

        // Change account, keep amount (-100)
        val request = UpdateTransactionRequest(accountId = newAccount.id)

        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns transaction
        every { accountRepository.findByIdAndUserId(newAccount.id, user.id) } returns newAccount
        every { transactionRepository.save(any()) } answers { firstArg() }

        // Act
        transactionService.update(transaction.id, request, user.id)

        // Assert
        // Old account should get its 100 back: 1000.00 - (-100.00) = 1100.00
        assertEquals(BigDecimal("1100.00"), account.balance)

        // New account should subtract 100: 500.00 + (-100.00) = 400.00
        assertEquals(BigDecimal("400.00"), newAccount.balance)
        assertEquals(newAccount.id, transaction.account.id)
    }

    @Test
    fun `update should handle changing both account and amount simultaneously`() {
        // Arrange
        val newAccount = AccountEntity(
            id = UUID.randomUUID(),
            user = user,
            name = "Savings Account",
            currency = "USD",
            balance = BigDecimal("500.00")
        )

        val request = UpdateTransactionRequest(
            accountId = newAccount.id,
            amount = BigDecimal("-200.00") // Was -100, now -200
        )

        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns transaction
        every { accountRepository.findByIdAndUserId(newAccount.id, user.id) } returns newAccount
        every { transactionRepository.save(any()) } answers { firstArg() }

        // Act
        transactionService.update(transaction.id, request, user.id)

        // Assert
        // Old account gets the original 100 back: 1000.00 - (-100.00) = 1100.00
        assertEquals(BigDecimal("1100.00"), account.balance)

        // New account gets the NEW amount: 500.00 + (-200.00) = 300.00
        assertEquals(BigDecimal("300.00"), newAccount.balance)
        assertEquals(BigDecimal("-200.00"), transaction.amount)
    }

    @Test
    fun `delete should delete transaction and rollback account balance`() {
        // Arrange
        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns transaction
        every { transactionRepository.delete(transaction) } returns Unit

        // Act
        transactionService.delete(transaction.id, user.id)

        // Assert
        // Rollback the -100 expense: 1000.00 - (-100.00) = 1100.00
        assertEquals(BigDecimal("1100.00"), account.balance)
        verify(exactly = 1) { transactionRepository.delete(transaction) }
    }
}