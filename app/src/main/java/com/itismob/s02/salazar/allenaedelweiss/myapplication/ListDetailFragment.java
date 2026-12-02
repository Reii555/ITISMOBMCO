package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookList;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.homechildfragment.homebookfragment.MyBookRecyclerViewAdapter;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.models.Book;

import java.util.ArrayList;
import java.util.List;

public class ListDetailFragment extends Fragment {

    private UserList currentList;
    private MyBookRecyclerViewAdapter posterAdapter;
    private RecyclerView rvPosters;
    private TextView tvNoBooks;
    private ImageView ivBackdrop;
    private BookRepository bookRepository;

    public ListDetailFragment() {
        // Required empty public constructor
    }

    public static ListDetailFragment newInstance(UserList userList) {
        ListDetailFragment fragment = new ListDetailFragment();
        Bundle args = new Bundle();
        args.putSerializable("userList", userList);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        bookRepository = new BookRepository(OpenLibraryClient.getInstance(requireContext()));

        if (getArguments() != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                currentList = getArguments().getSerializable("userList", UserList.class);
            } else {
                currentList = (UserList) getArguments().getSerializable("userList");
            }
        }

        if (currentList == null) {
            return;
        }

        ivBackdrop = view.findViewById(R.id.ivBackdrop);
        ShapeableImageView ivAuthorAvatar = view.findViewById(R.id.ivAuthorAvatar);
        TextView tvAuthorName = view.findViewById(R.id.tvAuthorName);
        TextView tvTitle = view.findViewById(R.id.tvListDetailTitle);
        TextView tvDescription = view.findViewById(R.id.tvListDetailDescription);
        TextView tvCredit = view.findViewById(R.id.tvListDetailCredit);
        TextView tvLikes = view.findViewById(R.id.tvListDetailLikes);
        LinearLayout llTagsContainer = view.findViewById(R.id.llTagsContainer);
        Button btnAddBooks = view.findViewById(R.id.btnAddBooksToDetailList);
        tvNoBooks = view.findViewById(R.id.tvListDetailNoBooks);
        rvPosters = view.findViewById(R.id.rvListPosters);

        // Populate header & author details
        if (tvTitle != null) tvTitle.setText(currentList.getTitle());
        if (tvAuthorName != null) tvAuthorName.setText(currentList.getUsername());
        if (tvDescription != null) tvDescription.setText(currentList.getDescription());
        if (tvCredit != null) tvCredit.setText(currentList.getCredit());
        if (tvLikes != null) tvLikes.setText("♥  " + currentList.getLikes() + " likes");

        if (ivAuthorAvatar != null) {
            if (currentList.getAvatarResId() != 0) {
                ivAuthorAvatar.setImageResource(currentList.getAvatarResId());
            } else {
                ivAuthorAvatar.setImageResource(R.drawable.otherpfp);
            }
        }

        updateBackdrop();

        // Populate tags dynamically
        if (llTagsContainer != null && currentList.getTags() != null) {
            llTagsContainer.removeAllViews();
            for (String tag : currentList.getTags()) {
                MaterialCardView card = new MaterialCardView(requireContext());
                LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                cardParams.setMargins(0, 0, 16, 0);
                card.setLayoutParams(cardParams);
                card.setCardBackgroundColor(0xFF2C3440);
                card.setRadius(8f);
                card.setStrokeWidth(0);

                TextView tvTag = new TextView(requireContext());
                tvTag.setText(tag);
                tvTag.setTextColor(0xFF99AABB);
                tvTag.setTextSize(12f);
                tvTag.setPadding(20, 10, 20, 10);

                card.addView(tvTag);
                llTagsContainer.addView(card);
            }
        }

        // Add Books Button Listener
        if (btnAddBooks != null) {
            btnAddBooks.setOnClickListener(v -> openBookSearchSelectionDialog());
        }

        // Render 3-column posters grid
        renderPostersGrid();
    }

    private void openBookSearchSelectionDialog() {
        BookSearchSelectDialogFragment searchDialog = new BookSearchSelectDialogFragment();

        List<BookList.BookSummary> existingSummaries = new ArrayList<>();
        if (currentList.getBooks() != null) {
            for (Book b : currentList.getBooks()) {
                existingSummaries.add(new BookList.BookSummary(
                        b.getBookId() != null ? b.getBookId() : b.getTitle(),
                        b.getTitle(),
                        b.getAuthor(),
                        b.getCoverUrl()
                ));
            }
        }
        searchDialog.setAlreadyAddedBookIds(existingSummaries);

        searchDialog.setOnBookSelectedListener(summary -> {
            Book newBook = new Book(
                    summary.bookId,
                    summary.title,
                    summary.author,
                    "",
                    "General",
                    2020,
                    1000,
                    0f,
                    R.drawable.the_maze_runner,
                    summary.coverImage
            );

            if (currentList.getBooks() == null) {
                // Initialize if empty
                currentList = new UserList(
                        currentList.getTitle(),
                        currentList.getUsername(),
                        currentList.getAvatarResId(),
                        currentList.getDescription(),
                        currentList.getCredit(),
                        new ArrayList<>(),
                        currentList.getLikes(),
                        currentList.getTags()
                );
            }

            currentList.getBooks().add(newBook);
            updateBackdrop();
            renderPostersGrid();
            saveListToFirestore();
        });

        searchDialog.show(getChildFragmentManager(), "BookSearchSelectDialog");
    }

    private void updateBackdrop() {
        if (ivBackdrop != null && currentList.getBooks() != null && !currentList.getBooks().isEmpty()) {
            Book firstBook = currentList.getBooks().get(0);
            if (firstBook.getCoverUrl() != null && !firstBook.getCoverUrl().isEmpty()) {
                com.bumptech.glide.Glide.with(this)
                        .load(firstBook.getCoverUrl())
                        .placeholder(R.drawable.the_maze_runner)
                        .into(ivBackdrop);
            } else if (firstBook.getImageResId() != 0) {
                ivBackdrop.setImageResource(firstBook.getImageResId());
            }
        }
    }

    private void renderPostersGrid() {
        List<Book> books = currentList.getBooks();
        if (books == null || books.isEmpty()) {
            if (tvNoBooks != null) tvNoBooks.setVisibility(View.VISIBLE);
            if (rvPosters != null) rvPosters.setVisibility(View.GONE);
        } else {
            if (tvNoBooks != null) tvNoBooks.setVisibility(View.GONE);
            if (rvPosters != null) {
                rvPosters.setVisibility(View.VISIBLE);
                rvPosters.setLayoutManager(new GridLayoutManager(requireContext(), 3));
                rvPosters.setNestedScrollingEnabled(false);
                posterAdapter = new MyBookRecyclerViewAdapter(books, false, this::openBookInformation);
                rvPosters.setAdapter(posterAdapter);
            }
        }
    }

    private void saveListToFirestore() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String userId = user != null ? user.getUid() : "anonymous";

        List<BookList.BookSummary> summaries = new ArrayList<>();
        if (currentList.getBooks() != null) {
            for (Book b : currentList.getBooks()) {
                String id = b.getBookId() != null ? b.getBookId() : b.getTitle().toLowerCase().replaceAll("[^a-z0-9]", "_");
                summaries.add(new BookList.BookSummary(id, b.getTitle(), b.getAuthor(), b.getCoverUrl()));
            }
        }

        BookList list = new BookList(
                userId,
                currentList.getTitle(),
                currentList.getDescription(),
                currentList.getTags(),
                summaries
        );

        bookRepository.saveBookList(list, new BookRepository.ResultCallback<BookList>() {
            @Override
            public void onSuccess(BookList data) {
                if (isAdded()) {
                    Toast.makeText(requireContext(), "List updated with new book!", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    private void openBookInformation(Book book) {
        Bundle bundle = new Bundle();
        bundle.putString("title", book.getTitle());
        bundle.putString("author", book.getAuthor());
        bundle.putString("description", book.getDescription());
        bundle.putString("genre", book.getGenre());
        bundle.putInt("releaseYear", book.getReleaseYear());
        bundle.putInt("popularity", book.getPopularity());
        bundle.putFloat("rating", book.getRating());
        bundle.putInt("imageResId", book.getImageResId());
        if (book.getCoverUrl() != null) {
            bundle.putString("coverUrl", book.getCoverUrl());
        }

        BookInformationFragment fragment = new BookInformationFragment();
        fragment.setArguments(bundle);

        if (getActivity() instanceof HomeActivity) {
            ((HomeActivity) getActivity()).navigateFragment(fragment, true);
        } else {
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.homeChildFragment, fragment)
                    .addToBackStack(null)
                    .commit();
        }
    }
}
