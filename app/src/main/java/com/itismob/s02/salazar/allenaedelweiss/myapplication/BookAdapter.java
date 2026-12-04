package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.models.Book;

import java.util.List;
import java.util.Locale;

public class BookAdapter extends RecyclerView.Adapter<BookAdapter.BookViewHolder> {

    private final List<Book> books;
    private final OnBookClickListener listener;

    public interface OnBookClickListener {
        void onBookClick(Book book);
    }

    public BookAdapter(List<Book> books, OnBookClickListener listener) {
        this.books = books;
        this.listener = listener;
    }

    public BookAdapter(List<Book> books) {
        this(books, null);
    }

    @NonNull
    @Override
    public BookViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_book, parent, false);

        return new BookViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull BookViewHolder holder, int position) {

        Book book = books.get(position);

        if (holder.title != null) holder.title.setText(book.getTitle());
        if (holder.author != null) holder.author.setText(book.getAuthor());

        if (holder.rating != null) {
            if (book.getRating() > 0) {
                holder.rating.setText(String.format(Locale.US, "%.2f", book.getRating()));
            } else {
                holder.rating.setText("5.00");
            }
        }

        if (holder.cover != null) {
            if (book.getCoverUrl() != null && !book.getCoverUrl().isEmpty()) {
                Glide.with(holder.itemView.getContext())
                        .load(book.getCoverUrl())
                        .placeholder(R.drawable.the_maze_runner)
                        .into(holder.cover);
            } else if (book.getImageResId() != 0) {
                holder.cover.setImageResource(book.getImageResId());
            } else {
                holder.cover.setImageResource(R.drawable.the_maze_runner);
            }
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onBookClick(book);
            }
        });
    }

    @Override
    public int getItemCount() {
        return books != null ? books.size() : 0;
    }

    static class BookViewHolder extends RecyclerView.ViewHolder {

        ImageView cover;
        TextView title, author, rating;

        BookViewHolder(@NonNull View itemView) {
            super(itemView);

            cover = itemView.findViewById(R.id.bookCoverIV);
            title = itemView.findViewById(R.id.bookTitleTV);
            author = itemView.findViewById(R.id.bookAuthorTV);
            rating = itemView.findViewById(R.id.bookRatingTv);
        }
    }
}
