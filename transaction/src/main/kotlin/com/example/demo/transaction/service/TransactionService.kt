package com.example.demo.transaction.service

import com.example.demo.category.entity.CategoryType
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

        // 🔑 Sign is derived from category, NOT trusted from the client
        val signedAmount = normalizeAmount(req.amount, category.type)

        val transaction = transactionRepository.save(
            req.copy(amount = signedAmount).toEntity(account, category)
        )
        account.balance = account.balance.add(signedAmount)

        return transaction
    }

    @Transactional
    fun update(id: UUID, req: UpdateTransactionRequest, userId: UUID): TransactionEntity {
        val transaction = getById(id, userId)

        // 1. Resolve the final category (may or may not change)
        val finalCategory = if (
            req.categoryId != null && req.categoryId != transaction.category.id
        ) {
            categoryRepository.findByIdAvailable(req.categoryId, userId)
                ?: throw NotFoundException("Category not found: ${req.categoryId}")
        } else {
            transaction.category
        }

        // 2. Resolve the final signed amount
        //    - If amount provided: normalize against the final category
        //    - If only the category TYPE flipped (EXPENSE ↔ INCOME): flip the existing sign
        //    - Otherwise: keep the existing (already signed) amount
        val finalAmount = when {
            req.amount != null ->
                normalizeAmount(req.amount, finalCategory.type)

            finalCategory.type != transaction.category.type ->
                normalizeAmount(transaction.amount, finalCategory.type)

            else -> transaction.amount
        }

        // 3. Resolve the final account (may or may not change)
        val newAccount = if (
            req.accountId != null && req.accountId != transaction.account.id
        ) {
            accountRepository.findByIdAndUserId(req.accountId, userId)
                ?: throw NotFoundException("Account not found: ${req.accountId}")
        } else {
            transaction.account
        }

        // 4. Adjust balances
        val oldAccount = transaction.account
        if (oldAccount.id != newAccount.id) {
            // Move transaction: fully undo from old, fully apply to new
            oldAccount.balance = oldAccount.balance.subtract(transaction.amount)
            newAccount.balance = newAccount.balance.add(finalAmount)
            transaction.account = newAccount
        } else {
            // Same account: adjust by the delta only
            val delta = finalAmount.subtract(transaction.amount)
            if (delta.signum() != 0) {
                oldAccount.balance = oldAccount.balance.add(delta)
            }
        }

        // 5. Update remaining fields
        transaction.amount = finalAmount
        transaction.category = finalCategory
        req.occurredAt?.let { transaction.occurredAt = it }
        req.description?.let { transaction.description = it }

        return transactionRepository.save(transaction)
    }

    @Transactional
    fun delete(id: UUID, userId: UUID) {
        val transaction = getById(id, userId)

        // Rollback impact on account balance (amount is signed, so subtract reverses correctly)
        transaction.account.balance =
            transaction.account.balance.subtract(transaction.amount)

        transactionRepository.delete(transaction)
    }

    /**
     * The client always sends a positive [amount]. The sign is determined
     * by the category:
     *   - EXPENSE → negative (reduces balance)
     *   - INCOME  → positive (increases balance)
     *
     * This also corrects clients that send a wrong-signed amount.
     */
    private fun normalizeAmount(amount: BigDecimal, type: CategoryType): BigDecimal =
        when (type) {
            CategoryType.EXPENSE -> amount.abs().negate()
            CategoryType.INCOME -> amount.abs()
        }
}