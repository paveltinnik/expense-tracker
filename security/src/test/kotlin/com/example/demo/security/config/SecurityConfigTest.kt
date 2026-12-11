package com.example.demo.security.config

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.test.context.support.WithAnonymousUser
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.web.bind.annotation.*

@WebMvcTest(controllers = [TestController::class])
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
    @WithAnonymousUser
    fun `should return 401 on transactions without auth`() {
        mockMvc.perform(get("/api/v1/transactions"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    @WithAnonymousUser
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

    @PostMapping("/auth/register")
    fun register() = "public register"
}