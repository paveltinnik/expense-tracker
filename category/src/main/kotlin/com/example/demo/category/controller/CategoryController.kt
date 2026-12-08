package com.example.demo.category.controller

import com.example.demo.category.controller.dto.category.CategoryResponse
import com.example.demo.category.controller.dto.category.CreateCategoryRequest
import com.example.demo.category.mapper.toResponse
import com.example.demo.category.service.CategoryService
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
@RequestMapping("/api/v1/categories")
@Tag(name = "Categories", description = "Operations with user's categories")
@SecurityRequirement(name = "basicAuth")
class CategoryController(private val categoryService: CategoryService) {

    @GetMapping
    @Operation(
        summary = "Get all available categories",
        description = "Returns both system default categories and custom categories created by the current user"
    )
    @ApiResponse(responseCode = "200", description = "Successfully retrieved the list of categories")
    fun findAll(@AuthenticationPrincipal principal: AppUserDetails): List<CategoryResponse> =
        categoryService.findAll(principal.userId).map { it.toResponse() }

    @GetMapping("/{id}")
    @Operation(
        summary = "Get category by ID",
        description = "Returns a specific category if it belongs to the user or is a system category"
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Successfully retrieved the category"),
            ApiResponse(responseCode = "404", description = "Category not found")
        ]
    )
    fun findById(
        @Parameter(description = "The UUID of the category")
        @PathVariable id: UUID,
        @AuthenticationPrincipal principal: AppUserDetails,
    ): CategoryResponse =
        categoryService.getById(id, principal.userId).toResponse()

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
        summary = "Create a custom category",
        description = "Creates a new category specifically for the current user"
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "201", description = "Category successfully created"),
            ApiResponse(responseCode = "400", description = "Invalid request data"),
            ApiResponse(responseCode = "409", description = "Category with this name already exists for the user")
        ]
    )
    fun create(
        @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Category details to create")
        @Valid @RequestBody req: CreateCategoryRequest,
        @AuthenticationPrincipal principal: AppUserDetails,
    ): CategoryResponse =
        categoryService.create(req, principal.userId).toResponse()

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
        summary = "Delete a category",
        description = "Deletes a custom category. System categories cannot be deleted."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "204", description = "Category successfully deleted"),
            ApiResponse(responseCode = "403", description = "Attempted to delete a system category"),
            ApiResponse(responseCode = "404", description = "Category not found"),
            ApiResponse(responseCode = "409", description = "Category is in use by transactions")
        ]
    )
    fun delete(
        @Parameter(description = "The UUID of the category to delete")
        @PathVariable id: UUID,
        @AuthenticationPrincipal principal: AppUserDetails,
    ) {
        categoryService.delete(id, principal.userId)
    }
}