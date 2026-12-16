package com.example.demo.account.service

import java.math.BigDecimal
import java.util.UUID

/**
 * Port: something that can record an opening-balance transaction for a
 * freshly created account. Implemented by the `transaction` module.
 *
 * `account` never imports `transaction` — inversion happens at Spring wiring.
 */
interface OpeningBalanceRecorder {
    /**
     * @param initialBalance signed — positive = income opening, negative = debt
     */
    fun record(accountId: UUID, userId: UUID, initialBalance: BigDecimal)
}