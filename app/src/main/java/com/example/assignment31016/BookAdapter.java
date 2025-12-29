package com.example.assignment31016;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class BookAdapter extends RecyclerView.Adapter<BookAdapter.BookViewHolder> {

    private final List<Book> bookList;
    private final OnBookClickListener updateListener;
    private final OnBookClickListener deleteListener;

    public interface OnBookClickListener {
        void onClick(Book book);
    }

    public BookAdapter(List<Book> bookList, OnBookClickListener updateListener,
                       OnBookClickListener deleteListener) {
        this.bookList = bookList;
        this.updateListener = updateListener;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public BookViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_book, parent, false);
        return new BookViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BookViewHolder holder, int position) {
        Book book = bookList.get(position);

        holder.tvTitle.setText(book.getTitle());
        holder.tvAuthor.setText("Author: " + book.getAuthor());
        holder.tvIsbn.setText("ISBN: " + book.getIsbn());
        holder.tvYear.setText("Year: " + book.getPublicationYear());

        holder.btnUpdate.setOnClickListener(v -> {
            if (updateListener != null) {
                updateListener.onClick(book);
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onClick(book);
            }
        });
    }

    @Override
    public int getItemCount() {
        return bookList.size();
    }

    public static class BookViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvAuthor, tvIsbn, tvYear;
        Button btnUpdate, btnDelete;

        public BookViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvBookTitle);
            tvAuthor = itemView.findViewById(R.id.tvBookAuthor);
            tvIsbn = itemView.findViewById(R.id.tvBookIsbn);
            tvYear = itemView.findViewById(R.id.tvBookYear);
            btnUpdate = itemView.findViewById(R.id.btnUpdateBook);
            btnDelete = itemView.findViewById(R.id.btnDeleteBook);
        }
    }
}
