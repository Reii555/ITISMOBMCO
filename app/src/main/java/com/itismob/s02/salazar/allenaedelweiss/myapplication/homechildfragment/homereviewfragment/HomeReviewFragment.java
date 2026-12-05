package com.itismob.s02.salazar.allenaedelweiss.myapplication.homechildfragment.homereviewfragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.HomeActivity;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.R;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.Review;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.ReviewFragment;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookReview;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class HomeReviewFragment extends Fragment {

    private MyReviewRecyclerViewAdapter friendsAdapter;
    private MyReviewRecyclerViewAdapter popularAdapter;
    private BookRepository bookRepository;

    private TextView noHomeReviewsTv;
    private NestedScrollView homeReviewScrollView;
    private LinearLayout stickyHeaderContainer;
    private TextView stickyHeaderTv;

    private RecyclerView rvFriends;
    private View popularHeader;
    private boolean hasFriendsSection = false;

    public HomeReviewFragment() {
        // Required empty public constructor
    }

    public static HomeReviewFragment newInstance() {
        return new HomeReviewFragment();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home_review, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        bookRepository = new BookRepository(OpenLibraryClient.getInstance(requireContext()));

        noHomeReviewsTv = view.findViewById(R.id.noHomeReviewsTv);
        homeReviewScrollView = view.findViewById(R.id.homeReviewScrollView);
        stickyHeaderContainer = view.findViewById(R.id.stickyHeaderContainer);
        stickyHeaderTv = view.findViewById(R.id.stickyHeaderTv);
        popularHeader = view.findViewById(R.id.popularThisWeekHeaderLayout);

        rvFriends = view.findViewById(R.id.homeReviewListFriendsRv);
        RecyclerView rvPopular = view.findViewById(R.id.homeReviewListPopularRv);

        friendsAdapter = new MyReviewRecyclerViewAdapter(new ArrayList<>(), R.layout.item_review_newfromfriends, review -> {
            if (getActivity() instanceof HomeActivity) {
                ((HomeActivity) getActivity()).navigateFragment(ReviewFragment.newInstance(review), true);
            }
        });

        popularAdapter = new MyReviewRecyclerViewAdapter(new ArrayList<>(), R.layout.item_review_popular, review -> {
            if (getActivity() instanceof HomeActivity) {
                ((HomeActivity) getActivity()).navigateFragment(ReviewFragment.newInstance(review), true);
            }
        });

        if (rvFriends != null) {
            rvFriends.setLayoutManager(new LinearLayoutManager(getContext()));
            rvFriends.setNestedScrollingEnabled(false);
            rvFriends.setAdapter(friendsAdapter);
        }

        if (rvPopular != null) {
            rvPopular.setLayoutManager(new LinearLayoutManager(getContext()));
            rvPopular.setNestedScrollingEnabled(false);
            rvPopular.setAdapter(popularAdapter);
        }

        // Your original scroll listener, updated only to respect hasFriendsSection
        if (homeReviewScrollView != null && popularHeader != null && stickyHeaderTv != null) {
            homeReviewScrollView.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
                if (!hasFriendsSection || scrollY >= popularHeader.getTop()) {
                    stickyHeaderTv.setText("Popular this week");
                } else {
                    stickyHeaderTv.setText("New from friends");
                }
            });
        }

        loadFirestoreReviews();
    }

    private void loadFirestoreReviews() {
        bookRepository.getDashboardFeed(new BookRepository.ResultCallback<List<BookReview>>() {
            @Override
            public void onSuccess(List<BookReview> firestoreReviews) {
                if (!isAdded()) return;

                if (firestoreReviews == null || firestoreReviews.isEmpty()) {
                    showEmptyState();
                    return;
                }

                SimpleDateFormat sdf = new SimpleDateFormat("MMMM d, yyyy", Locale.US);
                List<Review> convertedList = new ArrayList<>();
                Map<Review, String> reviewAuthorIds = new HashMap<>();
                Map<String, String> uidToUsername = new HashMap<>(); // <-- 1. Create map linking UID -> lowercase username

                for (BookReview br : firestoreReviews) {
                    String dateStr = br.dateReviewed != null
                            ? sdf.format(br.dateReviewed.toDate())
                            : "Recently";

                    Review r = new Review(
                            dateStr,
                            br.bookTitle != null ? br.bookTitle : "Untitled",
                            br.stars,
                            br.reviewTxt != null ? br.reviewTxt : "",
                            br.noLikes,
                            R.drawable.the_maze_runner,
                            br.username != null ? br.username : "User",
                            R.drawable.otherpfp,
                            br.coverImage,
                            br.bookAuthor
                    );
                    r.setReviewId(br.reviewId);
                    convertedList.add(r);

                    if (br.userId != null) {
                        reviewAuthorIds.put(r, br.userId);
                        // <-- 2. Record this review author's UID and lowercase username
                        if (br.username != null && !br.username.isEmpty()) {
                            uidToUsername.put(br.userId, br.username.trim().replace("@", "").toLowerCase(Locale.ROOT));
                        }
                    }
                }

                if (convertedList.isEmpty()) {
                    showEmptyState();
                    return;
                }

                showContentState();

                // Popular this week always gets all reviews sorted by likes
                List<Review> popularList = new ArrayList<>(convertedList);
                Collections.sort(popularList, (r1, r2) -> Integer.compare(r2.getLikes(), r1.getLikes()));
                popularAdapter.updateData(popularList);

                // Filter "New from friends" to only mutual friends
                FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
                if (currentUser == null) {
                    updateFriendsSection(new ArrayList<>());
                    return;
                }

                String myUsername = currentUser.getDisplayName();
                if ((myUsername == null || myUsername.isEmpty()) && currentUser.getEmail() != null) {
                    myUsername = currentUser.getEmail().split("@")[0];
                }

                // <-- 3. Pass uidToUsername as the 3rd argument
                bookRepository.getMutualFriends(currentUser.getUid(), myUsername, uidToUsername, new BookRepository.ResultCallback<Set<String>>() {
                    @Override
                    public void onSuccess(Set<String> mutualFriends) {
                        if (!isAdded()) return;
                        List<Review> friendsReviews = new ArrayList<>();
                        if (mutualFriends != null && !mutualFriends.isEmpty()) {
                            for (Review r : convertedList) {
                                String authorUid = reviewAuthorIds.get(r);
                                // <-- 4. Lowercase authorName so it matches mutualFriends
                                String authorName = r.getFriendName() != null
                                        ? r.getFriendName().trim().replace("@", "").toLowerCase(Locale.ROOT)
                                        : "";
                                if ((authorUid != null && mutualFriends.contains(authorUid))
                                        || (!authorName.isEmpty() && mutualFriends.contains(authorName))) {
                                    friendsReviews.add(r);
                                }
                            }
                        }
                        updateFriendsSection(friendsReviews);
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        updateFriendsSection(new ArrayList<>());
                    }
                });
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                showEmptyState();
            }
        });
    }

    private void updateFriendsSection(List<Review> friendsReviews) {
        hasFriendsSection = !friendsReviews.isEmpty();

        if (rvFriends != null) {
            rvFriends.setVisibility(hasFriendsSection ? View.VISIBLE : View.GONE);
        }

        // Hide the in-scroll "Popular this week" header when there are no friends,
        // because the sticky header at the top already says "Popular this week" (prevents doubling!)
        if (popularHeader != null) {
            popularHeader.setVisibility(hasFriendsSection ? View.VISIBLE : View.GONE);
        }

        if (stickyHeaderTv != null) {
            stickyHeaderTv.setText(hasFriendsSection ? "New from friends" : "Popular this week");
        }

        friendsAdapter.updateData(friendsReviews);
    }

    private void showEmptyState() {
        if (noHomeReviewsTv != null) noHomeReviewsTv.setVisibility(View.VISIBLE);
        if (homeReviewScrollView != null) homeReviewScrollView.setVisibility(View.GONE);
        if (stickyHeaderContainer != null) stickyHeaderContainer.setVisibility(View.GONE);
        friendsAdapter.updateData(new ArrayList<>());
        popularAdapter.updateData(new ArrayList<>());
    }

    private void showContentState() {
        if (noHomeReviewsTv != null) noHomeReviewsTv.setVisibility(View.GONE);
        if (homeReviewScrollView != null) homeReviewScrollView.setVisibility(View.VISIBLE);
        if (stickyHeaderContainer != null) stickyHeaderContainer.setVisibility(View.VISIBLE);
    }
}