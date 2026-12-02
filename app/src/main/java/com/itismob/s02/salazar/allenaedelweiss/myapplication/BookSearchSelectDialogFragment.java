package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookList;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.SearchResponse;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class BookSearchSelectDialogFragment extends BottomSheetDialogFragment {

    public interface OnBookSelectedListener {
        void onBookSelected(BookList.BookSummary bookSummary);
    }

    private OnBookSelectedListener listener;
    private BookRepository bookRepository;
    private BookSelectAdapter adapter;

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;
    private final Set<String> addedBookIds = new HashSet<>();

    public void setOnBookSelectedListener(OnBookSelectedListener listener) {
        this.listener = listener;
    }

    public void setAlreadyAddedBookIds(List<BookList.BookSummary> existingSummaries) {
        if (existingSummaries != null) {
            for (BookList.BookSummary bs : existingSummaries) {
                if (bs.bookId != null) {
                    addedBookIds.add(bs.bookId);
                }
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_select_books_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        bookRepository = new BookRepository(OpenLibraryClient.getInstance(requireContext()));

        EditText etSearch = view.findViewById(R.id.etSearchBookSelect);
        RecyclerView rvResults = view.findViewById(R.id.rvSearchBookResults);
        Button btnDone = view.findViewById(R.id.btnDoneBookSelect);

        if (btnDone != null) {
            btnDone.setOnClickListener(v -> dismiss());
        }

        adapter = new BookSelectAdapter(new ArrayList<>(), addedBookIds, summary -> {
            addedBookIds.add(summary.bookId);
            if (listener != null) {
                listener.onBookSelected(summary);
            }
            Toast.makeText(requireContext(), "Added: " + summary.title, Toast.LENGTH_SHORT).show();
            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }
        });

        if (rvResults != null) {
            rvResults.setLayoutManager(new LinearLayoutManager(requireContext()));
            rvResults.setAdapter(adapter);
        }

        if (etSearch != null) {
            etSearch.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    String query = s.toString().trim();
                    if (searchRunnable != null) {
                        searchHandler.removeCallbacks(searchRunnable);
                    }
                    if (query.length() >= 2) {
                        searchRunnable = () -> performSearch(query);
                        searchHandler.postDelayed(searchRunnable, 400);
                    } else {
                        if (adapter != null) adapter.updateData(new ArrayList<>());
                    }
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }
    }

    private void performSearch(String query) {
        bookRepository.searchBooks(query, new BookRepository.ResultCallback<List<SearchResponse.BookSearchDoc>>() {
            @Override
            public void onSuccess(List<SearchResponse.BookSearchDoc> docs) {
                if (!isAdded()) return;

                List<BookList.BookSummary> summaries = new ArrayList<>();
                for (SearchResponse.BookSearchDoc doc : docs) {
                    String bookId = doc.getWorkId();
                    if (bookId.isEmpty()) bookId = doc.title != null ? doc.title.toLowerCase().replaceAll("[^a-z0-9]", "_") : "book";
                    String title = doc.title != null ? doc.title : "Untitled";
                    String author = doc.getPrimaryAuthor();
                    String coverUrl = doc.buildCoverUrl("M");

                    summaries.add(new BookList.BookSummary(bookId, title, author, coverUrl));
                }

                if (adapter != null) {
                    adapter.updateData(summaries);
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Search error: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (searchRunnable != null) {
            searchHandler.removeCallbacks(searchRunnable);
        }
    }

    // Inner Adapter for Search Select Rows
    private static class BookSelectAdapter extends RecyclerView.Adapter<BookSelectAdapter.VH> {
        public interface OnAddClickListener {
            void onAddClick(BookList.BookSummary summary);
        }

        private final List<BookList.BookSummary> items = new ArrayList<>();
        private final Set<String> addedIds;
        private final OnAddClickListener listener;

        public BookSelectAdapter(List<BookList.BookSummary> initialItems, Set<String> addedIds, OnAddClickListener listener) {
            if (initialItems != null) this.items.addAll(initialItems);
            this.addedIds = addedIds;
            this.listener = listener;
        }

        public void updateData(List<BookList.BookSummary> newItems) {
            this.items.clear();
            if (newItems != null) this.items.addAll(newItems);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_book_search, parent, false);
            return new VH(view);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            BookList.BookSummary summary = items.get(position);
            holder.titleTv.setText(summary.title);
            holder.authorTv.setText(summary.author);
            holder.descriptionTv.setText(addedIds.contains(summary.bookId) ? "✓ Added to List" : "Tap row to add to list");

            if (summary.coverImage != null && !summary.coverImage.isEmpty()) {
                Glide.with(holder.itemView.getContext())
                        .load(summary.coverImage)
                        .placeholder(R.drawable.the_maze_runner)
                        .into(holder.coverIv);
            } else {
                holder.coverIv.setImageResource(R.drawable.the_maze_runner);
            }

            holder.itemView.setOnClickListener(v -> {
                if (!addedIds.contains(summary.bookId) && listener != null) {
                    listener.onAddClick(summary);
                }
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            ImageView coverIv;
            TextView titleTv, authorTv, descriptionTv;

            VH(@NonNull View itemView) {
                super(itemView);
                coverIv = itemView.findViewById(R.id.bookCoverIv);
                titleTv = itemView.findViewById(R.id.bookTitleTv);
                authorTv = itemView.findViewById(R.id.bookAuthorTv);
                descriptionTv = itemView.findViewById(R.id.bookDescriptionTv);
            }
        }
    }
}
