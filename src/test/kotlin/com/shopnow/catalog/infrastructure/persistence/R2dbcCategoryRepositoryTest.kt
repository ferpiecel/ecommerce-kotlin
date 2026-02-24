package com.shopnow.catalog.infrastructure.persistence

import com.shopnow.catalog.domain.model.Category
import com.shopnow.catalog.domain.model.Slug
import com.shopnow.catalog.domain.repository.CategoryRepository
import com.shopnow.catalog.infrastructure.IntegrationTestBase
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.r2dbc.core.awaitRowsUpdated

// T113 - US4: Tests de integración para R2dbcCategoryRepository
class R2dbcCategoryRepositoryTest : IntegrationTestBase() {

    @Autowired
    lateinit var categoryRepository: CategoryRepository

    @Autowired
    lateinit var databaseClient: DatabaseClient

    @BeforeEach
    fun setUp() = runTest {
        databaseClient.sql("DELETE FROM catalog.categories WHERE name LIKE 'TestCat%'")
            .fetch().awaitRowsUpdated()
    }

    private fun createCategory(name: String, parentId: java.util.UUID? = null, parentDepth: Int = -1): Category {
        return Category.create(
            name = name,
            description = "Description for $name",
            parentId = parentId,
            parentDepth = parentDepth,
            slug = Slug.fromName("$name ${java.util.UUID.randomUUID()}")
        )
    }

    @Test
    fun `should save and find category by id`() = runTest {
        val category = createCategory("TestCat Root")
        categoryRepository.save(category)

        val found = categoryRepository.findById(category.id)

        found shouldNotBe null
        found!!.id shouldBe category.id
        found.getName() shouldBe "TestCat Root"
        found.depth shouldBe 0
        found.parentId shouldBe null
    }

    @Test
    fun `should return null when category not found`() = runTest {
        val result = categoryRepository.findById(java.util.UUID.randomUUID())
        result shouldBe null
    }

    @Test
    fun `should save category hierarchy with correct depth`() = runTest {
        val root = createCategory("TestCat Electronics")
        categoryRepository.save(root)

        val child = createCategory("TestCat Computers", parentId = root.id, parentDepth = 0)
        categoryRepository.save(child)

        val grandchild = createCategory("TestCat Laptops", parentId = child.id, parentDepth = 1)
        categoryRepository.save(grandchild)

        val foundRoot = categoryRepository.findById(root.id)!!
        val foundChild = categoryRepository.findById(child.id)!!
        val foundGrandchild = categoryRepository.findById(grandchild.id)!!

        foundRoot.depth shouldBe 0
        foundChild.depth shouldBe 1
        foundGrandchild.depth shouldBe 2
    }

    // T115 - US4: Funciones PostgreSQL path y descendants
    @Test
    fun `should get category path from leaf to root`() = runTest {
        val root = createCategory("TestCat PathRoot")
        categoryRepository.save(root)

        val child = createCategory("TestCat PathChild", parentId = root.id, parentDepth = 0)
        categoryRepository.save(child)

        val grandchild = createCategory("TestCat PathGrand", parentId = child.id, parentDepth = 1)
        categoryRepository.save(grandchild)

        val path = categoryRepository.getPath(grandchild.id).toList()

        path.size shouldBe 3
        path.first().id shouldBe root.id
        path.last().id shouldBe grandchild.id
    }

    @Test
    fun `should get descendant categories`() = runTest {
        val root = createCategory("TestCat DescRoot")
        categoryRepository.save(root)

        val child1 = createCategory("TestCat DescChild1", parentId = root.id, parentDepth = 0)
        val child2 = createCategory("TestCat DescChild2", parentId = root.id, parentDepth = 0)
        listOf(child1, child2).forEach { categoryRepository.save(it) }

        val grandchild = createCategory("TestCat DescGrand", parentId = child1.id, parentDepth = 1)
        categoryRepository.save(grandchild)

        val descendants = categoryRepository.getDescendants(root.id).toList()

        descendants.size shouldBe 3
        descendants.map { it.id }.containsAll(listOf(child1.id, child2.id, grandchild.id)) shouldBe true
    }

    @Test
    fun `should find children of a category`() = runTest {
        val root = createCategory("TestCat ChildRoot")
        categoryRepository.save(root)

        val child1 = createCategory("TestCat Child1", parentId = root.id, parentDepth = 0)
        val child2 = createCategory("TestCat Child2", parentId = root.id, parentDepth = 0)
        listOf(child1, child2).forEach { categoryRepository.save(it) }

        val children = categoryRepository.findChildren(root.id).toList()

        children.size shouldBe 2
    }

    @Test
    fun `should count children correctly`() = runTest {
        val root = createCategory("TestCat CountRoot")
        categoryRepository.save(root)

        val child1 = createCategory("TestCat Count1", parentId = root.id, parentDepth = 0)
        val child2 = createCategory("TestCat Count2", parentId = root.id, parentDepth = 0)
        listOf(child1, child2).forEach { categoryRepository.save(it) }

        val count = categoryRepository.countChildren(root.id)
        count shouldBe 2
    }

    // T114 - US4: findAll categories
    @Test
    fun `should findAll categories`() = runTest {
        val cat1 = createCategory("TestCat FindAll1")
        val cat2 = createCategory("TestCat FindAll2")
        listOf(cat1, cat2).forEach { categoryRepository.save(it) }

        val all = categoryRepository.findAll().toList()

        all.any { it.id == cat1.id } shouldBe true
        all.any { it.id == cat2.id } shouldBe true
    }

    @Test
    fun `should update category info`() = runTest {
        val category = createCategory("TestCat Update")
        categoryRepository.save(category)

        val loaded = categoryRepository.findById(category.id)!!
        loaded.updateInfo("TestCat Updated Name", "Updated description")
        categoryRepository.save(loaded)

        val updated = categoryRepository.findById(category.id)!!
        updated.getName() shouldBe "TestCat Updated Name"
    }

    @Test
    fun `should delete category`() = runTest {
        val category = createCategory("TestCat Delete")
        categoryRepository.save(category)

        categoryRepository.delete(category.id)

        val found = categoryRepository.findById(category.id)
        found shouldBe null
    }
}
