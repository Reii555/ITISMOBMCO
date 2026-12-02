package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.os.Bundle;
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
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookList;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;

import java.util.ArrayList;
import java.util.List;

public class CreateListDialogFragment extends BottomSheetDialogFragment {

    public interface OnListCreatedListener {
        void onListCreated();
    }

    private OnListCreatedListener listener;
    private BookRepository bookRepository;

    private final List<BookList.BookSummary> selectedSummaries = new ArrayList<>();
    private SelectedBooksAdapter selectedBooksAdapter;

    private RecyclerView rvSelectedBooks;
    private TextView tvNoBooksInList;

    public void setOnListCreatedListener(OnListCreatedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_create_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        bookRepository = new BookRepository(OpenLibraryClient.getInstance(requireContext()));

        EditText etTitle = view.findViewById(R.id.etListTitle);
        EditText etDescription = view.findViewById(R.id.etListDescription);
        EditText etTags = view.findViewById(R.id.etListTags);
        Button btnAddBooks = view.findViewById(R.id.btnAddBooksFromSearch);
        Button btnSave = view.findViewById(R.id.btnSaveList);
        Button btnCancel = view.findViewById(R.id.btnCancelList);

        rvSelectedBooks = view.findViewById(R.id.rvSelectedBooks);
        tvNoBooksInList = view.findViewById(R.id.tvNoBooksInList);

        selectedBooksAdapter = new SelectedBooksAdapter(selectedSummaries, summary -> {
            selectedSummaries.remove(summary);
            updateSelectedBooksUi();
        });

        if (rvSelectedBooks != null) {
            rvSelectedBooks.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
            rvSelectedBooks.setAdapter(selectedBooksAdapter);
        }

        if (btnAddBooks != null) {
            btnAddBooks.setOnClickListener(v -> {
                BookSearchSelectDialogFragment searchDialog = new BookSearchSelectDialogFragment();
                searchDialog.setAlreadyAddedBookIds(selectedSummaries);
                searchDialog.setOnBookSelectedListener(summary -> {
                    selectedSummaries.add(summary);
                    updateSelectedBooksUi();
                });
                searchDialog.show(getChildFragmentManager(), "BookSearchSelectDialog");
            });
        }

        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> dismiss());
        }

        if (btnSave != null) {
            btnSave.setOnClickListener(v -> {
                String title = etTitle != null ? etTitle.getText().toString().trim() : "";
                String description = etDescription != null ? etDescription.getText().toString().trim() : "";
                String tagsStr = etTags != null ? etTags.getText().toString().trim() : "";

                if (title.isEmpty()) {
                    Toast.makeText(requireContext(), "Please enter a list title", Toast.LENGTH_SHORT).show();
                    return;
                }

                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                String userId = user != null ? user.getUid() : "anonymous";

                List<String> tags = new ArrayList<>();
                if (!tagsStr.isEmpty()) {
                    String[] split = tagsStr.split(",");
                    for (String t : split) {
                        if (!t.trim().isEmpty()) {
                            tags.add(t.trim());
                        }
                    }
                }

                BookList list = new BookList(
                        userId,
                        title,
                        description,
                        tags,
                        selectedSummaries
                );

                btnSave.setEnabled(false);
                bookRepository.saveBookList(list, new BookRepository.ResultCallback<BookList>() {
                    @Override
                    public void onSuccess(BookList savedList) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(), "List created successfully!", Toast.LENGTH_SHORT).show();
                        if (listener != null) {
                            listener.onListCreated();
                        }
                        dismiss();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        btnSave.setEnabled(true);
                        Toast.makeText(requireContext(), "Error saving list: " + message, Toast.LENGTH_SHORT).show();
                    }
                });
            });
        }
    }

    private void updateSelectedBooksUi() {
        if (selectedSummaries.isEmpty()) {
            if (tvNoBooksInList != null) tvNoBooksInList.setVisibility(View.VISIBLE);
            if (rvSelectedBooks != null) rvSelectedBooks.setVisibility(View.GONE);
        } else {
            if (tvNoBooksInList != null) tvNoBooksInList.setVisibility(View.GONE);
            if (rvSelectedBooks != null) rvSelectedBooks.setVisibility(View.VISIBLE);
            if (selectedBooksAdapter != null) selectedBooksAdapter.notifyDataSetChanged();
        }
    }

    // Selected Books Adapter
    private static class SelectedBooksAdapter extends RecyclerView.Adapter<SelectedBooksAdapter.VH> {
        public interface OnRemoveClickListener {
            void onRemoveClick(BookList.BookSummary summary);
        }

        private final List<BookList.BookSummary> items;
        private final OnRemoveClickListener removeListener;

        public SelectedBooksAdapter(List<BookList.BookSummary> items, OnRemoveClickListener removeListener) {
            this.items = items;
            this.removeListener = removeListener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_book_popular, parent, false);
            return new VH(view);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            BookList.BookSummary summary = items.get(position);
            if (summary.coverImage != null && !summary.coverImage.isEmpty()) {
                Glide.with(holder.itemView.getContext())
                        .load(summary.coverImage)
                        .placeholder(R.drawable.the_maze_runner)
                        .into(holder.coverIv);
            } else {
                holder.coverIv.setImageResource(R.drawable.the_maze_runner);
            }

            holder.itemView.setOnClickListener(v -> {
                if (removeListener != null) {
                    removeListener.onRemoveClick(summary);
                }
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            ImageView coverIv;

            VH(@NonNull View itemView) {
                super(itemView);
                coverIv = itemView.findViewById(R.id.bookCoverIv);
            }
        }
    }
}
