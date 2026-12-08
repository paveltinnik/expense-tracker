package com.example.demo.account.controller

import com.example.demo.account.controller.dto.account.AccountResponse
import com.example.demo.account.controller.dto.account.CreateAccountRequest
import com.example.demo.account.mapper.toResponse
import com.example.demo.account.service.AccountService
import com.example.demo.user.security.AppUserDetails
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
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
@SecurityRequirement(name = "basicAuth") // Requires Basic Auth for all endpoints in this class
class AccountController(private val service: AccountService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        summary = "Create a new account",
        description = "Creates a financial account (e.g., wallet, bank account) for the current user"
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "201", description = "Account successfully created"),
            ApiResponse(responseCode = "400", description = "Invalid request data"),
            ApiResponse(responseCode = "401", description = "Unauthorized")
        ]
    )
    fun create(
        @AuthenticationPrincipal user: AppUserDetails,
        @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Account details to create")
        @Valid @RequestBody req: CreateAccountRequest
    ): AccountResponse = service.create(user.userId, req).toResponse()

    @GetMapping
    @Operation(
        summary = "Get all user accounts",
        description = "Returns a list of all financial accounts belonging to the current user"
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Successfully retrieved the list of accounts"),
            ApiResponse(responseCode = "401", description = "Unauthorized")
        ]
    )
    fun list(@AuthenticationPrincipal user: AppUserDetails): List<AccountResponse> =
        service.list(user.userId).map { it.toResponse() }

    @GetMapping("/{id}")
    @Operation(
        summary = "Get account by ID",
        description = "Returns details of a specific account if it belongs to the current user"
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Successfully retrieved the account"),
            ApiResponse(responseCode = "401", description = "Unauthorized"),
            ApiResponse(responseCode = "404", description = "Account not found")
        ]
    )
    fun get(
        @AuthenticationPrincipal user: AppUserDetails,
        @Parameter(description = "The UUID of the account")
        @PathVariable id: UUID
    ): AccountResponse = service.get(user.userId, id).toResponse()
}