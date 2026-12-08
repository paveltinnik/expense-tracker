package com.example.demo.user.repository

import com.example.demo.user.TestcontainersConfiguration
import com.example.demo.user.entity.UserEntity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase
import org.springframework.context.annotation.Import
import org.springframework.test.context.TestPropertySource // <-- ДОБАВИТЬ

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration::class)
@TestPropertySource(properties = ["spring.jpa.hibernate.ddl-auto=create-drop"]) // <-- ДОБАВИТЬ
class UserRepositoryTest {

    @Autowired
    private lateinit var userRepository: UserRepository

    @Test
    fun `should save and find user`() {
        val user = UserEntity(login = "testcontainers_user", passwordHash = "hash")
        userRepository.save(user)

        val found = userRepository.findByLogin("testcontainers_user")
        assertEquals("testcontainers_user", found?.login)
    }
}