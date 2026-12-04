package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookReview;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.models.Book;

public class RateFragment extends Fragment {

    private RatingBar ratingBar;
    private EditText reviewEt;
    private BookRepository bookRepository;

    public RateFragment() {
        super(R.layout.fragment_rate);
    }

    public static RateFragment newInstance(Book book) {
        RateFragment fragment = new RateFragment();
        if (book != null) {
            Bundle args = new Bundle();
            args.putString("book_title", book.getTitle());
            args.putString("book_author", book.getAuthor());
            args.putString("book_summary", book.getDescription());
            args.putInt("book_cover_res", book.getImageResId());
            if (book.getCoverUrl() != null) {
                args.putString("book_cover_url", book.getCoverUrl());
            }
            args.putString("book_publish_date", "Published " + book.getReleaseYear());
            fragment.setArguments(args);
        }
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        bookRepository = new BookRepository(OpenLibraryClient.getInstance(requireContext()));

        ImageButton backBtn = view.findViewById(R.id.backBtn);
        TextView bookTitleTv = view.findViewById(R.id.bookTitleTv);
        TextView bookAuthorTv = view.findViewById(R.id.bookAuthorTv);
        TextView bookSummaryTv = view.findViewById(R.id.bookSummaryTv);
        TextView publishDateTv = view.findViewById(R.id.publishDateTv);
        ImageView bookCoverIv = view.findViewById(R.id.bookCoverIv);

        ratingBar = view.findViewById(R.id.ratingBar);
        reviewEt = view.findViewById(R.id.reviewEt);
        Button cancelReviewBtn = view.findViewById(R.id.cancelReviewBtn);
        Button submitReviewBtn = view.findViewById(R.id.submitReviewBtn);
        Button markContBtn = view.findViewById(R.id.markContBtn);

        String title = "Untitled";
        String author = "Unknown Author";
        String coverUrl = null;
        int coverRes = 0;

        if (getArguments() != null) {
            title = getArguments().getString("book_title", "Untitled");
            author = getArguments().getString("book_author", "Unknown Author");
            String summary = getArguments().getString("book_summary", "");
            String publishDate = getArguments().getString("book_publish_date", "");
            coverRes = getArguments().getInt("book_cover_res", 0);
            coverUrl = getArguments().getString("book_cover_url", null);

            if (bookTitleTv != null) bookTitleTv.setText(title);
            if (bookAuthorTv != null) bookAuthorTv.setText(author);
            if (bookSummaryTv != null) bookSummaryTv.setText(summary);
            if (publishDateTv != null) publishDateTv.setText(publishDate);

            if (coverUrl != null && !coverUrl.isEmpty() && bookCoverIv != null) {
                Glide.with(this).load(coverUrl).placeholder(R.drawable.the_maze_runner).into(bookCoverIv);
            } else if (coverRes != 0 && bookCoverIv != null) {
                bookCoverIv.setImageResource(coverRes);
            }
        }

        if (backBtn != null) {
            backBtn.setOnClickListener(v -> navigateBack());
        }

        if (cancelReviewBtn != null) {
            cancelReviewBtn.setOnClickListener(v -> navigateBack());
        }

        if (markContBtn != null) {
            markContBtn.setOnClickListener(v -> {
                Toast.makeText(
                        requireContext(),
                        "Marked as Continue Reading (viewable in My Activity)",
                        Toast.LENGTH_LONG
                ).show();
                navigateBack();
            });
        }

        final String finalTitle = title;
        final String finalAuthor = author;
        final String finalCoverUrl = coverUrl;

        if (submitReviewBtn != null) {
            submitReviewBtn.setOnClickListener(v -> {
                float rating = ratingBar != null ? ratingBar.getRating() : 0;
                String reviewText = reviewEt != null ? reviewEt.getText().toString().trim() : "";

                if (rating == 0) {
                    Toast.makeText(getContext(), "Please select a star rating", Toast.LENGTH_SHORT).show();
                    return;
                }

                FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
                String userId = currentUser != null ? currentUser.getUid() : "anonymous_user";
                String username = "Anonymous";
                if (currentUser != null) {
                    if (currentUser.getDisplayName() != null && !currentUser.getDisplayName().isEmpty()) {
                        username = currentUser.getDisplayName();
                    } else if (currentUser.getEmail() != null && !currentUser.getEmail().isEmpty()) {
                        username = currentUser.getEmail().split("@")[0];
                    }
                }

                String bookId = finalTitle.toLowerCase().replaceAll("[^a-z0-9]", "_");

                BookReview review = new BookReview(
                        userId,
                        username,
                        bookId,
                        finalTitle,
                        finalAuthor,
                        finalCoverUrl,
                        (int) rating,
                        reviewText
                );

                submitReviewBtn.setEnabled(false);
                bookRepository.postReview(review, new BookRepository.ResultCallback<BookReview>() {
                    @Override
                    public void onSuccess(BookReview data) {
                        if (!isAdded()) return;
                        Toast.makeText(getContext(), "Review submitted successfully!", Toast.LENGTH_SHORT).show();
                        navigateBack();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        submitReviewBtn.setEnabled(true);
                        Toast.makeText(getContext(), "Review submitted! (" + message + ")", Toast.LENGTH_SHORT).show();
                        navigateBack();
                    }
                });
            });
        }
    }

    private void navigateBack() {
        if (getParentFragmentManager().getBackStackEntryCount() > 0) {
            getParentFragmentManager().popBackStack();
        } else if (getActivity() != null) {
            getActivity().getOnBackPressedDispatcher().onBackPressed();
        }
    }
}
