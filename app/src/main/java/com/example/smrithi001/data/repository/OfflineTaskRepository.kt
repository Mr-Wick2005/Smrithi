package com.example.smrithi001.data.repository

import com.example.smrithi001.data.local.dao.TaskDao
import com.example.smrithi001.data.local.entity.toDomain
import com.example.smrithi001.data.local.entity.toEntity
import com.example.smrithi001.domain.model.Task
import com.example.smrithi001.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class OfflineTaskRepository(private val taskDao: TaskDao) : TaskRepository {
    override fun getAllTasks(): Flow<List<Task>> =
        taskDao.getAllTasks().map { entities -> entities.map { it.toDomain() } }

    override fun getPendingTasks(): Flow<List<Task>> =
        taskDao.getPendingTasks().map { entities -> entities.map { it.toDomain() } }

    override fun searchTasks(query: String): Flow<List<Task>> =
        taskDao.searchTasks(query).map { entities -> entities.map { it.toDomain() } }

    override suspend fun getTaskById(id: String): Task? =
        taskDao.getTaskById(id)?.toDomain()

    override suspend fun insertTask(task: Task) {
        taskDao.insertTask(task.toEntity())
    }

    override suspend fun updateTask(task: Task) {
        taskDao.updateTask(task.toEntity())
    }

    override suspend fun deleteTask(task: Task) {
        taskDao.deleteTask(task.toEntity())
    }

    override suspend fun clearAudioReference(taskId: String) {
        taskDao.clearAudioReference(taskId)
    }
}
