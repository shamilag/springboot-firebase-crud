package com.example.demo.controller;

import com.example.demo.model.Todo;
import com.example.demo.service.TodoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DatabaseReference;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

@RestController
@RequestMapping("/api/todos")
@CrossOrigin(origins = "*") // Flutter/Web වලට test කරන්න නම් දාන්න
public class TodoController {

    private final TodoService todoService;

    public TodoController(TodoService todoService) {
        this.todoService = todoService;
    }

    // CREATE
                       // POST   → http://localhost:8080/api/todos
    @PostMapping
    public ResponseEntity<Todo> create(@RequestBody Todo todo) {
        try {
            Todo created = todoService.create(todo);
            return ResponseEntity.ok(created);
        } catch (TimeoutException e) {
            return ResponseEntity.status(408).build(); // Request Timeout
        } catch (ExecutionException | InterruptedException e) {
            return ResponseEntity.status(500).build(); // Internal Server Error
        }
    }

    // READ ALL
    @GetMapping                     // GET    → http://localhost:8080/api/todos
    public ResponseEntity<List<Todo>> getAll() {
        try {
            return ResponseEntity.ok(todoService.findAll());
        } catch (TimeoutException e) {
            return ResponseEntity.status(408).build(); // Request Timeout
        } catch (ExecutionException | InterruptedException e) {
            return ResponseEntity.status(500).build(); // Internal Server Error
        }
    }

    // READ ONE
    @GetMapping("/{id}")            // GET    → http://localhost:8080/api/todos/abc123
    public ResponseEntity<Todo> getById(@PathVariable String id) {
        try {
            Optional<Todo> todo = todoService.findById(id);
            return todo.map(ResponseEntity::ok)
                       .orElseGet(() -> ResponseEntity.notFound().build());
        } catch (TimeoutException e) {
            return ResponseEntity.status(408).build(); // Request Timeout
        } catch (ExecutionException | InterruptedException e) {
            return ResponseEntity.status(500).build(); // Internal Server Error
        }
    }

    // UPDATE
    @PutMapping("/{id}")            // PUT    → http://localhost:8080/api/todos/abc123
    public ResponseEntity<Todo> update(@PathVariable String id, @RequestBody Todo todo) {
        try {
            Optional<Todo> updated = todoService.update(id, todo);
            return updated.map(ResponseEntity::ok)
                          .orElseGet(() -> ResponseEntity.notFound().build());
        } catch (TimeoutException e) {
            return ResponseEntity.status(408).build(); // Request Timeout
        } catch (ExecutionException | InterruptedException e) {
            return ResponseEntity.status(500).build(); // Internal Server Error
        }
    }

    // DELETE
    @DeleteMapping("/{id}")         // DELETE → http://localhost:8080/api/todos/abc123
    public ResponseEntity<Void> delete(@PathVariable String id) {
        try {
            boolean deleted = todoService.delete(id);
            return deleted ? ResponseEntity.noContent().build()
                           : ResponseEntity.notFound().build();
        } catch (TimeoutException e) {
            return ResponseEntity.status(408).build(); // Request Timeout
        } catch (ExecutionException | InterruptedException e) {
            return ResponseEntity.status(500).build(); // Internal Server Error
        }
    }

    // DEBUG endpoint to test Firebase connection
    @GetMapping("/debug/firebase")
    public ResponseEntity<String> testFirebaseConnection() {
        try {
            String databaseUrl = FirebaseDatabase.getInstance().getReference().toString();
            return ResponseEntity.ok("Firebase Database URL: " + databaseUrl + " - Connection appears successful");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Firebase connection failed: " + e.getMessage());
        }
    }

    // DEBUG endpoint to test Firebase read operation
    @GetMapping("/debug/firebase-read")
    public ResponseEntity<String> testFirebaseRead() {
        try {
            String result = todoService.testFirebaseRead();
            return ResponseEntity.ok(result);
        } catch (TimeoutException e) {
            return ResponseEntity.status(408).body("Firebase read test timed out after 30 seconds");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Firebase read test failed: " + e.getMessage());
        }
    }

    // DEBUG endpoint to test simple Firebase info
    @GetMapping("/debug/firebase-info")
    public ResponseEntity<String> testFirebaseInfo() {
        try {
            // Try reading the .info/connected path which should always be available
            DatabaseReference infoRef = FirebaseDatabase.getInstance().getReference(".info/serverTimeOffset");
            return ResponseEntity.ok("Firebase info reference created: " + infoRef.toString());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Firebase info test failed: " + e.getMessage());
        }
    }
}