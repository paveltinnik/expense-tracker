package com.example.demo.user.controller

import com.example.demo.user.controller.dto.RegisterUserRequest
import com.example.demo.user.controller.dto.UserResponse
import com.example.demo.user.mapper.toResponse
import com.example.demo.user.security.AppUserDetails
import com.example.demo.user.service.UserService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "User registration and profile retrieval endpoints")
class AuthController(private val userService: UserService) {

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        summary = "Register a new user",
        description = "Creates a new user and automatically assigns 15 default categories (income/expense)"
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "201", description = "User successfully created"),
            ApiResponse(responseCode = "400", description = "Invalid request format or password is too short"),
            ApiResponse(responseCode = "409", description = "User with this login already exists")
        ]
    )
    fun register(@Valid @RequestBody req: RegisterUserRequest): UserResponse =
        userService.register(req).toResponse()

    @GetMapping("/me")
    @Operation(
        summary = "Get current user profile",
        description = "Returns user profile data based on the provided Basic Auth headers"
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Profile successfully retrieved"),
            ApiResponse(responseCode = "401", description = "Unauthorized (invalid login or password)")
        ]
    )
    @SecurityRequirement(name = "basicAuth")
    fun me(@AuthenticationPrincipal principal: AppUserDetails): UserResponse =
        userService.getById(principal.userId).toResponse()
}