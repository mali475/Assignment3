package com.example.assignment31016;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BookManagementActivity extends AppCompatActivity {

    private BookAdapter bookAdapter;
    private List<Book> bookList;
    private FloatingActionButton fabAddBook;
    private ProgressBar progressBar;
    private FirebaseFirestore db;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_management);

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        FirebaseAuth mAuth = FirebaseAuth.getInstance();
        userId = mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getUid() : null;

        if (userId == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize views
        RecyclerView recyclerView = findViewById(R.id.recyclerViewBooks);
        fabAddBook = findViewById(R.id.fabAddBook);
        progressBar = findViewById(R.id.progressBar);

        // Setup RecyclerView
        bookList = new ArrayList<>();
        bookAdapter = new BookAdapter(bookList, this::showUpdateDialog, this::deleteBook);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(bookAdapter);

        // Load books
        loadBooks();

        // Add book button
        fabAddBook.setOnClickListener(v -> showAddBookDialog());
    }

    // Show dialog to add a new book
    private void showAddBookDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_book, null);

        EditText etTitle = view.findViewById(R.id.etTitle);
        EditText etAuthor = view.findViewById(R.id.etAuthor);
        EditText etIsbn = view.findViewById(R.id.etISBN);
        EditText etYear = view.findViewById(R.id.etYear);

        builder.setView(view)
                .setTitle("Add New Book")
                .setPositiveButton("Add", null)
                .setNegativeButton("Cancel", null);

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String author = etAuthor.getText().toString().trim();
            String isbn = etIsbn.getText().toString().trim();
            String year = etYear.getText().toString().trim();

            if (title.isEmpty()) { etTitle.setError("Title is required"); return; }
            if (author.isEmpty()) { etAuthor.setError("Author is required"); return; }
            if (isbn.isEmpty()) { etIsbn.setError("ISBN is required"); return; }
            if (year.isEmpty()) { etYear.setError("Year is required"); return; }

            addBook(title, author, isbn, year);
            dialog.dismiss();
        });
    }

    // Show dialog to update an existing book
    private void showUpdateDialog(Book book) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_book, null);

        EditText etTitle = view.findViewById(R.id.etTitle);
        EditText etAuthor = view.findViewById(R.id.etAuthor);
        EditText etIsbn = view.findViewById(R.id.etISBN);
        EditText etYear = view.findViewById(R.id.etYear);

        // Pre-fill with existing book data
        etTitle.setText(book.getTitle());
        etAuthor.setText(book.getAuthor());
        etIsbn.setText(book.getIsbn());
        etYear.setText(book.getPublicationYear());

        builder.setView(view)
                .setTitle("Update Book")
                .setPositiveButton("Update", null)
                .setNegativeButton("Cancel", null);

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String author = etAuthor.getText().toString().trim();
            String isbn = etIsbn.getText().toString().trim();
            String year = etYear.getText().toString().trim();

            if (title.isEmpty()) { etTitle.setError("Title is required"); return; }
            if (author.isEmpty()) { etAuthor.setError("Author is required"); return; }
            if (isbn.isEmpty()) { etIsbn.setError("ISBN is required"); return; }
            if (year.isEmpty()) { etYear.setError("Year is required"); return; }

            updateBook(book.getId(), title, author, isbn, year);
            dialog.dismiss();
        });
    }

    // Load all books from Firestore for the current user
    @SuppressLint("NotifyDataSetChanged")
    private void loadBooks() {
        progressBar.setVisibility(View.VISIBLE);

        db.collection("books")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    bookList.clear();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        String id = document.getId();
                        String title = document.getString("title");
                        String author = document.getString("author");
                        String isbn = document.getString("isbn");
                        String year = document.getString("publicationYear");

                        bookList.add(new Book(id, title, author, isbn, year));
                    }
                    bookAdapter.notifyDataSetChanged();
                    progressBar.setVisibility(View.GONE);

                    if (bookList.isEmpty()) {
                        Toast.makeText(this, "No books found. Add your first book!", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error loading books: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // Add a new book to Firestore
    private void addBook(String title, String author, String isbn, String year) {
        progressBar.setVisibility(View.VISIBLE);

        Map<String, Object> bookData = new HashMap<>();
        bookData.put("userId", userId);
        bookData.put("title", title);
        bookData.put("author", author);
        bookData.put("isbn", isbn);
        bookData.put("publicationYear", year);
        bookData.put("createdAt", System.currentTimeMillis());

        db.collection("books")
                .add(bookData)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Book added successfully", Toast.LENGTH_SHORT).show();
                    loadBooks();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error adding book: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // Update an existing book in Firestore
    private void updateBook(String bookId, String title, String author, String isbn, String year) {
        progressBar.setVisibility(View.VISIBLE);

        Map<String, Object> updates = new HashMap<>();
        updates.put("title", title);
        updates.put("author", author);
        updates.put("isbn", isbn);
        updates.put("publicationYear", year);

        db.collection("books").document(bookId)
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Book updated successfully", Toast.LENGTH_SHORT).show();
                    loadBooks();
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Error updating book: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // Delete a book from Firestore
    private void deleteBook(Book book) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Book")
                .setMessage("Are you sure you want to delete '" + book.getTitle() + "'?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    progressBar.setVisibility(View.VISIBLE);

                    db.collection("books").document(book.getId())
                            .delete()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Book deleted successfully", Toast.LENGTH_SHORT).show();
                                loadBooks();
                            })
                            .addOnFailureListener(e -> {
                                progressBar.setVisibility(View.GONE);
                                Toast.makeText(this, "Error deleting book: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
