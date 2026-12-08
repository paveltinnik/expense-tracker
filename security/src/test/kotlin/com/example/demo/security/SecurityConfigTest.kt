package com.example.demo.security

import com.example.demo.security.config.SecurityConfig
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.system.SystemProperties.get
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@WebMvcTest(controllers = [AccountController::class])
@Import(SecurityConfig::class) // Подключаем нашу конфигурацию безопасности
class SecurityConfigTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean
    lateinit var accountService: AccountService

    @Test
    fun `should return 401 Unauthorized when accessing protected endpoint without auth`() {
        mockMvc.perform(get("/api/v1/accounts"))
            .andExpect(status().isUnauthorized) // Проверяем, что без пароля не пускает
    }

    @Test
    fun `should return 401 when basic auth credentials are wrong`() {
        mockMvc.perform(get("/api/v1/accounts")
            .with(httpBasic("wrong_user", "wrong_pass")))
            .andExpect(status().isUnauthorized)
    }
}