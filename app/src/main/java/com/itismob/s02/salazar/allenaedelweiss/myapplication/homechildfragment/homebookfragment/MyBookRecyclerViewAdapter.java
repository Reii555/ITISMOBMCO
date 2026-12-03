package com.itismob.s02.salazar.allenaedelweiss.myapplication.homechildfragment.homebookfragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.models.Book;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.R;

import java.util.List;

public class MyBookRecyclerViewAdapter extends RecyclerView.Adapter<MyBookRecyclerViewAdapter.ViewHolder> {

    private final List<Book> books;
    private final boolean isFromFriends;
    private final OnBookClickListener listener;
    private OnBookRemoveClickListener removeListener;
    private OnBookLongClickListener longClickListener;
    private boolean isEditMode = false;

    public interface OnBookClickListener {
        void onBookClick(Book book);
    }

    public interface OnBookRemoveClickListener {
        void onBookRemove(Book book, int position);
    }

    public interface OnBookLongClickListener {
        void onBookLongClick(Book book, int position);
    }

    public MyBookRecyclerViewAdapter(List<Book> books) {
        this(books, false, null);
    }

    public MyBookRecyclerViewAdapter(List<Book> books, boolean isFromFriends) {
        this(books, isFromFriends, null);
    }

    public MyBookRecyclerViewAdapter(
            List<Book> books,
            boolean isFromFriends,
            OnBookClickListener listener) {

        this.books = books;
        this.isFromFriends = isFromFriends;
        this.listener = listener;
    }

    public void setEditMode(boolean editMode) {
        this.isEditMode = editMode;
        notifyDataSetChanged();
    }

    public boolean isEditMode() {
        return isEditMode;
    }

    public void setOnBookRemoveClickListener(OnBookRemoveClickListener removeListener) {
        this.removeListener = removeListener;
    }

    public void setOnBookLongClickListener(OnBookLongClickListener longClickListener) {
        this.longClickListener = longClickListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        int layoutRes = isFromFriends
                ? R.layout.item_book_friends
                : R.layout.item_book_popular;

        View view = LayoutInflater.from(parent.getContext())
                .inflate(layoutRes, parent, false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull final ViewHolder holder, int position) {

        Book book = books.get(position);

        if (holder.bookCoverIv != null) {
            if (book.getCoverUrl() != null && !book.getCoverUrl().isEmpty()) {
                Glide.with(holder.itemView.getContext())
                        .load(book.getCoverUrl())
                        .placeholder(R.drawable.the_maze_runner)
                        .into(holder.bookCoverIv);
            } else if (book.getImageResId() != 0) {
                holder.bookCoverIv.setImageResource(book.getImageResId());
            }
        }

        if (isFromFriends && holder.friendRatingTv != null) {

            int stars = Math.round(book.getRating());

            StringBuilder sb = new StringBuilder();

            for (int i = 0; i < stars && i < 5; i++) {
                sb.append("★");
            }

            holder.friendRatingTv.setText(sb.toString());
        }

        if (holder.btnRemoveBook != null) {
            holder.btnRemoveBook.setVisibility(isEditMode ? View.VISIBLE : View.GONE);
            holder.btnRemoveBook.setOnClickListener(v -> {
                int pos = holder.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && removeListener != null) {
                    removeListener.onBookRemove(book, pos);
                }
            });
        }

        // Book click listener
        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (isEditMode && removeListener != null) {
                if (pos != RecyclerView.NO_POSITION) {
                    removeListener.onBookRemove(book, pos);
                }
            } else if (listener != null) {
                listener.onBookClick(book);
            }
        });

        // Book long click listener
        holder.itemView.setOnLongClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && longClickListener != null) {
                longClickListener.onBookLongClick(book, pos);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return books.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        public final ImageView bookCoverIv;
        public final ImageView friendAvatarIv;
        public final TextView friendRatingTv;
        public final View btnRemoveBook;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            bookCoverIv = itemView.findViewById(R.id.bookCoverIv);
            friendAvatarIv = itemView.findViewById(R.id.friendAvatarIv);
            friendRatingTv = itemView.findViewById(R.id.friendRatingTv);
            btnRemoveBook = itemView.findViewById(R.id.btnRemoveBook);
        }
    }
}
