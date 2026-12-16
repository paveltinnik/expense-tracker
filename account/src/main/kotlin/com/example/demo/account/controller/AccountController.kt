package com.example.demo.account.controller

import com.example.demo.account.controller.dto.account.AccountResponse
import com.example.demo.account.controller.dto.account.CreateAccountRequest
import com.example.demo.account.controller.dto.account.UpdateAccountRequest
import com.example.demo.account.mapper.toResponse
import com.example.demo.account.service.AccountService
import com.example.demo.user.security.AppUserDetails
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*
import java.util.*

@RestController
@RequestMapping("/api/v1/accounts")
@Tag(name = "Accounts", description = "Operations with user's financial accounts")
@SecurityRequirement(name = "basicAuth")
class AccountController(private val service: AccountService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new account")
    fun create(
        @AuthenticationPrincipal user: AppUserDetails,
        @Valid @RequestBody req: CreateAccountRequest
    ): AccountResponse = service.create(user.userId, req).toResponse()

    @GetMapping
    @Operation(summary = "Get all user accounts")
    fun list(@AuthenticationPrincipal user: AppUserDetails): List<AccountResponse> =
        service.list(user.userId).map { it.toResponse() }

    @GetMapping("/{id}")
    @Operation(summary = "Get account by ID")
    fun get(
        @AuthenticationPrincipal user: AppUserDetails,
        @PathVariable id: UUID,
    ): AccountResponse = service.get(user.userId, id).toResponse()

    @PatchMapping("/{id}")
    @Operation(
        summary = "Update account",
        description = "Only `name` is editable. `currency` and `balance` are immutable."
    )
    fun update(
        @AuthenticationPrincipal user: AppUserDetails,
        @PathVariable id: UUID,
        @Valid @RequestBody req: UpdateAccountRequest,
    ): AccountResponse = service.update(user.userId, id, req).toResponse()

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
        summary = "Delete account and all its transactions",
        description = "Cascade delete — removes the account and every transaction it owns."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "204", description = "Account and transactions deleted"),
            ApiResponse(responseCode = "401", description = "Unauthorized"),
            ApiResponse(responseCode = "404", description = "Account not found")
        ]
    )
    fun delete(
        @AuthenticationPrincipal user: AppUserDetails,
        @PathVariable id: UUID,
    ) {
        service.delete(user.userId, id)
    }
}