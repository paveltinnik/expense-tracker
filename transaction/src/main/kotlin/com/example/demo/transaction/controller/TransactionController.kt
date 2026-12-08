package com.example.demo.transaction.controller

import com.example.demo.transaction.controller.dto.CreateTransactionRequest
import com.example.demo.transaction.controller.dto.TransactionResponse
import com.example.demo.transaction.controller.dto.UpdateTransactionRequest
import com.example.demo.transaction.mapper.toResponse
import com.example.demo.transaction.service.TransactionService
import com.example.demo.user.security.AppUserDetails
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*
import java.time.Instant
import java.util.*

@RestController
@RequestMapping("/api/v1/transactions")
@Tag(name = "Transactions", description = "Operations with user's financial transactions")
@SecurityRequirement(name = "basicAuth") // Applies security requirement to all methods
class TransactionController(private val transactionService: TransactionService) {

    @GetMapping
    @Operation(
        summary = "Get all transactions",
        description = "Returns all user's transactions. Can be optionally filtered by a date range."
    )
    @ApiResponse(responseCode = "200", description = "Successfully retrieved the list of transactions")
    fun findAll(
        @AuthenticationPrincipal principal: AppUserDetails,

        @Parameter(description = "Start date filter in ISO-8601 format (e.g., 2026-01-01T00:00:00Z)")
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) from: Instant?,

        @Parameter(description = "End date filter in ISO-8601 format (e.g., 2026-12-31T23:59:59Z)")
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) to: Instant?,
    ): List<TransactionResponse> {
        val transactions = if (from != null && to != null) {
            transactionService.findAllByPeriod(principal.userId, from, to)
        } else {
            transactionService.findAll(principal.userId)
        }
        return transactions.map { it.toResponse() }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get transaction by ID")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Successfully retrieved the transaction"),
            ApiResponse(responseCode = "404", description = "Transaction not found")
        ]
    )
    fun findById(
        @Parameter(description = "The UUID of the transaction")
        @PathVariable id: UUID,
        @AuthenticationPrincipal principal: AppUserDetails,
    ): TransactionResponse =
        transactionService.getById(id, principal.userId).toResponse()

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        summary = "Create a new transaction",
        description = "Creates a financial transaction. Automatically updates the associated account's balance."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "201", description = "Transaction successfully created"),
            ApiResponse(responseCode = "400", description = "Invalid request body"),
            ApiResponse(responseCode = "404", description = "Associated account or category not found")
        ]
    )
    fun create(
        @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Transaction details to create")
        @Valid @RequestBody req: CreateTransactionRequest,
        @AuthenticationPrincipal principal: AppUserDetails,
    ): TransactionResponse =
        transactionService.create(req, principal.userId).toResponse()

    @PatchMapping("/{id}")
    @Operation(
        summary = "Update an existing transaction",
        description = "Partially updates a transaction. Recalculates account balances if the amount or account is changed."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Transaction successfully updated"),
            ApiResponse(responseCode = "400", description = "Invalid request body"),
            ApiResponse(responseCode = "404", description = "Transaction, account, or category not found")
        ]
    )
    fun update(
        @Parameter(description = "The UUID of the transaction to update")
        @PathVariable id: UUID,
        @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Fields to update")
        @Valid @RequestBody req: UpdateTransactionRequest,
        @AuthenticationPrincipal principal: AppUserDetails,
    ): TransactionResponse =
        transactionService.update(id, req, principal.userId).toResponse()

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
        summary = "Delete a transaction",
        description = "Deletes a transaction and rolls back its impact on the account balance."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "204", description = "Transaction successfully deleted"),
            ApiResponse(responseCode = "404", description = "Transaction not found")
        ]
    )
    fun delete(
        @Parameter(description = "The UUID of the transaction to delete")
        @PathVariable id: UUID,
        @AuthenticationPrincipal principal: AppUserDetails,
    ) {
        transactionService.delete(id, principal.userId)
    }
}