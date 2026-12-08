package com.example.demo.user.service

import com.example.demo.common.exception.ConflictException
import com.example.demo.common.exception.NotFoundException
import com.example.demo.user.controller.dto.RegisterUserRequest
import com.example.demo.user.entity.UserEntity
import com.example.demo.user.repository.UserRepository
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.junit5.MockKExtension
import io.mockk.verify
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.*

@ExtendWith(MockKExtension::class)
class UserServiceTest {

    @MockK
    private lateinit var userRepository: UserRepository

    @MockK
    private lateinit var passwordEncoder: PasswordEncoder

    @InjectMockKs
    private lateinit var userService: UserService

    private lateinit var userId: UUID
    private lateinit var user: UserEntity

    @BeforeEach
    fun setUp() {
        userId = UUID.randomUUID()
        user = UserEntity(
            id = userId,
            login = "testuser",
            passwordHash = "hashed_password"
        )
    }

    @Test
    fun `register should save user and hash password`() {
        // Arrange
        val request = RegisterUserRequest(login = "testuser", password = "raw_password")

        every { userRepository.existsByLogin("testuser") } returns false
        every { passwordEncoder.encode("raw_password") } returns "hashed_password"
        every { userRepository.save(any()) } returns user

        // Act
        val result = userService.register(request)

        // Assert
        assertNotNull(result)
        assertEquals("testuser", result.login)
        assertEquals("hashed_password", result.passwordHash)

        // Проверяем, что пароль был зашифрован, а не сохранен в открытом виде
        verify(exactly = 1) { passwordEncoder.encode("raw_password") }
        verify(exactly = 1) { userRepository.save(any()) }
    }

    @Test
    fun `register should throw ConflictException if login exists`() {
        // Arrange
        val request = RegisterUserRequest(login = "existing_user", password = "password")
        every { userRepository.existsByLogin("existing_user") } returns true

        // Act & Assert
        val exception = assertThrows<ConflictException> {
            userService.register(request)
        }

        assertTrue(exception.message!!.contains("already exists"))

        // Убеждаемся, что save не вызывался
        verify(exactly = 0) { userRepository.save(any()) }
    }

    @Test
    fun `getById should return user if exists`() {
        // Arrange
        every { userRepository.findById(userId) } returns Optional.of(user)

        // Act
        val result = userService.getById(userId)

        // Assert
        assertEquals(userId, result.id)
        assertEquals("testuser", result.login)
    }

    @Test
    fun `getById should throw NotFoundException if user not found`() {
        // Arrange
        every { userRepository.findById(userId) } returns Optional.empty()

        // Act & Assert
        assertThrows<NotFoundException> {
            userService.getById(userId)
        }
    }
}