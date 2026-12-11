package com.example.demo.account.controller.dto.account

import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.math.BigDecimal

data class CreateAccountRequest(
    @field:NotBlank
    @field:Size(max = 100)
    val name: String,

    @field:NotBlank
    @field:Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be ISO 4217 (3 uppercase letters)")
    val currency: String,

    @field:DecimalMin(value = "0.00", message = "Initial balance cannot be negative")
    val balance: BigDecimal = BigDecimal.ZERO,
)