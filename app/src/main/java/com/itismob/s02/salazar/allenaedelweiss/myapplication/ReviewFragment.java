package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.app.AlertDialog;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.CommentReview;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ReviewFragment extends Fragment {

    private ImageButton backBtn;
    private Button followBtn;
    private ImageView likeBtnIv;
    private TextView likeCountTv;
    private RecyclerView commentsRv;
    private TextView noCommentsTv;
    private EditText commentInputEt;
    private ImageButton postCommentBtn;
    private TextView mutualLikeTv;
    private BookRepository bookRepository;

    private boolean isFollowing = false;
    private boolean isLiked = false;
    private int likeCount = 0;

    public static class CommentItem {
        public String commentId;
        public String userId;
        public String username;
        public float rating;
        public String comment;
        public int likesCount;
        public boolean isLiked;
        public int avatarRes;

        public CommentItem(String commentId, String userId, String username, float rating, String comment, int likesCount, boolean isLiked, int avatarRes) {
            this.commentId = commentId;
            this.userId = userId;
            this.username = username;
            this.rating = rating;
            this.comment = comment;
            this.likesCount = likesCount;
            this.isLiked = isLiked;
            this.avatarRes = avatarRes;
        }
    }

    public ReviewFragment() {
        super(R.layout.fragment_review);
    }

    public static ReviewFragment newInstance(Review review) {
        ReviewFragment fragment = new ReviewFragment();
        if (review != null) {
            Bundle args = new Bundle();
            args.putString("review_id", review.getReviewId());
            args.putString("book_title", review.getBookTitle());
            args.putString("date", review.getDate());
            args.putFloat("rating", review.getRating());
            args.putString("content", review.getContent());
            args.putInt("likes", review.getLikes());
            args.putInt("book_cover_res", review.getBookImage());
            args.putString("friend_name", review.getFriendName());
            args.putString("book_author", review.getBookAuthor());
            args.putString("cover_url", review.getCoverUrl());
            fragment.setArguments(args);
        }
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Find views from layout
        backBtn = view.findViewById(R.id.backBtn);
        followBtn = view.findViewById(R.id.followBtn);
        likeBtnIv = view.findViewById(R.id.likeBtnIv);
        likeCountTv = view.findViewById(R.id.likeCountTv);
        commentsRv = view.findViewById(R.id.commentsRv);
        noCommentsTv = view.findViewById(R.id.noCommentsTv);
        commentInputEt = view.findViewById(R.id.commentInputEt);
        postCommentBtn = view.findViewById(R.id.postCommentBtn);
        mutualLikeTv = view.findViewById(R.id.mutualLikeTv);
        if (mutualLikeTv != null) {
            mutualLikeTv.setVisibility(View.GONE);
        }

        TextView reviewByUsernameTv = view.findViewById(R.id.reviewByUsernameTv);
        TextView bookTitleTv = view.findViewById(R.id.bookTitleTv);
        TextView bookAuthorTv = view.findViewById(R.id.bookAuthorTv);
        TextView reviewDateTv = view.findViewById(R.id.reviewDateTv);
        TextView reviewCommentTv = view.findViewById(R.id.reviewCommentTv);
        RatingBar bookRatingBar = view.findViewById(R.id.bookRatingBar);
        ImageView bookCoverIv = view.findViewById(R.id.bookCoverIv);

        if (getArguments() != null) {
            String reviewId = getArguments().getString("review_id");
            Log.d("ReviewFragment", "Review ID: " + reviewId);
            String title = getArguments().getString("book_title");
            if (title == null) title = getArguments().getString("bookTitle");

            String author = getArguments().getString("book_author");
            if (author == null) author = getArguments().getString("bookAuthor");
            if (author == null) author = getArguments().getString("author");

            String date = getArguments().getString("date");
            float rating = getArguments().getFloat("rating", 0f);
            String content = getArguments().getString("content");
            int likes = getArguments().getInt("likes", 0);
            int coverRes = getArguments().getInt("book_cover_res", 0);
            String coverUrl = getArguments().getString("cover_url");
            if (coverUrl == null) coverUrl = getArguments().getString("coverUrl");

            String friendName = getArguments().getString("friend_name");
            if (friendName == null) friendName = getArguments().getString("username");

            final String targetName = friendName;
            if (friendName != null && reviewByUsernameTv != null) {
                reviewByUsernameTv.setText("Review by @" + friendName);
            }

            if (reviewByUsernameTv != null) {
                reviewByUsernameTv.setOnClickListener(v -> {
                    if (getActivity() instanceof HomeActivity) {
                        ((HomeActivity) getActivity()).navigateFragment(OtherUserProfileFragment.newInstance(targetName), true);
                    }
                });
            }
            if (title != null && bookTitleTv != null) bookTitleTv.setText(title);

            if (author != null && !author.isEmpty() && bookAuthorTv != null) {
                bookAuthorTv.setText(author);
            } else if (reviewId != null && !reviewId.isEmpty() && bookAuthorTv != null) {
                FirebaseFirestore.getInstance()
                        .collection("reviews")
                        .document(reviewId)
                        .get()
                        .addOnSuccessListener(snapshot -> {
                            if (snapshot.exists()) {
                                String fetchedAuthor = snapshot.getString("bookAuthor");
                                if (fetchedAuthor != null && !fetchedAuthor.isEmpty() && isAdded()) {
                                    bookAuthorTv.setText(fetchedAuthor);
                                }
                            }
                        });
            }
            if (date != null && reviewDateTv != null) reviewDateTv.setText("Read on " + date);
            if (content != null && reviewCommentTv != null) reviewCommentTv.setText(content);
            likeCount = Math.max(0, likes);
            if (likeCountTv != null) {
                likeCountTv.setText(String.format(Locale.getDefault(), "%,d likes", likeCount));
            }
            /*if (likes > 0) {
                likeCount = likes;
                if (likeCountTv != null)
                    likeCountTv.setText(String.format(Locale.getDefault(), "%,d likes", likes));
            }*/
            if (bookRatingBar != null) {
                bookRatingBar.setRating(rating > 0 ? rating : 0f);
            }
            if (coverUrl != null && !coverUrl.isEmpty() && bookCoverIv != null) {
                Glide.with(this)
                        .load(coverUrl)
                        .placeholder(R.drawable.the_maze_runner)
                        .into(bookCoverIv);
            } else if (coverRes != 0 && bookCoverIv != null) {
                bookCoverIv.setImageResource(coverRes);
            }
        }

        bookRepository = new BookRepository(OpenLibraryClient.getInstance(requireContext()));
        // Set up comments RecyclerView
        if (commentsRv != null) {
            commentsRv.setLayoutManager(new LinearLayoutManager(requireContext()));
            commentsRv.setNestedScrollingEnabled(false);
        }

        // Load existing comments for this review
        String initialReviewId = getArguments() != null
                ? getArguments().getString("review_id")
                : null;

        if (initialReviewId != null && !initialReviewId.isEmpty()) {
            loadComments(initialReviewId);
        }
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        String currentUserId = currentUser != null ? currentUser.getUid() : "anonymous_user";
        String targetUserId = (getArguments() != null && getArguments().getString("friend_name") != null)
                ? getArguments().getString("friend_name") : "deartheodosia";

        // Check initial follow state
        bookRepository.isFollowingUser(currentUserId, targetUserId, new BookRepository.ResultCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean following) {
                if (following != null) {
                    isFollowing = following;
                    if (followBtn != null) {
                        if (isFollowing) {
                            followBtn.setText("Following");
                            followBtn.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#1E2C3A")));
                        } else {
                            followBtn.setText("Follow");
                            followBtn.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#2A3A4E")));
                        }
                    }
                }
            }

            @Override
            public void onError(String message) {
            }
        });

        // Post a comment
        if (postCommentBtn != null) {
            postCommentBtn.setOnClickListener(v -> {

                String commentText = commentInputEt.getText().toString().trim();

                // Check if comment is empty
                if (commentText.isEmpty()) {
                    commentInputEt.setError("Please enter a comment");
                    return;
                }

                // Require a signed-in user
                if (currentUser == null) {
                    Toast.makeText(requireContext(),
                            "Please sign in to comment",
                            Toast.LENGTH_SHORT).show();
                    return;
                }

                // Get the current review ID
                String reviewId = getArguments() != null
                        ? getArguments().getString("review_id")
                        : null;

                if (reviewId == null || reviewId.isEmpty()) {
                    Toast.makeText(requireContext(),
                            "Unable to identify this review",
                            Toast.LENGTH_SHORT).show();
                    return;
                }

                // Get username
                String username = currentUser.getDisplayName();

                if (username == null || username.isEmpty()) {
                    username = "User";
                }

                // Create comment object
                CommentReview newComment = new CommentReview(
                        null,
                        reviewId,
                        currentUserId,
                        username,
                        commentText
                );

                // Save comment to Firestore
                bookRepository.postComment(
                        newComment,
                        new BookRepository.ResultCallback<CommentReview>() {

                            @Override
                            public void onSuccess(CommentReview comment) {
                                if (!isAdded()) return;

                                commentInputEt.setText("");

                                // Reload comments from Firestore
                                loadComments(reviewId);

                                Toast.makeText(
                                        requireContext(),
                                        "Comment posted!",
                                        Toast.LENGTH_SHORT
                                ).show();
                            }

                            @Override
                            public void onError(String message) {
                                if (!isAdded()) return;

                                Toast.makeText(requireContext(),
                                        "Failed to post comment: " + message,
                                        Toast.LENGTH_SHORT).show();
                            }
                        }
                );
            });
        }

        // Back button navigation
        if (backBtn != null) {
            backBtn.setOnClickListener(v -> {
                if (getActivity() != null) {
                    getActivity().getOnBackPressedDispatcher().onBackPressed();
                }
            });
        }

        // Follow / Unfollow toggle
        if (followBtn != null) {
            followBtn.setOnClickListener(v -> {
                isFollowing = !isFollowing;
                if (isFollowing) {
                    followBtn.setText("Following");
                    followBtn.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#1E2C3A")));
                    Toast.makeText(getContext(), "Followed user", Toast.LENGTH_SHORT).show();

                    bookRepository.followUser(currentUserId, targetUserId, new BookRepository.ResultCallback<Void>() {
                        @Override
                        public void onSuccess(Void data) {
                        }

                        @Override
                        public void onError(String message) {
                        }
                    });
                } else {
                    followBtn.setText("Follow");
                    followBtn.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#2A3A4E")));
                    Toast.makeText(getContext(), "Unfollowed user", Toast.LENGTH_SHORT).show();

                    bookRepository.unfollowUser(currentUserId, targetUserId, new BookRepository.ResultCallback<Void>() {
                        @Override
                        public void onSuccess(Void data) {
                        }

                        @Override
                        public void onError(String message) {
                        }
                    });
                }
            });
        }

        // Like / Unlike review toggle
        String title = getArguments() != null ? getArguments().getString("book_title", "review") : "review";
        String reviewId = (getArguments() != null && getArguments().getString("review_id") != null)
                ? getArguments().getString("review_id")
                : ("rev_" + Math.abs((title).hashCode()));

        // Check if any mutual friend liked this review
        loadMutualFriendLike(currentUserId, reviewId);

        if (likeBtnIv != null) {
            likeBtnIv.setOnClickListener(v -> {
                isLiked = !isLiked;

                // Swap the drawable based on state
                if (isLiked) {
                    likeBtnIv.setImageResource(R.drawable.ic_heart);       // pink/filled heart
                    likeCount++;
                    Toast.makeText(getContext(), "Liked review!", Toast.LENGTH_SHORT).show();
                    bookRepository.toggleReviewLike(currentUserId, reviewId, true, new BookRepository.ResultCallback<Void>() {
                        @Override
                        public void onSuccess(Void data) {
                        }

                        @Override
                        public void onError(String message) {
                        }
                    });
                } else {
                    likeBtnIv.setImageResource(R.drawable.ic_heart_not);   // grey outline heart
                    likeCount--;
                    bookRepository.toggleReviewLike(currentUserId, reviewId, false, new BookRepository.ResultCallback<Void>() {
                        @Override
                        public void onSuccess(Void data) {
                        }

                        @Override
                        public void onError(String message) {
                        }
                    });
                }

                if (likeCountTv != null) {
                    likeCountTv.setText(String.format(Locale.getDefault(), "%,d likes", likeCount));
                }
            });
        }
    }

    private void loadComments(String reviewId) {
        if (reviewId == null || reviewId.isEmpty()) return;

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        String currentUserId = currentUser != null ? currentUser.getUid() : "anonymous_user";

        bookRepository.getCommentsForReview(
                reviewId,
                new BookRepository.ResultCallback<List<CommentReview>>() {

                    @Override
                    public void onSuccess(List<CommentReview> comments) {
                        if (!isAdded()) return;

                        bookRepository.getLikedCommentIds(currentUserId, new BookRepository.ResultCallback<List<String>>() {
                            @Override
                            public void onSuccess(List<String> likedCommentIds) {
                                if (!isAdded()) return;

                                List<CommentItem> commentItems = new ArrayList<>();
                                if (comments != null) {
                                    for (CommentReview comment : comments) {
                                        String username = comment.username != null ? comment.username : "User";
                                        String commentText = comment.commentTxt != null ? comment.commentTxt : "";
                                        boolean isLiked = likedCommentIds != null && comment.commentId != null && likedCommentIds.contains(comment.commentId);

                                        commentItems.add(new CommentItem(
                                                comment.commentId,
                                                comment.userId,
                                                username,
                                                0f,
                                                commentText,
                                                comment.noLikes,
                                                isLiked,
                                                R.drawable.otherpfp
                                        ));
                                    }
                                }

                                if (commentsRv != null) {
                                    commentsRv.setAdapter(new CommentAdapter(
                                            commentItems,
                                            currentUserId,
                                            reviewId
                                    ));
                                }

                                if (noCommentsTv != null) {
                                    noCommentsTv.setVisibility(
                                            commentItems.isEmpty() ? View.VISIBLE : View.GONE
                                    );
                                }
                            }

                            @Override
                            public void onError(String message) {
                                if (!isAdded()) return;

                                List<CommentItem> commentItems = new ArrayList<>();
                                if (comments != null) {
                                    for (CommentReview comment : comments) {
                                        String username = comment.username != null ? comment.username : "User";
                                        String commentText = comment.commentTxt != null ? comment.commentTxt : "";

                                        commentItems.add(new CommentItem(
                                                comment.commentId,
                                                comment.userId,
                                                username,
                                                0f,
                                                commentText,
                                                comment.noLikes,
                                                false,
                                                R.drawable.otherpfp
                                        ));
                                    }
                                }

                                if (commentsRv != null) {
                                    commentsRv.setAdapter(new CommentAdapter(
                                            commentItems,
                                            currentUserId,
                                            reviewId
                                    ));
                                }

                                if (noCommentsTv != null) {
                                    noCommentsTv.setVisibility(
                                            commentItems.isEmpty() ? View.VISIBLE : View.GONE
                                    );
                                }
                            }
                        });
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;

                        Toast.makeText(
                                requireContext(),
                                "Failed to load comments: " + message,
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );
    }

    private void loadMutualFriendLike(String currentUserId, String reviewId) {
        if (mutualLikeTv == null || reviewId == null || reviewId.isEmpty()) return;

        bookRepository.getMutualFriendWhoLikedReview(currentUserId, reviewId, new BookRepository.ResultCallback<String>() {
            @Override
            public void onSuccess(String friendName) {
                if (!isAdded() || mutualLikeTv == null) return;

                if (friendName != null && !friendName.isEmpty()) {
                    mutualLikeTv.setText(String.format("@%s also liked this review", friendName));
                    mutualLikeTv.setVisibility(View.VISIBLE);
                } else {
                    mutualLikeTv.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded() || mutualLikeTv == null) return;
                mutualLikeTv.setVisibility(View.GONE);
            }
        });
    }

    private void showEditCommentDialog(CommentItem item) {
        EditText editText = new EditText(requireContext());
        editText.setText(item.comment);
        editText.setSelection(editText.getText().length());
        editText.setPadding(40, 24, 40, 24);

        new AlertDialog.Builder(requireContext())
                .setTitle("Edit Comment")
                .setView(editText)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String updatedText = editText.getText().toString().trim();

                    if (updatedText.isEmpty()) {
                        Toast.makeText(requireContext(),
                                "Comment cannot be empty",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    bookRepository.updateComment(
                            item.commentId,
                            updatedText,
                            new BookRepository.ResultCallback<Void>() {
                                @Override
                                public void onSuccess(Void data) {
                                    if (!isAdded()) return;

                                    loadComments(getArguments().getString("review_id"));

                                    Toast.makeText(requireContext(),
                                            "Comment updated!",
                                            Toast.LENGTH_SHORT).show();
                                }

                                @Override
                                public void onError(String message) {
                                    if (!isAdded()) return;

                                    Toast.makeText(requireContext(),
                                            "Failed to update comment: " + message,
                                            Toast.LENGTH_SHORT).show();
                                }
                            }
                    );
                })
                .show();
    }

    private void showDeleteCommentDialog(CommentItem item) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Comment")
                .setMessage("Are you sure you want to delete this comment?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {

                    bookRepository.deleteComment(
                            item.commentId,
                            new BookRepository.ResultCallback<Void>() {
                                @Override
                                public void onSuccess(Void data) {
                                    if (!isAdded()) return;

                                    loadComments(getArguments().getString("review_id"));

                                    Toast.makeText(requireContext(),
                                            "Comment deleted!",
                                            Toast.LENGTH_SHORT).show();
                                }

                                @Override
                                public void onError(String message) {
                                    if (!isAdded()) return;

                                    Toast.makeText(requireContext(),
                                            "Failed to delete comment: " + message,
                                            Toast.LENGTH_SHORT).show();
                                }
                            }
                    );
                })
                .show();
    }

    public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.VH> {
        private final List<CommentItem> items;
        private final String currentUserId;
        private final String reviewId;

        CommentAdapter(List<CommentItem> items, String currentUserId, String reviewId) {
            this.items = items;
            this.currentUserId = currentUserId;
            this.reviewId = reviewId;
        }

        public class VH extends RecyclerView.ViewHolder {
            TextView username, comment, likeCount;
            RatingBar rating;
            ImageView avatar;
            ImageView likeBtn;
            ImageButton optionsBtn;

            VH(@NonNull View v) {
                super(v);
                username = v.findViewById(R.id.commentUsernameTv);
                comment = v.findViewById(R.id.commentReviewTv);
                likeCount = v.findViewById(R.id.likeCountCommentTv);
                //rating = v.findViewById(R.id.commentRating);
                avatar = v.findViewById(R.id.commentUserAvatarIv);
                likeBtn = v.findViewById(R.id.likeBtnCommentIv);
                optionsBtn = v.findViewById(R.id.commentOptionsBtn);
            }
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_comment, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            CommentItem item = items.get(pos);
            if (h.username != null) h.username.setText(item.username);
            if (h.username != null) {
                h.username.setOnClickListener(v ->
                        openCommenterProfile(item.userId)
                );
            }
            if (h.comment != null) h.comment.setText(item.comment);
            if (h.likeCount != null) {
                h.likeCount.setText(String.format(Locale.getDefault(), "%,d likes", item.likesCount));
            }
            if (h.rating != null) h.rating.setRating(item.rating);
            if (h.avatar != null && item.avatarRes != 0) h.avatar.setImageResource(item.avatarRes);
            if (h.avatar != null) {
                h.avatar.setOnClickListener(v ->
                        openCommenterProfile(item.userId)
                );
            }

            if (h.optionsBtn != null) {
                boolean isOwner = currentUserId != null
                        && currentUserId.equals(item.userId);

                h.optionsBtn.setVisibility(isOwner ? View.VISIBLE : View.GONE);

                h.optionsBtn.setOnClickListener(v -> {
                    if (!isOwner) return;

                    PopupMenu popupMenu = new PopupMenu(v.getContext(), h.optionsBtn);
                    popupMenu.getMenu().add("Edit");
                    popupMenu.getMenu().add("Delete");

                    popupMenu.setOnMenuItemClickListener(menuItem -> {
                        String action = menuItem.getTitle().toString();

                        if (action.equals("Edit")) {
                            showEditCommentDialog(item);
                            return true;
                        } else if (action.equals("Delete")) {
                            showDeleteCommentDialog(item);
                            return true;
                        }

                        return false;
                    });

                    popupMenu.show();
                });
            }

            if (h.likeBtn != null) {
                h.likeBtn.setImageResource(item.isLiked ? R.drawable.ic_heart : R.drawable.ic_heart_not);

                h.likeBtn.setOnClickListener(v -> {
                    if (currentUserId == null || currentUserId.isEmpty() || currentUserId.equals("anonymous_user")) {
                        Toast.makeText(v.getContext(), "Please sign in to like comments", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    boolean nowLiked = !item.isLiked;
                    item.isLiked = nowLiked;
                    if (nowLiked) {
                        item.likesCount++;
                    } else {
                        item.likesCount = Math.max(0, item.likesCount - 1);
                    }

                    // Immediately update local UI
                    h.likeBtn.setImageResource(nowLiked ? R.drawable.ic_heart : R.drawable.ic_heart_not);
                    if (h.likeCount != null) {
                        h.likeCount.setText(String.format(Locale.getDefault(), "%,d likes", item.likesCount));
                    }

                    // Save toggle in Firestore
                    bookRepository.toggleCommentLike(currentUserId, item.commentId, nowLiked, new BookRepository.ResultCallback<Void>() {
                        @Override
                        public void onSuccess(Void data) {}

                        @Override
                        public void onError(String message) {
                            // Revert local state on error
                            item.isLiked = !nowLiked;
                            if (item.isLiked) {
                                item.likesCount++;
                            } else {
                                item.likesCount = Math.max(0, item.likesCount - 1);
                            }
                            int adapterPos = h.getBindingAdapterPosition();
                            if (adapterPos != RecyclerView.NO_POSITION) {
                                notifyItemChanged(adapterPos);
                            }
                        }
                    });
                });
            }
        }

        // Opens commenter's profile page by pressing commenter's PFP or username handle
        private void openCommenterProfile(String userId) {
            if (userId == null || userId.isEmpty()) {
                Toast.makeText(requireContext(),
                        "Unable to open this user's profile",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

            if (currentUser == null) {
                return;
            }

            // Check if the clicked commenter is the logged-in user
            if (currentUser.getUid().equals(userId)) {

                // Navigate to your own profile
                if (getActivity() instanceof HomeActivity) {
                    ((HomeActivity) getActivity()).navigateFragment(
                            new ProfileFragment(),
                            true
                    );
                }

            } else {

                // Navigate to another user's profile
                if (getActivity() instanceof HomeActivity) {
                    ((HomeActivity) getActivity()).navigateFragment(
                            OtherUserProfileFragment.newInstance(userId),
                            true
                    );
                }
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }
}
