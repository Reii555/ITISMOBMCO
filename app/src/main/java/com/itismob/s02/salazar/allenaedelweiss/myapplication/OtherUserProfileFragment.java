package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookReview;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.ReadProgress;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class OtherUserProfileFragment extends Fragment {

    private RecentActivityAdapter activityAdapter;
    private RecentReviewsAdapter reviewsAdapter;

    private List<ReadProgress> recentBooks = new ArrayList<>();
    private List<Review> recentReviews = new ArrayList<>();

    private BookRepository bookRepository;
    private String targetUserId;
    private TextView tvUsername;
    private Button btnFollow;
    private String currentUserId;
    private boolean isFollowing;

    // executor for image loading
    private final ExecutorService executorService = Executors.newFixedThreadPool(4);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public OtherUserProfileFragment() {
        super(R.layout.fragment_otheruser_profile);
    }

    public static OtherUserProfileFragment newInstance(String userId) {
        OtherUserProfileFragment fragment = new OtherUserProfileFragment();
        Bundle args = new Bundle();
        args.putString("target_user_id", userId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvUsername = view.findViewById(R.id.tvUsername);

        if (getArguments() != null) {
            targetUserId = getArguments().getString("target_user_id");
            if (targetUserId == null) targetUserId = getArguments().getString("username");
            if (targetUserId == null) targetUserId = getArguments().getString("userId");
        }

        if (targetUserId == null || targetUserId.isEmpty()) {
            targetUserId = "deartheodosia";
        }

        updateUsernameDisplay(targetUserId);

        bookRepository = new BookRepository(OpenLibraryClient.getInstance(requireContext()));

        // back button
        ImageButton btnBack = view.findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> {
            if (getActivity() instanceof HomeActivity) {
                ((HomeActivity) getActivity()).navigateFragment(new HomeFragment());
            } else if (getActivity() != null) {
                getActivity().onBackPressed();
            }
        });

        // follow button
        btnFollow = view.findViewById(R.id.btnFollow);
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if(currentUser != null){
            currentUserId = currentUser.getUid();

            if(currentUserId.equals(targetUserId)){
                btnFollow.setVisibility(View.GONE);
            } else {
                loadFollowStatus();
                btnFollow.setOnClickListener(v -> toggleFollow());
            }
        } else {
            btnFollow.setVisibility(View.GONE);
        }

        RecyclerView recentActivityRv = view.findViewById(R.id.recentActivityRecyclerView);
        recentActivityRv.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));

        activityAdapter = new RecentActivityAdapter(this, recentBooks, this::openBookInformation);
        recentActivityRv.setAdapter(activityAdapter);

        RecyclerView commentsRv = view.findViewById(R.id.commentsRv);
        commentsRv.setLayoutManager(new LinearLayoutManager(getContext()));
        commentsRv.setNestedScrollingEnabled(false);

        reviewsAdapter = new RecentReviewsAdapter(this, recentReviews, this::openReviewDetail);
        commentsRv.setAdapter(reviewsAdapter);

        // fetch Data from firestore
        if (targetUserId != null) {
            fetchUserData();
        }
    }

    private void updateUsernameDisplay(String username) {
        if (tvUsername != null && username != null && !username.isEmpty()) {
            String formatted = username.startsWith("@") ? username : "@" + username;
            tvUsername.setText(formatted);
        }
    }

    private void fetchUserData() {
        // 1. Fetch Recent Activity (Read Progress)
        bookRepository.getUserReadProgress(targetUserId, new BookRepository.ResultCallback<List<ReadProgress>>() {
            @Override
            public void onSuccess(List<ReadProgress> data) {
                if (!isAdded() || data == null) return;
                recentBooks.clear();
                recentBooks.addAll(data);
                activityAdapter.notifyDataSetChanged();
            }

            @Override
            public void onError(String message) {
                if (getContext() != null) Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
            }
        });

        // 2. Fetch User's Reviews from Firestore via Repository
        bookRepository.getUserReviews(targetUserId, new BookRepository.ResultCallback<List<BookReview>>() {
            @Override
            public void onSuccess(List<BookReview> data) {
                if (!isAdded() || data == null) return;
                recentReviews.clear();
                for (BookReview dbReview : data) {
                    if (dbReview.username != null && !dbReview.username.isEmpty()) {
                        updateUsernameDisplay(dbReview.username);
                    }
                    Review rev = new Review(
                            dbReview.dateReviewed != null ? dbReview.dateReviewed.toDate().toString() : "Unknown Date",
                            dbReview.bookTitle,
                            (float) dbReview.stars,
                            dbReview.reviewTxt,
                            dbReview.noLikes,
                            0,
                            dbReview.username,
                            0,
                            dbReview.coverImage, // Pass the URL
                            dbReview.bookAuthor
                    );
                    rev.setReviewId(dbReview.reviewId);
                    recentReviews.add(rev);
                }
                reviewsAdapter.notifyDataSetChanged();
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || getContext() == null) return;
                Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openBookInformation(ReadProgress progress) {
        if (getActivity() instanceof HomeActivity) {
            Bundle bundle = new Bundle();
            bundle.putString("bookId", progress.bookId);
            bundle.putString("title", progress.bookTitle);
            bundle.putString("author", progress.bookAuthor);
            bundle.putString("imageUrl", progress.coverImage); // Note: BookInformationFragment must accept imageUrl now

            BookInformationFragment fragment = new BookInformationFragment();
            fragment.setArguments(bundle);
            ((HomeActivity) getActivity()).navigateFragment(fragment, true);
        }
    }

    private void openReviewDetail(Review review) {
        if (getActivity() instanceof HomeActivity) {
            // Pass the UI Review object to ReviewFragment
            Bundle bundle = new Bundle();
            bundle.putString("bookTitle", review.getBookTitle());
            bundle.putString("username", review.getFriendName());
            bundle.putString("content", review.getContent());
            bundle.putFloat("rating", review.getRating());
            bundle.putInt("likes", review.getLikes());
            bundle.putString("coverUrl", review.getCoverUrl());
            bundle.putString("review_id", review.getReviewId());

            ReviewFragment fragment = new ReviewFragment();
            fragment.setArguments(bundle);
            ((HomeActivity) getActivity()).navigateFragment(fragment, true);
        }
    }

    // image loading
    private void loadImageUrl(String urlStr, ImageView imageView) {
        if (urlStr == null || urlStr.isEmpty()) return;

        executorService.execute(() -> {
            try {
                URL url = new URL(urlStr);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setDoInput(true);
                connection.connect();
                InputStream input = connection.getInputStream();
                final Bitmap bitmap = BitmapFactory.decodeStream(input);

                mainHandler.post(() -> {
                    if (bitmap != null) {
                        imageView.setImageBitmap(bitmap);
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    // =========================================================
    // adapters
    // =========================================================

    static class RecentActivityAdapter extends RecyclerView.Adapter<RecentActivityAdapter.VH> {
        private final List<ReadProgress> data;
        private final OnItemClickListener<ReadProgress> listener;
        private final OtherUserProfileFragment parentFragment;

        RecentActivityAdapter(List<ReadProgress> data, OnItemClickListener<ReadProgress> listener) {
            this.data = data;
            this.listener = listener;
            this.parentFragment = null;
        }

        // reference to the fragment to call loadImageUrl
        RecentActivityAdapter(OtherUserProfileFragment fragment, List<ReadProgress> data, OnItemClickListener<ReadProgress> listener) {
            this.data = data;
            this.listener = listener;
            this.parentFragment = fragment;
        }

        static class VH extends RecyclerView.ViewHolder {
            ImageView cover;
            TextView title, author;

            VH(@NonNull View v) {
                super(v);
                cover = v.findViewById(R.id.bookCoverIV);
                title = v.findViewById(R.id.bookTitleTV);
                author = v.findViewById(R.id.bookAuthorTV);
            }
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_book, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            ReadProgress item = data.get(pos);
            h.title.setText(item.bookTitle);
            h.author.setText(item.bookAuthor);

            // URL loading instead of drawable
            if (parentFragment != null && item.coverImage != null) {
                parentFragment.loadImageUrl(item.coverImage, h.cover);
            } else {
                h.cover.setImageResource(R.drawable.the_maze_runner); // fallback
            }

            h.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onItemClick(item);
            });
        }

        @Override
        public int getItemCount() { return data.size(); }
    }

    static class RecentReviewsAdapter extends RecyclerView.Adapter<RecentReviewsAdapter.VH> {
        private final List<Review> data;
        private final OnItemClickListener<Review> listener;
        private final OtherUserProfileFragment parentFragment;

        RecentReviewsAdapter(OtherUserProfileFragment fragment, List<Review> data, OnItemClickListener<Review> listener) {
            this.data = data;
            this.listener = listener;
            this.parentFragment = fragment;
        }

        static class VH extends RecyclerView.ViewHolder {
            TextView username, review, likeCount;
            ImageView cover; // added to show review cover

            VH(@NonNull View v) {
                super(v);
                username = v.findViewById(R.id.commentUsernameTv);
                review = v.findViewById(R.id.commentReviewTv);
                likeCount = v.findViewById(R.id.likeCountCommentTv);

            }
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_comment_otheruser, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            Review item = data.get(pos);
            h.username.setText("@" + item.getFriendName());
            h.review.setText(item.getContent());
            h.likeCount.setText(String.format("%,d likes", item.getLikes()));

            h.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onItemClick(item);
            });
        }

        @Override
        public int getItemCount() { return data.size(); }
    }

    // FOLLOW BUTTON
    private void loadFollowStatus() {
        bookRepository.isFollowingUser(
                currentUserId,
                targetUserId,
                new BookRepository.ResultCallback<Boolean>() {
                    @Override
                    public void onSuccess(Boolean data) {
                        if (!isAdded() || btnFollow == null) return;

                        isFollowing = Boolean.TRUE.equals(data);
                        updateFollowButton();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;

                        Toast.makeText(requireContext(),
                                message,
                                Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void toggleFollow() {
        if (btnFollow == null || currentUserId == null || targetUserId == null) {
            return;
        }

        btnFollow.setEnabled(false);

        if (isFollowing) {
            bookRepository.unfollowUser(
                    currentUserId,
                    targetUserId,
                    new BookRepository.ResultCallback<Void>() {
                        @Override
                        public void onSuccess(Void data) {
                            if (!isAdded()) return;

                            isFollowing = false;
                            updateFollowButton();

                            Toast.makeText(requireContext(),
                                    "Unfollowed user",
                                    Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onError(String message) {
                            if (!isAdded()) return;

                            btnFollow.setEnabled(true);
                            Toast.makeText(requireContext(),
                                    message,
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
            );
        } else {
            bookRepository.followUser(
                    currentUserId,
                    targetUserId,
                    new BookRepository.ResultCallback<Void>() {
                        @Override
                        public void onSuccess(Void data) {
                            if (!isAdded()) return;

                            isFollowing = true;
                            updateFollowButton();

                            Toast.makeText(requireContext(),
                                    "You are now following this user",
                                    Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onError(String message) {
                            if (!isAdded()) return;

                            btnFollow.setEnabled(true);
                            Toast.makeText(requireContext(),
                                    message,
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
            );
        }
    }

    private void updateFollowButton() {
        if (btnFollow == null) return;

        if (isFollowing) {
            btnFollow.setText("Following");
            btnFollow.setBackgroundTintList(
                    ColorStateList.valueOf(Color.parseColor("#1E2C3A"))
            );
        } else {
            btnFollow.setText("Follow");
            btnFollow.setBackgroundTintList(
                    ColorStateList.valueOf(Color.parseColor("#2A3A4E"))
            );
        }

        btnFollow.setEnabled(true);
    }

    public interface OnItemClickListener<T> {
        void onItemClick(T item);
    }
}