package com.example.demo.security.config

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.test.context.support.WithAnonymousUser
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@WebMvcTest(controllers = [TestController::class])
@Import(SecurityConfig::class)
@EnableWebSecurity
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @Test
    @WithAnonymousUser
    fun `should return 401 on protected endpoint without auth`() {
        mockMvc.perform(get("/api/v1/accounts"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    @WithMockUser
    fun `should return 200 on accounts with auth`() {
        mockMvc.perform(get("/api/v1/accounts"))
            .andExpect(status().isOk)
    }

    @Test
    @WithAnonymousUser
    fun `should return 401 on transactions without auth`() {
        mockMvc.perform(get("/api/v1/transactions"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    @WithMockUser
    fun `should return 200 on transactions with auth`() {
        mockMvc.perform(get("/api/v1/transactions"))
            .andExpect(status().isOk)
    }

    @Test
    @WithAnonymousUser
    fun `should return 401 on categories without auth`() {
        mockMvc.perform(get("/api/v1/categories"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    @WithMockUser
    fun `should return 200 on categories with auth`() {
        mockMvc.perform(get("/api/v1/categories"))
            .andExpect(status().isOk)
    }

    @Test
    fun `should allow register without auth`() {
        mockMvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"login":"login","password":"password"}""")
        ).andExpect(status().isOk)
    }
}

@RestController
@RequestMapping("/api/v1")
class TestController {

    @GetMapping("/accounts")
    fun accounts() = "secret accounts"

    @GetMapping("/transactions")
    fun transactions() = "secret transactions"

    @GetMapping("/categories")
    fun categories() = "secret categories"

    @PostMapping("/auth/register")
    fun register() = "public register"
}