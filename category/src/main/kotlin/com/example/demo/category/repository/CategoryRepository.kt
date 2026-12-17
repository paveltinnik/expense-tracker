package com.example.demo.category.repository

import com.example.demo.category.entity.CategoryEntity
import com.example.demo.category.entity.CategoryPurpose
import com.example.demo.category.entity.CategoryType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.*

interface CategoryRepository : JpaRepository<CategoryEntity, UUID> {

    @Query("""
        SELECT c FROM CategoryEntity c
        WHERE (c.user IS NULL OR c.user.id = :userId)
          AND c.purpose = :purpose
        ORDER BY c.name
    """)
    fun findAllAvailable(
        @Param("userId") userId: UUID,
        @Param("purpose") purpose: CategoryPurpose = CategoryPurpose.REGULAR,
    ): List<CategoryEntity>

    @Query("""
        SELECT c FROM CategoryEntity c
        WHERE c.user IS NULL
          AND c.purpose = :purpose
          AND c.type = :type
    """)
    fun findSystemByPurposeAndType(
        @Param("purpose") purpose: CategoryPurpose,
        @Param("type") type: CategoryType,
    ): CategoryEntity?

    /**
     * По id — только если системная или своя.
     * Для чужой пользовательской вернёт empty (не раскрываем существование).
     */
    @Query("""
        SELECT c FROM CategoryEntity c
        WHERE c.id = :id AND (c.user IS NULL OR c.user.id = :userId)
    """)
    fun findByIdAvailable(
        @Param("id") id: UUID,
        @Param("userId") userId: UUID,
    ): CategoryEntity?

    /** Проверка «такая категория уже доступна пользователю» (системная или своя). */
    @Query("""
        SELECT CASE WHEN COUNT(c) > 0 THEN TRUE ELSE FALSE END
        FROM CategoryEntity c
        WHERE (c.user.id = :userId OR c.user IS NULL)
          AND LOWER(c.name) = LOWER(:name)
    """)
    fun existsAvailableByName(
        @Param("userId") userId: UUID,
        @Param("name") name: String,
    ): Boolean

    @Query("""
    SELECT c FROM CategoryEntity c
    WHERE c.user IS NULL
      AND LOWER(c.name) = LOWER(:name)
      AND c.type = :type
""")
    fun findSystemByNameAndType(
        @Param("name") name: String,
        @Param("type") type: CategoryType,
    ): CategoryEntity?
}