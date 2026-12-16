package com.example.demo.account.controller.dto.account

import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class UpdateAccountRequest(
    @field:Size(max = 100)
    @field:Pattern(
        regexp = ".*\\S.*",
        message = "name must not be blank"
    )
    val name: String? = null,
)