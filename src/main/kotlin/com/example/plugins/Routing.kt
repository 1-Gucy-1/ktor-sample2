package com.example.plugins

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.http.content.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import model.*

fun Application.configureRouting() {
    routing {

        // resources/task-ui
        staticResources("/task-ui", "task-ui")

        // 🧩 підмаршрут /tasks
        route("/tasks") {

            // -------- GET /tasks --------
            get {
                val tasks = TaskRepository.allTasks()
                call.respondText(
                    contentType = ContentType.Text.Html,
                    text = tasks.tasksAsTable()
                )
            }

            // -------- GET /tasks/byName/{taskName} --------
            get("/byName/{taskName}") {
                val name = call.parameters["taskName"]
                if (name == null) {
                    call.respond(HttpStatusCode.BadRequest, "Missing task name")
                    return@get
                }

                val task = TaskRepository.taskByName(name)
                if (task == null) {
                    call.respond(HttpStatusCode.NotFound, "Task not found")
                    return@get
                }

                call.respondText(
                    contentType = ContentType.Text.Html,
                    text = listOf(task).tasksAsTable()
                )
            }

            // -------- GET /tasks/byPriority/{priority?} --------
            get("/byPriority/{priority?}") {
                val priorityAsText = call.parameters["priority"]
                if (priorityAsText == null) {
                    call.respond(HttpStatusCode.BadRequest, "Missing priority parameter")
                    return@get
                }

                try {
                    val priority = Priority.valueOf(priorityAsText.uppercase())
                    val tasks = TaskRepository.tasksByPriority(priority)

                    if (tasks.isEmpty()) {
                        call.respond(HttpStatusCode.NotFound, "No tasks with priority: $priority")
                        return@get
                    }

                    call.respondText(
                        contentType = ContentType.Text.Html,
                        text = tasks.tasksAsTable()
                    )
                } catch (ex: IllegalArgumentException) {
                    call.respond(HttpStatusCode.BadRequest, "Invalid priority value")
                }
            }

            // -------- POST /tasks --------
            post {
                val formContent = call.receiveParameters()
                val params = Triple(
                    formContent["name"] ?: "",
                    formContent["description"] ?: "",
                    formContent["priority"] ?: ""
                )

                if (params.toList().any { it.isEmpty() }) {
                    call.respond(HttpStatusCode.BadRequest, "Missing fields")
                    return@post
                }

                try {
                    val priority = Priority.valueOf(params.third.uppercase())
                    TaskRepository.addTask(
                        Task(
                            name = params.first,
                            description = params.second,
                            priority = priority
                        )
                    )
                    call.respond(HttpStatusCode.NoContent)
                } catch (ex: IllegalArgumentException) {
                    call.respond(HttpStatusCode.BadRequest, "Invalid priority")
                } catch (ex: IllegalStateException) {
                    call.respond(HttpStatusCode.BadRequest, "Repository error")
                }
            }
        }
    }
}
