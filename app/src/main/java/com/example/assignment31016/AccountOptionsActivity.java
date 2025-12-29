package com.example.assignment31016;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Objects;

public class AccountOptionsActivity extends AppCompatActivity {

    private TextView tvTitle;
    private TextInputEditText etEmail;
    private Button btnBack;
    private ProgressBar progressBar;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String action;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account_options);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Initialize views
        tvTitle = findViewById(R.id.tvTitle);
        etEmail = findViewById(R.id.etEmail);
        Button btnDelete = findViewById(R.id.btnDelete);
        Button btnResetPassword = findViewById(R.id.btnResetPassword);
        btnBack = findViewById(R.id.btnBack);
        progressBar = findViewById(R.id.progressBar);

        // Get action from intent
        action = getIntent().getStringExtra("ACTION");

        // Setup UI based on action
        if ("DELETE".equals(action)) {
            tvTitle.setText("Delete Account");
            btnDelete.setVisibility(View.VISIBLE);
            btnResetPassword.setVisibility(View.GONE);
        } else if ("RESET_PASSWORD".equals(action)) {
            tvTitle.setText("Reset Password");
            btnDelete.setVisibility(View.GONE);
            btnResetPassword.setVisibility(View.VISIBLE);
        }

        // Delete button click
        btnDelete.setOnClickListener(v -> deleteAccount());

        // Reset password button click
        btnResetPassword.setOnClickListener(v -> resetPassword());

        // Back button click
        btnBack.setOnClickListener(v -> finish());
    }

    private void deleteAccount() {
        String email = Objects.requireNonNull(etEmail.getText()).toString().trim();

        // Validate email
        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email is required");
            etEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Please enter a valid email");
            etEmail.requestFocus();
            return;
        }

        // Show password dialog for re-authentication
        showPasswordDialog(email, true);
    }

    private void resetPassword() {
        String email = etEmail.getText().toString().trim();

        // Validate email
        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email is required");
            etEmail.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Please enter a valid email");
            etEmail.requestFocus();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        // Send password reset email
        mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);

                    if (task.isSuccessful()) {
                        Toast.makeText(AccountOptionsActivity.this,
                                "Password reset email sent to " + email, Toast.LENGTH_LONG).show();
                        finish();
                    } else {
                        String errorMessage = task.getException() != null ?
                                task.getException().getMessage() : "Failed to send reset email";
                        Toast.makeText(AccountOptionsActivity.this,
                                errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void showPasswordDialog(String email, boolean forDelete) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Confirm Password");
        builder.setMessage("Please enter your current password to continue");

        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setHint("Current Password");
        builder.setView(input);

        builder.setPositiveButton("Confirm", (dialog, which) -> {
            String password = input.getText().toString().trim();

            if (TextUtils.isEmpty(password)) {
                Toast.makeText(AccountOptionsActivity.this,
                        "Password cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            progressBar.setVisibility(View.VISIBLE);

            // Re-authenticate user
            FirebaseUser user = mAuth.getCurrentUser();
            if (user != null) {
                AuthCredential credential = EmailAuthProvider.getCredential(email, password);

                user.reauthenticate(credential)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                if (forDelete) {
                                    confirmAndDeleteAccount(user);
                                }
                            } else {
                                progressBar.setVisibility(View.GONE);
                                Toast.makeText(AccountOptionsActivity.this,
                                        "Authentication failed. Please check your password.",
                                        Toast.LENGTH_SHORT).show();
                            }
                        });
            } else {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "No user is currently signed in", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void confirmAndDeleteAccount(FirebaseUser user) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Account")
                .setMessage("Are you sure you want to delete your account? This action cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    String userId = user.getUid();

                    // Delete user data from Firestore
                    db.collection("users").document(userId)
                            .delete()
                            .addOnSuccessListener(aVoid -> {
                                // Delete books associated with user
                                db.collection("books")
                                        .whereEqualTo("userId", userId)
                                        .get()
                                        .addOnSuccessListener(querySnapshot -> {
                                            querySnapshot.getDocuments().forEach(doc -> doc.getReference().delete());

                                            // Delete user account from Firebase Auth
                                            user.delete()
                                                    .addOnCompleteListener(task -> {
                                                        progressBar.setVisibility(View.GONE);

                                                        if (task.isSuccessful()) {
                                                            Toast.makeText(AccountOptionsActivity.this,
                                                                    "Account deleted successfully", Toast.LENGTH_SHORT).show();
                                                            Intent intent = new Intent(AccountOptionsActivity.this, SignUpActivity.class);
                                                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                                            startActivity(intent);
                                                            finish();
                                                        } else {
                                                            Toast.makeText(AccountOptionsActivity.this,
                                                                    "Failed to delete account", Toast.LENGTH_SHORT).show();
                                                        }
                                                    });
                                        });
                            })
                            .addOnFailureListener(e -> {
                                progressBar.setVisibility(View.GONE);
                                Toast.makeText(AccountOptionsActivity.this,
                                        "Failed to delete user data", Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Cancel", (dialog, which) -> progressBar.setVisibility(View.GONE))
                .show();
    }
}