package com.example.demo.transaction.service

import com.example.demo.transaction.controller.dto.CreateTransactionRequest
import com.example.demo.transaction.controller.dto.UpdateTransactionRequest
import com.example.demo.transaction.entity.TransactionEntity
import com.example.demo.common.exception.NotFoundException
import com.example.demo.transaction.mapper.toEntity
import com.example.demo.account.repository.AccountRepository
import com.example.demo.category.repository.CategoryRepository
import com.example.demo.transaction.repository.TransactionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.*

@Service
class TransactionService(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
) {

    fun findAll(userId: UUID): List<TransactionEntity> =
        transactionRepository.findAllByUserId(userId)

    fun findAllByPeriod(userId: UUID, from: Instant, to: Instant): List<TransactionEntity> =
        transactionRepository.findAllByUserIdAndPeriod(userId, from, to)

    fun getById(id: UUID, userId: UUID): TransactionEntity =
        transactionRepository.findByIdAndUserId(id, userId)
            ?: throw NotFoundException("Transaction not found: $id")

    @Transactional
    fun create(req: CreateTransactionRequest, userId: UUID): TransactionEntity {
        val account = accountRepository.findByIdAndUserId(req.accountId, userId)
            ?: throw NotFoundException("Account not found: ${req.accountId}")

        val category = categoryRepository.findByIdAvailable(req.categoryId, userId)
            ?: throw NotFoundException("Category not found: ${req.categoryId}")

        val transaction = transactionRepository.save(req.toEntity(account, category))

        account.balance = account.balance.add(req.amount)

        return transaction
    }

    @Transactional
    fun update(id: UUID, req: UpdateTransactionRequest, userId: UUID): TransactionEntity {
        val transaction = getById(id, userId)

        // 1. Handle account change (adjusts balances of old and new accounts)
        val accountChanged = handleAccountChange(transaction, req, userId)

        // 2. Handle category change
        handleCategoryChange(transaction, req, userId)

        // 3. Handle amount change
        if (!accountChanged) {
            // If account didn't change, handleAmountChange adjusts the balance and sets the new amount
            handleAmountChange(transaction, req.amount)
        } else {
            // If account DID change, the balances are already adjusted inside handleAccountChange.
            // We just need to update the transaction's amount field if a new one is provided.
            req.amount?.let { transaction.amount = it }
        }

        // 4. Update remaining fields
        req.occurredAt?.let { transaction.occurredAt = it }
        req.description?.let { transaction.description = it }

        return transactionRepository.save(transaction)
    }

    @Transactional
    fun delete(id: UUID, userId: UUID) {
        val transaction = getById(id, userId)

        // Rollback impact on account balance
        transaction.account.balance = transaction.account.balance.subtract(transaction.amount)

        transactionRepository.delete(transaction)
    }

    private fun handleAccountChange(
        transaction: TransactionEntity,
        req: UpdateTransactionRequest,
        userId: UUID
    ): Boolean {
        val newAccountId = req.accountId
        // If account is not provided or remained the same — do nothing
        if (newAccountId == null || newAccountId == transaction.account.id) return false

        val oldAccount = transaction.account
        val targetAccount = accountRepository.findByIdAndUserId(newAccountId, userId)
            ?: throw NotFoundException("Account not found: $newAccountId")

        // Rollback impact on old account
        oldAccount.balance = oldAccount.balance.subtract(transaction.amount)
        // Apply to new account (use new amount if provided, otherwise the old one)
        targetAccount.balance = targetAccount.balance.add(req.amount ?: transaction.amount)

        transaction.account = targetAccount
        return true
    }

    private fun handleCategoryChange(
        transaction: TransactionEntity,
        req: UpdateTransactionRequest,
        userId: UUID
    ) {
        val newCategoryId = req.categoryId
        // If category is not provided or remained the same — do nothing
        if (newCategoryId == null || newCategoryId == transaction.category.id) return

        val newCategory = categoryRepository.findByIdAvailable(newCategoryId, userId)
            ?: throw NotFoundException("Category not found: $newCategoryId")

        transaction.category = newCategory
    }

    private fun handleAmountChange(transaction: TransactionEntity, newAmount: BigDecimal?) {
        // If amount is not provided or remained the same — do nothing
        if (newAmount == null || newAmount == transaction.amount) return

        // Calculate the difference and apply it to the balance
        val diff = newAmount.subtract(transaction.amount)
        transaction.account.balance = transaction.account.balance.add(diff)

        transaction.amount = newAmount
    }
}