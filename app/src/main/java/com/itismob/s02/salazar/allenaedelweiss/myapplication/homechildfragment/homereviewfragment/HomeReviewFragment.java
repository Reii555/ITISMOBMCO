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
import java.util.List;
import java.util.Locale;

public class HomeReviewFragment extends Fragment {

    private MyReviewRecyclerViewAdapter friendsAdapter;
    private MyReviewRecyclerViewAdapter popularAdapter;
    private BookRepository bookRepository;

    private TextView noHomeReviewsTv;
    private NestedScrollView homeReviewScrollView;
    private LinearLayout stickyHeaderContainer;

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

        RecyclerView rvFriends = view.findViewById(R.id.homeReviewListFriendsRv);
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

        loadFirestoreReviews();

        TextView stickyHeaderTv = view.findViewById(R.id.stickyHeaderTv);
        View popularHeader = view.findViewById(R.id.popularThisWeekHeaderLayout);

        if (homeReviewScrollView != null && popularHeader != null && stickyHeaderTv != null) {
            homeReviewScrollView.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
                int popularTop = popularHeader.getTop();
                if (scrollY >= popularTop) {
                    stickyHeaderTv.setText("Popular this week");
                } else {
                    stickyHeaderTv.setText("New from friends");
                }
            });
        }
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
                }

                if (convertedList.isEmpty()) {
                    showEmptyState();
                } else {
                    showContentState();
                    List<Review> popularList = new ArrayList<>(convertedList);
                    Collections.sort(popularList, (r1, r2) -> Integer.compare(r2.getLikes(), r1.getLikes()));

                    friendsAdapter.updateData(convertedList);
                    popularAdapter.updateData(popularList);
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                showEmptyState();
            }
        });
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
