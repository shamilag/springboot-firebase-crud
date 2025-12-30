package com.example.demo.service;

import com.example.demo.model.Todo;
import com.google.firebase.database.*;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
public class TodoService {

    private static final Logger logger = LoggerFactory.getLogger(TodoService.class);
    private final DatabaseReference dbRef;

    public TodoService() {
        // Root reference to "todos" path in Realtime DB
        dbRef = FirebaseDatabase.getInstance().getReference("todos");
    }

    // Create
    public Todo create(Todo todo) throws ExecutionException, InterruptedException, TimeoutException {
        logger.info("Creating todo: {}", todo.getTitle());
        try {
            // push() creates a unique key
            DatabaseReference newRef = dbRef.push();
            String id = newRef.getKey();
            todo.setId(id);
            CompletableFuture<Void> future = new CompletableFuture<>();
            newRef.setValue(todo, (error, ref) -> {
                if (error == null) {
                    logger.info("Successfully created todo with id: {}", id);
                    future.complete(null);
                } else {
                    logger.error("Failed to create todo: {}", error.getMessage());
                    future.completeExceptionally(new RuntimeException(error.getMessage()));
                }
            });
            future.get(10, TimeUnit.SECONDS); // wait for completion with timeout
            return todo;
        } catch (TimeoutException e) {
            logger.error("Timeout occurred while creating todo: {}", e.getMessage());
            throw e;
        }
    }

    // Read all
    public List<Todo> findAll() throws ExecutionException, InterruptedException, TimeoutException {
        CompletableFuture<List<Todo>> future = new CompletableFuture<>();
        dbRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                List<Todo> list = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    Todo t = child.getValue(Todo.class);
                    // ensure id is set
                    if (t != null && (t.getId() == null || t.getId().isEmpty())) {
                        t.setId(child.getKey());
                    }
                    list.add(t);
                }
                future.complete(list);
            }
            @Override
            public void onCancelled(DatabaseError error) {
                future.completeExceptionally(error.toException());
            }
        });
        return future.get(10, TimeUnit.SECONDS);
    }

    // Read by id
    public Optional<Todo> findById(String id) throws ExecutionException, InterruptedException, TimeoutException {
        DatabaseReference childRef = dbRef.child(id);
        CompletableFuture<Optional<Todo>> future = new CompletableFuture<>();
        childRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (!snapshot.exists()) { future.complete(Optional.empty()); return; }
                Todo t = snapshot.getValue(Todo.class);
                if (t != null) t.setId(snapshot.getKey());
                future.complete(Optional.ofNullable(t));
            }
            @Override
            public void onCancelled(DatabaseError error) {
                future.completeExceptionally(error.toException());
            }
        });
        return future.get(10, TimeUnit.SECONDS);
    }

    // Update (replace)
    public Optional<Todo> update(String id, Todo todo) throws ExecutionException, InterruptedException, TimeoutException {
        DatabaseReference childRef = dbRef.child(id);
        todo.setId(id);
        CompletableFuture<Optional<Todo>> future = new CompletableFuture<>();
        childRef.setValue(todo, (error, ref) -> {
            if (error == null) future.complete(Optional.of(todo));
            else future.completeExceptionally(new RuntimeException(error.getMessage()));
        });
        return future.get(10, TimeUnit.SECONDS);
    }

    // Delete
    public boolean delete(String id) throws ExecutionException, InterruptedException, TimeoutException {
        DatabaseReference childRef = dbRef.child(id);
        CompletableFuture<Boolean> future = new CompletableFuture<>();
        childRef.removeValue((error, ref) -> {
            if (error == null) future.complete(true);
            else future.completeExceptionally(new RuntimeException(error.getMessage()));
        });
        return future.get(10, TimeUnit.SECONDS);
    }

    // Test method for debugging Firebase connectivity
    public String testFirebaseRead() throws ExecutionException, InterruptedException, TimeoutException {
        logger.info("Testing Firebase read operation on path: {}", dbRef.toString());
        CompletableFuture<String> future = new CompletableFuture<>();
        
        try {
            // Test simple read operation on root
            logger.info("Adding single value event listener...");
            dbRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {
                    logger.info("onDataChange called - snapshot exists: {}, value: {}", 
                              snapshot.exists(), snapshot.getValue());
                    future.complete("Firebase read test successful. Snapshot exists: " + 
                                  snapshot.exists() + ", children count: " + snapshot.getChildrenCount());
                }
                
                @Override
                public void onCancelled(DatabaseError error) {
                    logger.error("Firebase read test cancelled - code: {}, message: {}, details: {}", 
                               error.getCode(), error.getMessage(), error.getDetails());
                    future.completeExceptionally(new RuntimeException("Firebase error: " + error.getMessage()));
                }
            });
            
            logger.info("Event listener added, waiting for response...");
            String result = future.get(30, TimeUnit.SECONDS);
            logger.info("Firebase read test completed successfully");
            return result;
            
        } catch (TimeoutException e) {
            logger.error("Firebase read test timed out - no response received from Firebase");
            throw e;
        } catch (Exception e) {
            logger.error("Firebase read test failed with exception: {}", e.getMessage(), e);
            throw e;
        }
    }
}
