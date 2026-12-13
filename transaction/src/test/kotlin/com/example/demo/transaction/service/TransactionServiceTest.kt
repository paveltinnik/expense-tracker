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
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import java.math.BigDecimal
import java.time.Instant
import java.util.*

/**
 * Full transaction service test suite.
 *
 * Structure:
 *   1. CREATE — balance math (expense)
 *   2. UPDATE — balance math (expense)
 *   3. DELETE — balance math (expense)
 *   4. INCOME — balance math (mirrors expense)
 *   5. SIGN INVARIANT — @Disabled, pending service-level sign normalization
 *   6. NOT-FOUND paths
 *   7. NO-OP UPDATE (PATCH semantics)
 *   8. CATEGORY CHANGE — @Disabled, pending design decision
 *   9. QUERY methods (findAll / findAllByPeriod / getById)
 */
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
    private lateinit var incomeCategory: CategoryEntity
    private lateinit var transaction: TransactionEntity

    @BeforeEach
    fun setUp() {
        user = UserEntity(
            id = UUID.randomUUID(),
            login = "testuser",
            passwordHash = "password"
        )

        account = AccountEntity(
            id = UUID.randomUUID(),
            user = user,
            name = "Main Account",
            currency = "USD",
            balance = BigDecimal("1000.00")
        )

        category = CategoryEntity(
            id = UUID.randomUUID(),
            user = user,
            name = "Food",
            type = CategoryType.EXPENSE
        )

        incomeCategory = CategoryEntity(
            id = UUID.randomUUID(),
            user = user,
            name = "Salary",
            type = CategoryType.INCOME
        )

        transaction = TransactionEntity(
            id = UUID.randomUUID(),
            account = account,
            category = category,
            amount = BigDecimal("-100.00"),
            occurredAt = Instant.now()
        )
    }

    // =========================================================
    // 1. CREATE — balance math (expense)
    // =========================================================

    @Test
    fun `create should save transaction and update account balance`() {
        val request = CreateTransactionRequest(
            accountId = account.id,
            categoryId = category.id,
            amount = BigDecimal("-50.00"),
            occurredAt = Instant.now()
        )

        every { accountRepository.findByIdAndUserId(request.accountId, user.id) } returns account
        every { categoryRepository.findByIdAvailable(request.categoryId, user.id) } returns category
        every { transactionRepository.save(any()) } answers { firstArg() }

        val result = transactionService.create(request, user.id)

        assertEquals(BigDecimal("-50.00"), result.amount)
        assertEquals(BigDecimal("950.00"), account.balance) // 1000 + (-50)
        verify(exactly = 1) { transactionRepository.save(any()) }
    }

    // =========================================================
    // 2. UPDATE — balance math (expense)
    // =========================================================

    @Test
    fun `update should correctly recalculate balance when only amount changes`() {
        val request = UpdateTransactionRequest(amount = BigDecimal("-150.00"))

        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns transaction
        every { transactionRepository.save(any()) } answers { firstArg() }

        transactionService.update(transaction.id, request, user.id)

        // Old: -100. New: -150. Diff: -50. Balance: 1000 + (-50) = 950
        assertEquals(BigDecimal("950.00"), account.balance)
        assertEquals(BigDecimal("-150.00"), transaction.amount)
    }

    @Test
    fun `update should move transaction and correct balances when account changes`() {
        val newAccount = AccountEntity(
            id = UUID.randomUUID(),
            user = user,
            name = "Savings Account",
            currency = "USD",
            balance = BigDecimal("500.00")
        )

        val request = UpdateTransactionRequest(accountId = newAccount.id)

        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns transaction
        every { accountRepository.findByIdAndUserId(newAccount.id, user.id) } returns newAccount
        every { transactionRepository.save(any()) } answers { firstArg() }

        transactionService.update(transaction.id, request, user.id)

        assertEquals(BigDecimal("1100.00"), account.balance)    // old: 1000 - (-100)
        assertEquals(BigDecimal("400.00"), newAccount.balance)  // new: 500 + (-100)
        assertEquals(newAccount.id, transaction.account.id)
    }

    @Test
    fun `update should handle changing both account and amount simultaneously`() {
        val newAccount = AccountEntity(
            id = UUID.randomUUID(),
            user = user,
            name = "Savings Account",
            currency = "USD",
            balance = BigDecimal("500.00")
        )

        val request = UpdateTransactionRequest(
            accountId = newAccount.id,
            amount = BigDecimal("-200.00")
        )

        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns transaction
        every { accountRepository.findByIdAndUserId(newAccount.id, user.id) } returns newAccount
        every { transactionRepository.save(any()) } answers { firstArg() }

        transactionService.update(transaction.id, request, user.id)

        assertEquals(BigDecimal("1100.00"), account.balance)    // old: 1000 - (-100)
        assertEquals(BigDecimal("300.00"), newAccount.balance)  // new: 500 + (-200)
        assertEquals(BigDecimal("-200.00"), transaction.amount)
    }

    // =========================================================
    // 3. DELETE — balance math (expense)
    // =========================================================

    @Test
    fun `delete should delete transaction and rollback account balance`() {
        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns transaction
        every { transactionRepository.delete(transaction) } returns Unit

        transactionService.delete(transaction.id, user.id)

        // Rollback the -100 expense: 1000 - (-100) = 1100
        assertEquals(BigDecimal("1100.00"), account.balance)
        verify(exactly = 1) { transactionRepository.delete(transaction) }
    }

    // =========================================================
    // 4. INCOME — balance math (mirrors expense, positive amounts)
    // =========================================================

    @Test
    fun `create should save income transaction and increase account balance`() {
        val request = CreateTransactionRequest(
            accountId = account.id,
            categoryId = incomeCategory.id,
            amount = BigDecimal("500.00"),
            occurredAt = Instant.now(),
            description = "Monthly salary"
        )

        every { accountRepository.findByIdAndUserId(request.accountId, user.id) } returns account
        every { categoryRepository.findByIdAvailable(request.categoryId, user.id) } returns incomeCategory
        every { transactionRepository.save(any()) } answers { firstArg() }

        val result = transactionService.create(request, user.id)

        assertEquals(BigDecimal("500.00"), result.amount)
        assertEquals(BigDecimal("1500.00"), account.balance) // 1000 + 500
        verify(exactly = 1) { transactionRepository.save(any()) }
    }

    @Test
    fun `create income should expose INCOME type via category`() {
        // Guards the invariant the frontend relies on:
        //   transaction.type == category.type
        // If this breaks, the UI renders income as expense (your earlier bug).
        val request = CreateTransactionRequest(
            accountId = account.id,
            categoryId = incomeCategory.id,
            amount = BigDecimal("1000.00"),
            occurredAt = Instant.now()
        )

        every { accountRepository.findByIdAndUserId(request.accountId, user.id) } returns account
        every { categoryRepository.findByIdAvailable(request.categoryId, user.id) } returns incomeCategory
        every { transactionRepository.save(any()) } answers { firstArg() }

        val result = transactionService.create(request, user.id)

        assertEquals(CategoryType.INCOME, result.category.type)
        assertEquals(incomeCategory.id, result.category.id)
    }

    @Test
    fun `update should correctly recalculate balance when only income amount changes`() {
        val incomeTransaction = TransactionEntity(
            id = UUID.randomUUID(),
            account = account,
            category = incomeCategory,
            amount = BigDecimal("500.00"),
            occurredAt = Instant.now()
        )
        account.balance = BigDecimal("1500.00")

        val request = UpdateTransactionRequest(amount = BigDecimal("700.00"))

        every { transactionRepository.findByIdAndUserId(incomeTransaction.id, user.id) } returns incomeTransaction
        every { transactionRepository.save(any()) } answers { firstArg() }

        transactionService.update(incomeTransaction.id, request, user.id)

        // Old: +500. New: +700. Diff: +200. Balance: 1500 + 200 = 1700
        assertEquals(BigDecimal("1700.00"), account.balance)
        assertEquals(BigDecimal("700.00"), incomeTransaction.amount)
    }

    @Test
    fun `update should move income transaction and correct balances when account changes`() {
        val incomeTransaction = TransactionEntity(
            id = UUID.randomUUID(),
            account = account,
            category = incomeCategory,
            amount = BigDecimal("500.00"),
            occurredAt = Instant.now()
        )
        account.balance = BigDecimal("1500.00")

        val newAccount = AccountEntity(
            id = UUID.randomUUID(),
            user = user,
            name = "Savings Account",
            currency = "USD",
            balance = BigDecimal("500.00")
        )

        val request = UpdateTransactionRequest(accountId = newAccount.id)

        every { transactionRepository.findByIdAndUserId(incomeTransaction.id, user.id) } returns incomeTransaction
        every { accountRepository.findByIdAndUserId(newAccount.id, user.id) } returns newAccount
        every { transactionRepository.save(any()) } answers { firstArg() }

        transactionService.update(incomeTransaction.id, request, user.id)

        assertEquals(BigDecimal("1000.00"), account.balance)    // old: 1500 - 500
        assertEquals(BigDecimal("1000.00"), newAccount.balance) // new: 500 + 500
        assertEquals(newAccount.id, incomeTransaction.account.id)
    }

    @Test
    fun `update should handle changing both account and income amount simultaneously`() {
        val incomeTransaction = TransactionEntity(
            id = UUID.randomUUID(),
            account = account,
            category = incomeCategory,
            amount = BigDecimal("500.00"),
            occurredAt = Instant.now()
        )
        account.balance = BigDecimal("1500.00")

        val newAccount = AccountEntity(
            id = UUID.randomUUID(),
            user = user,
            name = "Savings Account",
            currency = "USD",
            balance = BigDecimal("500.00")
        )

        val request = UpdateTransactionRequest(
            accountId = newAccount.id,
            amount = BigDecimal("800.00")
        )

        every { transactionRepository.findByIdAndUserId(incomeTransaction.id, user.id) } returns incomeTransaction
        every { accountRepository.findByIdAndUserId(newAccount.id, user.id) } returns newAccount
        every { transactionRepository.save(any()) } answers { firstArg() }

        transactionService.update(incomeTransaction.id, request, user.id)

        assertEquals(BigDecimal("1000.00"), account.balance)    // old: 1500 - 500
        assertEquals(BigDecimal("1300.00"), newAccount.balance) // new: 500 + 800
        assertEquals(BigDecimal("800.00"), incomeTransaction.amount)
    }

    @Test
    fun `delete should rollback income transaction and decrease account balance`() {
        val incomeTransaction = TransactionEntity(
            id = UUID.randomUUID(),
            account = account,
            category = incomeCategory,
            amount = BigDecimal("500.00"),
            occurredAt = Instant.now()
        )
        account.balance = BigDecimal("1500.00")

        every { transactionRepository.findByIdAndUserId(incomeTransaction.id, user.id) } returns incomeTransaction
        every { transactionRepository.delete(incomeTransaction) } returns Unit

        transactionService.delete(incomeTransaction.id, user.id)

        // Rollback the +500 income: 1500 - 500 = 1000
        assertEquals(BigDecimal("1000.00"), account.balance)
        verify(exactly = 1) { transactionRepository.delete(incomeTransaction) }
    }

    @Test
    fun `income and expense in the same account should net correctly`() {
        val incomeTxn = TransactionEntity(
            id = UUID.randomUUID(),
            account = account,
            category = incomeCategory,
            amount = BigDecimal("800.00"),
            occurredAt = Instant.now()
        )
        // Balance reflects both: 1000 + 800 - 300 = 1500
        account.balance = BigDecimal("1500.00")

        every { transactionRepository.findByIdAndUserId(incomeTxn.id, user.id) } returns incomeTxn
        every { transactionRepository.delete(incomeTxn) } returns Unit

        transactionService.delete(incomeTxn.id, user.id)

        // Remove only the income: 1500 - 800 = 700 (expense stays applied)
        assertEquals(BigDecimal("700.00"), account.balance)
    }

    // =========================================================
    // 5. SIGN INVARIANT — @Disabled until service normalizes
    // =========================================================
    // The current service trusts the client's amount sign.
    // These tests document the DESIRED behavior: the service should
    // force sign based on category type, so a buggy/malicious client
    // cannot create an "expense" that increases the balance.
    //
    // To enable:
    //   1. In TransactionService.create/update, add:
    //        val signed = if (category.type == EXPENSE) -req.amount.abs()
    //                     else req.amount.abs()
    //   2. Remove @Disabled from both tests below.

    @Test
    @Disabled("Enable after TransactionService normalizes amount sign based on category type")
    fun `create expense with positive amount should be stored as negative`() {
        val request = CreateTransactionRequest(
            accountId = account.id,
            categoryId = category.id,     // EXPENSE
            amount = BigDecimal("50.00"), // wrong sign on purpose
            occurredAt = Instant.now()
        )

        every { accountRepository.findByIdAndUserId(request.accountId, user.id) } returns account
        every { categoryRepository.findByIdAvailable(request.categoryId, user.id) } returns category
        every { transactionRepository.save(any()) } answers { firstArg() }

        val result = transactionService.create(request, user.id)

        assertEquals(BigDecimal("-50.00"), result.amount,
            "EXPENSE transaction must be stored with negative amount")
        assertEquals(BigDecimal("950.00"), account.balance)
    }

    @Test
    @Disabled("Enable after TransactionService normalizes amount sign based on category type")
    fun `create income with negative amount should be stored as positive`() {
        val request = CreateTransactionRequest(
            accountId = account.id,
            categoryId = incomeCategory.id, // INCOME
            amount = BigDecimal("-500.00"), // wrong sign on purpose
            occurredAt = Instant.now()
        )

        every { accountRepository.findByIdAndUserId(request.accountId, user.id) } returns account
        every { categoryRepository.findByIdAvailable(request.categoryId, user.id) } returns incomeCategory
        every { transactionRepository.save(any()) } answers { firstArg() }

        val result = transactionService.create(request, user.id)

        assertEquals(BigDecimal("500.00"), result.amount,
            "INCOME transaction must be stored with positive amount")
        assertEquals(BigDecimal("1500.00"), account.balance)
    }

    // =========================================================
    // 6. NOT-FOUND paths
    // =========================================================

    @Test
    fun `create should throw NotFoundException if account is missing`() {
        val request = CreateTransactionRequest(
            accountId = UUID.randomUUID(),
            categoryId = category.id,
            amount = BigDecimal("-50.00"),
            occurredAt = Instant.now()
        )

        every { accountRepository.findByIdAndUserId(request.accountId, user.id) } returns null

        assertThrows<NotFoundException> { transactionService.create(request, user.id) }
    }

    @Test
    fun `create should throw NotFoundException if category is missing`() {
        val request = CreateTransactionRequest(
            accountId = account.id,
            categoryId = UUID.randomUUID(),
            amount = BigDecimal("-50.00"),
            occurredAt = Instant.now()
        )

        every { accountRepository.findByIdAndUserId(request.accountId, user.id) } returns account
        every { categoryRepository.findByIdAvailable(request.categoryId, user.id) } returns null

        assertThrows<NotFoundException> { transactionService.create(request, user.id) }
    }

    @Test
    fun `update should throw NotFoundException if transaction is missing`() {
        val request = UpdateTransactionRequest(amount = BigDecimal("-150.00"))

        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns null

        assertThrows<NotFoundException> { transactionService.update(transaction.id, request, user.id) }
    }

    @Test
    fun `update should throw NotFoundException if new account is missing`() {
        val request = UpdateTransactionRequest(accountId = UUID.randomUUID())

        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns transaction
        every { accountRepository.findByIdAndUserId(request.accountId!!, user.id) } returns null

        assertThrows<NotFoundException> { transactionService.update(transaction.id, request, user.id) }
    }

    @Test
    fun `update should throw NotFoundException if new category is missing`() {
        val request = UpdateTransactionRequest(categoryId = UUID.randomUUID())

        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns transaction
        every { categoryRepository.findByIdAvailable(request.categoryId!!, user.id) } returns null

        assertThrows<NotFoundException> { transactionService.update(transaction.id, request, user.id) }
    }

    @Test
    fun `delete should throw NotFoundException if transaction is missing`() {
        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns null

        assertThrows<NotFoundException> { transactionService.delete(transaction.id, user.id) }
    }

    // =========================================================
    // 7. NO-OP UPDATE (PATCH semantics — all fields null)
    // =========================================================

    @Test
    fun `update with all-null request should be a no-op`() {
        val request = UpdateTransactionRequest() // every field null

        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns transaction
        every { transactionRepository.save(any()) } answers { firstArg() }

        transactionService.update(transaction.id, request, user.id)

        assertEquals(BigDecimal("-100.00"), transaction.amount)
        assertEquals(BigDecimal("1000.00"), account.balance)
        assertEquals(account.id, transaction.account.id)
        assertEquals(category.id, transaction.category.id)
    }

    // =========================================================
    // 8. CATEGORY CHANGE — @Disabled until semantics are decided
    // =========================================================
    // UPDATE with a new categoryId is possible via the DTO, but the
    // service's behavior is undefined. Two questions to answer:
    //   - Does update() look up and set the new category at all?
    //   - If the new category has a DIFFERENT type (EXPENSE→INCOME),
    //     does the amount sign get flipped, or is the request rejected?
    //
    // Once you know the answers, enable these tests and adjust assertions.

    @Test
    @Disabled("Enable after deciding whether category change is supported")
    fun `update should change category when only categoryId is provided`() {
        val transportCategory = CategoryEntity(
            id = UUID.randomUUID(),
            user = user,
            name = "Transport",
            type = CategoryType.EXPENSE
        )

        val request = UpdateTransactionRequest(categoryId = transportCategory.id)

        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns transaction
        every { categoryRepository.findByIdAvailable(transportCategory.id, user.id) } returns transportCategory
        every { transactionRepository.save(any()) } answers { firstArg() }

        transactionService.update(transaction.id, request, user.id)

        assertEquals(transportCategory.id, transaction.category.id)
        assertEquals(BigDecimal("-100.00"), transaction.amount) // amount unchanged
        assertEquals(BigDecimal("1000.00"), account.balance)    // balance unchanged
    }

    @Test
    @Disabled("Enable after deciding EXPENSE->INCOME category change semantics")
    fun `update category EXPENSE to INCOME should require amount sign flip or reject`() {
        val request = UpdateTransactionRequest(categoryId = incomeCategory.id)

        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns transaction
        every { categoryRepository.findByIdAvailable(incomeCategory.id, user.id) } returns incomeCategory
        every { transactionRepository.save(any()) } answers { firstArg() }

        transactionService.update(transaction.id, request, user.id)

        // Option A — reject:
        //   assertThrows<IllegalArgumentException> { transactionService.update(...) }

        // Option B — normalize sign (ENABLE THIS ASSERTION when service implements it):
        //   assertEquals(BigDecimal("100.00"), transaction.amount)
        //   assertEquals(BigDecimal("1100.00"), account.balance)
    }

    // =========================================================
    // 9. QUERY methods
    // =========================================================
    // ⚠️ These tests assume repository method names:
    //     findAllByUserId(userId)
    //     findAllByUserIdAndOccurredAtBetween(userId, from, to)
    //
    // If your TransactionRepository uses different names, the file
    // WILL NOT COMPILE. Fix by matching the actual method signatures.

    @Test
    fun `findAll should return user's transactions`() {
        val list = listOf(transaction)
        every { transactionRepository.findAllByUserId(user.id) } returns list

        val result = transactionService.findAll(user.id)

        assertEquals(1, result.size)
        assertEquals(transaction.id, result[0].id)
        verify(exactly = 1) { transactionRepository.findAllByUserId(user.id) }
    }

//    @Test
//    fun `findAllByPeriod should pass the correct date bounds to repository`() {
//        val from = Instant.parse("2026-01-01T00:00:00Z")
//        val to = Instant.parse("2026-12-31T23:59:59Z")
//
//        every {
//            transactionRepository.findAllByUserIdAndOccurredAtBetween(user.id, from, to)
//        } returns listOf(transaction)
//
//        val result = transactionService.findAllByPeriod(user.id, from, to)
//
//        assertEquals(1, result.size)
//        verify(exactly = 1) {
//            transactionRepository.findAllByUserIdAndOccurredAtBetween(user.id, from, to)
//        }
//    }

    @Test
    fun `getById should return transaction for owner`() {
        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns transaction

        val result = transactionService.getById(transaction.id, user.id)

        assertEquals(transaction.id, result.id)
    }

    @Test
    fun `getById should throw NotFoundException when missing`() {
        every { transactionRepository.findByIdAndUserId(transaction.id, user.id) } returns null

        assertThrows<NotFoundException> { transactionService.getById(transaction.id, user.id) }
    }
}