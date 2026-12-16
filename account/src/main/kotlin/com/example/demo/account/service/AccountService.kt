package com.example.demo.account.service

import com.example.demo.account.controller.dto.account.CreateAccountRequest
import com.example.demo.account.controller.dto.account.UpdateAccountRequest
import com.example.demo.account.entity.AccountEntity
import com.example.demo.common.exception.NotFoundException
import com.example.demo.account.mapper.toEntity
import com.example.demo.account.repository.AccountRepository
import com.example.demo.user.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.util.*

@Service
class AccountService(
    private val accountRepository: AccountRepository,
    private val userRepository: UserRepository,
    private val openingBalanceRecorder: OpeningBalanceRecorder,
) {

    @Transactional
    fun create(userId: UUID, req: CreateAccountRequest): AccountEntity {
        val user = userRepository.findById(userId)
            .orElseThrow { NotFoundException("User $userId not found") }

        val account = accountRepository.saveAndFlush(
            req.copy(balance = BigDecimal.ZERO).toEntity(user)
        )

        val initial = req.balance ?: BigDecimal.ZERO
        if (initial.signum() != 0) {
            openingBalanceRecorder.record(account.id, userId, initial)

            return accountRepository.findByIdAndUserId(account.id, userId)
                ?: error("Account ${account.id} disappeared during creation")
        }

        return account
    }

    @Transactional(readOnly = true)
    fun list(userId: UUID): List<AccountEntity> =
        accountRepository.findAllByUserIdOrderByNameAsc(userId)

    @Transactional(readOnly = true)
    fun get(userId: UUID, id: UUID): AccountEntity =
        accountRepository.findByIdAndUserId(id, userId)
            ?: throw NotFoundException("Account $id not found")

    @Transactional
    fun update(userId: UUID, id: UUID, req: UpdateAccountRequest): AccountEntity {
        val account = accountRepository.findByIdAndUserId(id, userId)
            ?: throw NotFoundException("Account $id not found")

        req.name?.let { account.name = it }

        return accountRepository.save(account)
    }

    @Transactional
    fun delete(userId: UUID, id: UUID) {
        val account = accountRepository.findByIdAndUserId(id, userId)
            ?: throw NotFoundException("Account $id not found")
        accountRepository.delete(account)
    }
}