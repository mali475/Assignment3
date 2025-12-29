package com.example.assignment31016;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;

public class SignInActivity extends AppCompatActivity {

    private TextInputEditText etUsername, etPassword;
    private Button btnSignIn, btnGoToSignup, btnDeleteAccount, btnForgotPassword;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_in);

        mAuth = FirebaseAuth.getInstance();

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        btnSignIn = findViewById(R.id.btnSignIn);
        btnGoToSignup = findViewById(R.id.btnGoToSignup);
        btnDeleteAccount = findViewById(R.id.btnDeleteAccount);
        btnForgotPassword = findViewById(R.id.btnForgotPassword);

        btnSignIn.setOnClickListener(v -> signInUser());
        btnGoToSignup.setOnClickListener(v -> startActivity(new Intent(SignInActivity.this, SignUpActivity.class)));

        btnDeleteAccount.setOnClickListener(v -> {
            Intent intent = new Intent(SignInActivity.this, AccountOptionsActivity.class);
            intent.putExtra("ACTION", "DELETE");
            startActivity(intent);
        });

        btnForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(SignInActivity.this, AccountOptionsActivity.class);
            intent.putExtra("ACTION", "RESET_PASSWORD");
            startActivity(intent);
        });
    }

    private void signInUser() {
        String email = etUsername.getText() != null ? etUsername.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

        if (TextUtils.isEmpty(email)) {
            etUsername.setError("Email required");
            etUsername.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etUsername.setError("Enter valid email");
            etUsername.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Password required");
            etPassword.requestFocus();
            return;
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Login Successful", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(SignInActivity.this, MainActivity.class));
                        finish();
                    } else {
                        Toast.makeText(this,
                                task.getException() != null ? task.getException().getMessage() : "Login failed",
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}
