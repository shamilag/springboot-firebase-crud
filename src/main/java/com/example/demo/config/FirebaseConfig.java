package com.example.demo.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.database.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Component
public class FirebaseConfig {

    private static final Logger logger = LoggerFactory.getLogger(FirebaseConfig.class);

    @PostConstruct
    public void init() {
        try {
            logger.info("Initializing Firebase...");
            ClassPathResource resource = new ClassPathResource("serviceAccountKey.json");

            if (!resource.exists()) {
                logger.error("serviceAccountKey.json not found in classpath");
                throw new RuntimeException("Firebase service account key not found");
            }

            InputStream serviceAccount = resource.getInputStream();

            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .setDatabaseUrl("https://train-time-slot-default-rtdb.asia-southeast1.firebasedatabase.app/") // <- CORRECT REGIONAL URL
                    .build();

            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseApp.initializeApp(options);
                logger.info("🔥 Firebase initialized successfully.");
                
                // Test connection
                testFirebaseConnection();
            } else {
                logger.info("Firebase app already exists, skipping initialization");
            }
        } catch (Exception e) {
            logger.error("Failed to initialize Firebase: {}", e.getMessage(), e);
            throw new RuntimeException("Firebase initialization failed", e);
        }
    }

    private void testFirebaseConnection() {
        try {
            logger.info("Testing Firebase connectivity...");
            
            // Test 1: Create database reference
            DatabaseReference testRef = FirebaseDatabase.getInstance().getReference(".info/connected");
            logger.info("Firebase database reference created successfully");
            
            // Test 2: Test actual connectivity with a timeout
            DatabaseReference connectedRef = FirebaseDatabase.getInstance().getReference(".info/connected");
            CompletableFuture<Boolean> connectionTest = new CompletableFuture<>();
            
            ValueEventListener connectionListener = new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {
                    Boolean connected = snapshot.getValue(Boolean.class);
                    logger.info("Firebase connection status: {}", connected);
                    connectionTest.complete(connected != null && connected);
                }
                
                @Override
                public void onCancelled(DatabaseError error) {
                    logger.error("Firebase connection test cancelled: {}", error.getMessage());
                    connectionTest.completeExceptionally(error.toException());
                }
            };
            
            connectedRef.addListenerForSingleValueEvent(connectionListener);
            
            // Wait for connection test with timeout
            Boolean isConnected = connectionTest.get(5, TimeUnit.SECONDS);
            if (isConnected) {
                logger.info("Firebase connection test successful");
            } else {
                logger.warn("Firebase shows as disconnected, but this might be normal during initialization");
            }
            
        } catch (Exception e) {
            logger.error("Firebase connection test failed: {}", e.getMessage(), e);
            logger.warn("This might indicate network issues, authentication problems, or database access restrictions");
        }
    }
}
