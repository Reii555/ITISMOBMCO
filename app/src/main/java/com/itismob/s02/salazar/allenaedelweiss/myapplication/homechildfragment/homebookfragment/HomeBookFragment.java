package com.itismob.s02.salazar.allenaedelweiss.myapplication.homechildfragment.homebookfragment;

import android.os.Bundle;
import android.view.GestureDetector;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.models.Book;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.BookInformationFragment;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.HomeActivity;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.R;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookReview;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.ReadProgress;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class HomeBookFragment extends Fragment {

    private RecyclerView rvFeatured;
    private RecyclerView rvContinue;
    private RecyclerView rvFromFriends;

    private LinearLayout layoutContinueSection;
    private LinearLayout layoutRecentSection;

    private BookRepository bookRepository;

    public HomeBookFragment() {
        // Required empty public constructor
    }

    public static HomeBookFragment newInstance() {
        return new HomeBookFragment();
    }

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_home_book,
                container,
                false);
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        bookRepository = new BookRepository(OpenLibraryClient.getInstance(requireContext()));

        rvFeatured = view.findViewById(R.id.rvFeatured);
        rvContinue = view.findViewById(R.id.rvContinue);
        rvFromFriends = view.findViewById(R.id.rvFromFriends);

        layoutContinueSection = view.findViewById(R.id.layoutContinueSection);
        layoutRecentSection = view.findViewById(R.id.layoutRecentSection);

        // 1. Featured Reads (Open Library API + 30-day OkHttp Disk Cache)
        loadFeaturedReads();

        // 2. Continue Reading (Personal shelf from Firestore)
        loadContinueReadingShelf();

        // 3. Community Activity (Global review feed from Firestore)
        loadCommunityActivity();
    }

    private void loadFeaturedReads() {
        bookRepository.getFeaturedBooks(new BookRepository.ResultCallback<List<Book>>() {
            @Override
            public void onSuccess(List<Book> books) {
                if (!isAdded()) return;

                if (books != null && !books.isEmpty()) {
                    if (rvFeatured != null) {
                        rvFeatured.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
                        rvFeatured.setAdapter(new MyBookRecyclerViewAdapter(books, false));
                        setupBookClickListener(rvFeatured, books);
                    }
                }
            }

            @Override
            public void onError(String message) {
                // Keep default or fallback gracefully
            }
        });
    }

    private void loadContinueReadingShelf() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) return;

        bookRepository.getUserReadProgress(currentUser.getUid(), new BookRepository.ResultCallback<List<ReadProgress>>() {
            @Override
            public void onSuccess(List<ReadProgress> progressList) {
                if (!isAdded()) return;

                if (progressList != null && !progressList.isEmpty()) {
                    List<Book> continueBooks = new ArrayList<>();
                    for (ReadProgress rp : progressList) {
                        continueBooks.add(new Book(
                                null,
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

                    if (!continueBooks.isEmpty() && layoutContinueSection != null) {
                        layoutContinueSection.setVisibility(View.VISIBLE);
                        if (rvContinue != null) {
                            rvContinue.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
                            rvContinue.setAdapter(new MyBookRecyclerViewAdapter(continueBooks, true));
                            setupBookClickListener(rvContinue, continueBooks);
                        }
                    } else if (layoutContinueSection != null) {
                        layoutContinueSection.setVisibility(View.GONE);
                    }
                } else if (layoutContinueSection != null) {
                    layoutContinueSection.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                if (layoutContinueSection != null) {
                    layoutContinueSection.setVisibility(View.GONE);
                }
            }
        });
    }

    private void loadCommunityActivity() {
        bookRepository.getDashboardFeed(new BookRepository.ResultCallback<List<BookReview>>() {
            @Override
            public void onSuccess(List<BookReview> firestoreReviews) {
                if (!isAdded()) return;

                if (firestoreReviews != null && !firestoreReviews.isEmpty()) {
                    List<Book> recentBooks = new ArrayList<>();
                    Set<String> seenTitles = new HashSet<>();

                    for (BookReview br : firestoreReviews) {
                        String title = br.bookTitle != null ? br.bookTitle : "Untitled";
                        if (!seenTitles.contains(title)) {
                            seenTitles.add(title);
                            recentBooks.add(new Book(
                                    null,
                                    title,
                                    br.bookAuthor != null ? br.bookAuthor : "Unknown Author",
                                    br.reviewTxt != null ? br.reviewTxt : "",
                                    "General",
                                    2020,
                                    br.noLikes,
                                    br.stars,
                                    R.drawable.the_maze_runner,
                                    br.coverImage
                            ));
                        }
                    }

                    if (!recentBooks.isEmpty() && layoutRecentSection != null) {
                        layoutRecentSection.setVisibility(View.VISIBLE);
                        if (rvFromFriends != null) {
                            rvFromFriends.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
                            rvFromFriends.setAdapter(new MyBookRecyclerViewAdapter(recentBooks, true));
                            setupBookClickListener(rvFromFriends, recentBooks);
                        }
                    } else if (layoutRecentSection != null) {
                        layoutRecentSection.setVisibility(View.GONE);
                    }
                } else if (layoutRecentSection != null) {
                    layoutRecentSection.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                if (layoutRecentSection != null) {
                    layoutRecentSection.setVisibility(View.GONE);
                }
            }
        });
    }

    private void setupBookClickListener(
            RecyclerView recyclerView,
            List<Book> books) {

        GestureDetector gestureDetector =
                new GestureDetector(
                        requireContext(),
                        new GestureDetector.SimpleOnGestureListener() {

                            @Override
                            public boolean onSingleTapUp(
                                    MotionEvent e) {
                                return true;
                            }
                        });

        recyclerView.addOnItemTouchListener(
                new RecyclerView.SimpleOnItemTouchListener() {

                    @Override
                    public boolean onInterceptTouchEvent(
                            @NonNull RecyclerView rv,
                            @NonNull MotionEvent e) {

                        View child = rv.findChildViewUnder(
                                e.getX(), e.getY());

                        if (child != null &&
                                gestureDetector.onTouchEvent(e)) {

                            int position =
                                    rv.getChildAdapterPosition(child);

                            if (position != RecyclerView.NO_POSITION) {
                                openBookInformation(
                                        books.get(position));
                            }

                            return true;
                        }

                        return false;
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
