package com.itera.app.data.repository

import com.itera.app.data.local.dao.SubjectDao
import com.itera.app.data.local.entity.SubjectEntity
import com.itera.app.domain.time.MutableClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

private class FakeSubjectDao : SubjectDao {
    val items = MutableStateFlow<List<SubjectEntity>>(emptyList())

    override fun observeActive(): Flow<List<SubjectEntity>> =
        items.map { list -> list.filter { !it.isArchived } }

    override fun observeArchived(): Flow<List<SubjectEntity>> =
        items.map { list -> list.filter { it.isArchived } }

    override suspend fun getById(id: String): SubjectEntity? =
        items.value.firstOrNull { it.id == id }

    override suspend fun upsert(subject: SubjectEntity) {
        items.value = items.value.filterNot { it.id == subject.id } + subject
    }

    override suspend fun setArchived(id: String, archived: Boolean, updatedAtMs: Long) {
        items.value = items.value.map {
            if (it.id == id) it.copy(isArchived = archived, updatedAtMs = updatedAtMs) else it
        }
    }

    override suspend fun deleteById(id: String) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun countByName(name: String, excludeId: String): Int =
        items.value.count { it.name.equals(name, ignoreCase = true) && it.id != excludeId }
}

class SubjectRepositoryTest {

    private val dao = FakeSubjectDao()
    private val clock = MutableClock(Instant.parse("2026-10-29T15:00:00Z"))
    private val repository = SubjectRepository(dao, clock)

    @Test
    fun a_new_subject_is_saved_with_a_trimmed_name_and_the_clock_time() {
        runBlocking {
            val result = repository.save(null, "  Calculus  ", "blue")

            assertEquals(SaveSubjectResult.Saved, result)
            val stored = dao.items.value.single()
            assertEquals("Calculus", stored.name)
            assertEquals("blue", stored.colorId)
            assertEquals(false, stored.isArchived)
            assertEquals(clock.millis(), stored.createdAtMs)
            assertEquals(clock.millis(), stored.updatedAtMs)
        }
    }

    @Test
    fun a_blank_name_is_rejected_and_nothing_is_saved() {
        runBlocking {
            val result = repository.save(null, "   ", "blue")

            assertEquals(SaveSubjectResult.Invalid(SubjectError.BLANK_NAME), result)
            assertTrue(dao.items.value.isEmpty())
        }
    }

    @Test
    fun a_name_that_is_too_long_is_rejected() {
        runBlocking {
            val result = repository.save(null, "a".repeat(MAX_SUBJECT_NAME_LENGTH + 1), "blue")

            assertEquals(SaveSubjectResult.Invalid(SubjectError.NAME_TOO_LONG), result)
        }
    }

    @Test
    fun a_duplicate_name_is_rejected_ignoring_case() {
        runBlocking {
            repository.save(null, "Calculus", "blue")

            val result = repository.save(null, "calculus", "teal")

            assertEquals(SaveSubjectResult.Invalid(SubjectError.DUPLICATE_NAME), result)
            assertEquals(1, dao.items.value.size)
        }
    }

    @Test
    fun editing_keeps_the_creation_time_and_allows_the_same_name() {
        runBlocking {
            repository.save(null, "Calculus", "blue")
            val original = dao.items.value.single()

            clock.advanceBy(Duration.ofMinutes(5))
            val result = repository.save(original.id, "Calculus", "teal")

            assertEquals(SaveSubjectResult.Saved, result)
            val edited = dao.items.value.single()
            assertEquals("teal", edited.colorId)
            assertEquals(original.createdAtMs, edited.createdAtMs)
            assertEquals(original.createdAtMs + Duration.ofMinutes(5).toMillis(), edited.updatedAtMs)
        }
    }

    @Test
    fun archiving_moves_a_subject_to_the_archived_list_and_restoring_brings_it_back() {
        runBlocking {
            repository.save(null, "Calculus", "blue")
            val id = dao.items.value.single().id

            repository.setArchived(id, archived = true)
            assertTrue(repository.activeSubjects.first().isEmpty())
            assertEquals(listOf("Calculus"), repository.archivedSubjects.first().map { it.name })

            repository.setArchived(id, archived = false)
            assertEquals(listOf("Calculus"), repository.activeSubjects.first().map { it.name })
            assertTrue(repository.archivedSubjects.first().isEmpty())
        }
    }

    @Test
    fun deleting_removes_the_subject() {
        runBlocking {
            repository.save(null, "Calculus", "blue")
            val id = dao.items.value.single().id

            repository.delete(id)

            assertTrue(dao.items.value.isEmpty())
        }
    }
}