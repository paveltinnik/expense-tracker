package com.example.demo.user.controller

import com.example.demo.common.exception.ConflictException
import com.example.demo.common.exception.GlobalExceptionHandler
import com.example.demo.user.entity.UserEntity
import com.example.demo.user.security.AppUserDetails
import com.example.demo.user.service.UserService
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import java.util.*

@WebMvcTest(AuthController::class)
@AutoConfigureMockMvc(addFilters = false)
@Import(
    AuthControllerTest.MvcConfig::class,
    AuthControllerTest.MockConfig::class,
    GlobalExceptionHandler::class
)
class AuthControllerTest {

    @TestConfiguration
    class MockConfig {
        @Bean
        fun userService(): UserService = mockk(relaxed = true)
    }

    @TestConfiguration
    class MvcConfig : WebMvcConfigurer {
        override fun addArgumentResolvers(
            resolvers: MutableList<HandlerMethodArgumentResolver>
        ) {
            resolvers.add(AuthenticationPrincipalArgumentResolver())
        }
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var userService: UserService

    private val testUserId: UUID = UUID.randomUUID()
    private lateinit var userEntity: UserEntity

    @BeforeEach
    fun setUp() {
        userEntity = UserEntity(
            id = testUserId,
            login = "alice",
            passwordHash = "hash"
        )

        SecurityContextHolder.getContext().authentication = buildAuthentication()
    }

    @AfterEach
    fun tearDown() {
        SecurityContextHolder.clearContext()
    }

    private fun buildAuthentication(): UsernamePasswordAuthenticationToken {
        val authorities = listOf(SimpleGrantedAuthority("ROLE_USER"))
        val principal = mockk<AppUserDetails>(relaxed = true) {
            every { userId } returns testUserId
            every { this@mockk.authorities } returns authorities
        }
        return UsernamePasswordAuthenticationToken(principal, null, authorities)
    }

    // ---------- POST /api/v1/auth/register ----------

    @Test
    fun `register endpoint should return 201 Created and user data`() {
        every { userService.register(any()) } returns userEntity

        val body = """
            {
              "login": "alice",
              "password": "secret123"
            }
        """.trimIndent()

        mockMvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .with(csrf())
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.id").value(testUserId.toString()))
            .andExpect(jsonPath("$.login").value("alice"))
    }

    @Test
    fun `register endpoint should return 400 when login is missing`() {
        val body = """{"password":"secret123"}"""

        mockMvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .with(csrf())
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `register endpoint should return 400 when password is missing`() {
        val body = """{"login":"alice"}"""

        mockMvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .with(csrf())
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    fun `register endpoint should return 409 when login already exists`() {
        every { userService.register(any()) } throws
                ConflictException("User with login 'alice' already exists")

        val body = """{"login":"alice","password":"secret123"}"""

        mockMvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .with(csrf())
        )
            .andExpect(status().isConflict)
    }

    // ---------- GET /api/v1/auth/me ----------

    @Test
    fun `me endpoint should return 200 with current user`() {
        every { userService.getById(testUserId) } returns userEntity

        mockMvc.perform(get("/api/v1/auth/me"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(testUserId.toString()))
            .andExpect(jsonPath("$.login").value("alice"))
    }
}