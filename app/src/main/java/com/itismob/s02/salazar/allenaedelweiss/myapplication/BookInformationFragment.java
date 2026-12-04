package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookReview;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.homechildfragment.homereviewfragment.MyReviewRecyclerViewAdapter;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BookInformationFragment extends Fragment {

    private TextView bookTitleTv;
    private TextView bookAuthorTv;
    private TextView publishDateTv;
    private TextView genreTv;
    private TextView bookSummaryTv;
    private TextView ratingTv;
    private TextView popularityTv;

    private ImageView bookCoverIv;
    private ImageButton backBtn;
    private BookRepository bookRepository;

    public BookInformationFragment() {
        super(R.layout.fragment_book_info);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        bookRepository = new BookRepository(OpenLibraryClient.getInstance(requireContext()));

        // Initialize views
        bookTitleTv = view.findViewById(R.id.bookTitleTv);
        bookAuthorTv = view.findViewById(R.id.bookAuthorTv);
        publishDateTv = view.findViewById(R.id.publishDateTv);
        genreTv = view.findViewById(R.id.genreTv);
        bookSummaryTv = view.findViewById(R.id.bookSummaryTv);
        ratingTv = view.findViewById(R.id.ratingTv);
        popularityTv = view.findViewById(R.id.popularityTv);

        bookCoverIv = view.findViewById(R.id.bookCoverIv);
        backBtn = view.findViewById(R.id.backBtn);

        RecyclerView rvBookReviews = view.findViewById(R.id.rvBookReviews);
        TextView noReviewsTv = view.findViewById(R.id.noReviewsTv);

        // Retrieve selected book information
        Bundle args = getArguments();

        if (args != null) {

            String title = args.getString("title", "");
            String author = args.getString("author", "");
            String description = args.getString("description", "");
            String genre = args.getString("genre", "");

            int releaseYear = args.getInt("releaseYear");
            int popularity = args.getInt("popularity");
            float rating = args.getFloat("rating");
            int imageResId = args.getInt("imageResId");

            String coverUrl = args.getString("coverUrl", "");

            // Display book details
            bookTitleTv.setText(title);
            bookAuthorTv.setText("Author: " + author);

            publishDateTv.setText(
                    "Published: " + releaseYear);

            genreTv.setText("Genre: " + genre);

            // Display book summary
            bookSummaryTv.setText(description);

            // Display average rating
            ratingTv.setText(
                    String.format(
                            Locale.getDefault(),
                            "Average Rating: %.2f / 5",
                            rating));

            // Display popularity
            popularityTv.setText(
                    "Popularity: " + popularity);

            // Display book cover
            if (coverUrl != null && !coverUrl.isEmpty()) {
                Glide.with(this)
                        .load(coverUrl)
                        .placeholder(R.drawable.the_maze_runner)
                        .into(bookCoverIv);
            } else if (imageResId != 0) {
                bookCoverIv.setImageResource(imageResId);
            }

            // Fetch live Firestore reviews for this book
            String bookId = title.toLowerCase().replaceAll("[^a-z0-9]", "_");
            bookRepository.getReviewsForBook(bookId, new BookRepository.ResultCallback<List<BookReview>>() {
                @Override
                public void onSuccess(List<BookReview> firestoreReviews) {
                    if (!isAdded()) return;

                    if (firestoreReviews != null && !firestoreReviews.isEmpty()) {
                        float totalStars = 0;
                        for (BookReview br : firestoreReviews) {
                            totalStars += br.stars;
                        }
                        float calculatedAvg = totalStars / firestoreReviews.size();
                        if (ratingTv != null) {
                            ratingTv.setText(String.format(Locale.getDefault(), "Average Rating: %.2f / 5", calculatedAvg));
                        }

                        SimpleDateFormat sdf = new SimpleDateFormat("MMMM d, yyyy", Locale.US);
                        List<Review> convertedList = new ArrayList<>();
                        for (BookReview br : firestoreReviews) {
                            String dateStr = br.dateReviewed != null ? sdf.format(br.dateReviewed.toDate()) : "Recently";
                            Review r = new Review(
                                    dateStr,
                                    br.bookTitle != null ? br.bookTitle : title,
                                    br.stars,
                                    br.reviewTxt != null ? br.reviewTxt : "",
                                    br.noLikes,
                                    R.drawable.the_maze_runner,
                                    br.username != null ? br.username : "User",
                                    R.drawable.otherpfp,
                                    br.coverImage,
                                    br.bookAuthor != null ? br.bookAuthor : author
                            );
                            r.setReviewId(br.reviewId);
                            convertedList.add(r);
                        }

                        if (noReviewsTv != null) noReviewsTv.setVisibility(View.GONE);
                        if (rvBookReviews != null) {
                            rvBookReviews.setVisibility(View.VISIBLE);
                            rvBookReviews.setLayoutManager(new LinearLayoutManager(getContext()));
                            rvBookReviews.setNestedScrollingEnabled(false);
                            rvBookReviews.setAdapter(new MyReviewRecyclerViewAdapter(convertedList, R.layout.item_book_review, review -> {
                                int containerId = getId() != 0 ? getId() : R.id.homeFragment;
                                getParentFragmentManager()
                                        .beginTransaction()
                                        .replace(containerId, ReviewFragment.newInstance(review))
                                        .addToBackStack(null)
                                        .commit();
                            }));
                        }
                    } else {
                        showEmptyReviews(rvBookReviews, noReviewsTv);
                    }
                }

                @Override
                public void onError(String message) {
                    if (!isAdded()) return;
                    showEmptyReviews(rvBookReviews, noReviewsTv);
                }
            });
        }

        // Back button functionality
        backBtn.setOnClickListener(v -> {
            if (getParentFragmentManager().getBackStackEntryCount() > 0) {
                getParentFragmentManager().popBackStack();
            } else if (getActivity() != null) {
                getActivity().getOnBackPressedDispatcher().onBackPressed();
            }
        });
    }

    private void showEmptyReviews(RecyclerView rvBookReviews, TextView noReviewsTv) {
        if (noReviewsTv != null) noReviewsTv.setVisibility(View.VISIBLE);
        if (rvBookReviews != null) rvBookReviews.setVisibility(View.GONE);
    }
}
