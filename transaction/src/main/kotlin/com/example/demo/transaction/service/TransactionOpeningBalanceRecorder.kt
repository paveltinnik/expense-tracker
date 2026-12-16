package com.example.demo.transaction.service

import com.example.demo.account.service.OpeningBalanceRecorder
import com.example.demo.category.entity.CategoryPurpose
import com.example.demo.category.entity.CategoryType
import com.example.demo.category.repository.CategoryRepository
import com.example.demo.transaction.controller.dto.CreateTransactionRequest
import org.springframework.stereotype.Component
import java.math.BigDecimal
import java.time.Instant
import java.util.*

@Component
class TransactionOpeningBalanceRecorder(
    private val transactionService: TransactionService,
    private val categoryRepository: CategoryRepository,
) : OpeningBalanceRecorder {

    override fun record(accountId: UUID, userId: UUID, initialBalance: BigDecimal) {
        if (initialBalance.signum() == 0) return

        val type = if (initialBalance.signum() > 0) CategoryType.INCOME else CategoryType.EXPENSE
        val category = categoryRepository
            .findSystemByPurposeAndType(CategoryPurpose.OPENING_BALANCE, type)
            ?: error("Missing system category: purpose=OPENING_BALANCE, type=$type — check migrations")

        transactionService.create(
            CreateTransactionRequest(
                accountId = accountId,
                categoryId = category.id,
                amount = initialBalance.abs(),
                occurredAt = Instant.now(),
                description = "Opening balance",
            ),
            userId,
        )
    }
}