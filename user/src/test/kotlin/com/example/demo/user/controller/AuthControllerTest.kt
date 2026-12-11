package com.example.demo.user.controller

import com.example.demo.user.controller.dto.RegisterUserRequest
import com.example.demo.user.entity.UserEntity
import com.example.demo.user.service.UserService
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.time.Instant
import java.util.UUID

@WebMvcTest(controllers = [AuthController::class])
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var userService: UserService

    @Test
    fun `register endpoint should return 201 Created and user data`() {
        val userId = UUID.randomUUID()
        val login = "new_user"
        val password = "hashed_password"
        val userEntity = UserEntity(
            id = userId,
            login = login,
            passwordHash = password,
            createdAt = Instant.now()
        )

        `when`(userService.register(any(RegisterUserRequest::class.java))).thenReturn(userEntity)

        val jsonRequest = """{"login":"$login","password":"$password"}"""

        mockMvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonRequest)
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").value(userId.toString()))
            .andExpect(jsonPath("$.login").value(login))
    }

    @Test
    fun `register endpoint should return 400 Bad Request when validation fails`() {
        val invalidJson = """{"login":"","password":""}"""

        mockMvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson)
        )
            .andExpect(status().isBadRequest)
    }
}