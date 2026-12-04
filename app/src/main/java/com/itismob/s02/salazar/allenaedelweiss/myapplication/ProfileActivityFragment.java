package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookReview;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.ReadProgress;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.models.Book;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ProfileActivityFragment extends Fragment {

    public ProfileActivityFragment() {
        // Required empty constructor
    }

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_profile_activity,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        BookRepository bookRepository = new BookRepository(OpenLibraryClient.getInstance(requireContext()));
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        RecyclerView continueReading = view.findViewById(R.id.continueReadingActivityRecyclerView);
        RecyclerView recentReviews = view.findViewById(R.id.recentReviewsActivityRecyclerView);

        // CONTINUE READING
        if (continueReading != null) {
            continueReading.setNestedScrollingEnabled(false);
            continueReading.setLayoutManager(new GridLayoutManager(requireContext(), 4));

            if (currentUser != null) {
                bookRepository.getUserReadProgress(currentUser.getUid(), new BookRepository.ResultCallback<List<ReadProgress>>() {
                    @Override
                    public void onSuccess(List<ReadProgress> progressList) {
                        if (!isAdded()) return;
                        List<Book> books = new ArrayList<>();
                        if (progressList != null) {
                            for (ReadProgress rp : progressList) {
                                books.add(new Book(
                                        rp.bookId,
                                        rp.bookTitle != null ? rp.bookTitle : "Untitled",
                                        rp.bookAuthor != null ? rp.bookAuthor : "Unknown Author",
                                        "",
                                        "General",
                                        2020,
                                        1000,
                                        0f,
                                        R.drawable.the_maze_runner,
                                        rp.coverImage
                                ));
                            }
                        }
                        continueReading.setAdapter(new BookAdapter(books, ProfileActivityFragment.this::openRateFragment));
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        continueReading.setAdapter(new BookAdapter(new ArrayList<>(), ProfileActivityFragment.this::openRateFragment));
                    }
                });
            } else {
                continueReading.setAdapter(new BookAdapter(new ArrayList<>(), this::openRateFragment));
            }
        }

        // RECENT REVIEWS
        if (recentReviews != null) {
            recentReviews.setNestedScrollingEnabled(false);
            recentReviews.setLayoutManager(new LinearLayoutManager(requireContext()));

            if (currentUser != null) {
                bookRepository.getUserReviews(currentUser.getUid(), new BookRepository.ResultCallback<List<BookReview>>() {
                    @Override
                    public void onSuccess(List<BookReview> firestoreReviews) {
                        if (!isAdded()) return;
                        List<Review> reviews = new ArrayList<>();
                        if (firestoreReviews != null) {
                            SimpleDateFormat sdf = new SimpleDateFormat("MMMM d, yyyy", Locale.US);
                            for (BookReview br : firestoreReviews) {
                                String dateStr = br.dateReviewed != null ? sdf.format(br.dateReviewed.toDate()) : "Recently";
                                Review r = new Review(
                                        dateStr,
                                        br.bookTitle != null ? br.bookTitle : "Untitled",
                                        br.stars,
                                        br.reviewTxt != null ? br.reviewTxt : "",
                                        br.noLikes,
                                        R.drawable.the_maze_runner,
                                        br.username != null ? br.username : "me",
                                        R.drawable.profile,
                                        br.coverImage
                                );
                                r.setReviewId(br.reviewId);
                                reviews.add(r);
                            }
                        }
                        recentReviews.setAdapter(new ReviewAdapter(reviews));
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        recentReviews.setAdapter(new ReviewAdapter(new ArrayList<>()));
                    }
                });
            } else {
                recentReviews.setAdapter(new ReviewAdapter(new ArrayList<>()));
            }
        }
    }

    private void openRateFragment(Book book) {
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(
                        R.id.homeFragment,
                        RateFragment.newInstance(book)
                )
                .addToBackStack(null)
                .commit();
    }
}
