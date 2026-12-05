package com.itismob.s02.salazar.allenaedelweiss.myapplication.data;

import androidx.annotation.NonNull;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.WriteBatch;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.R;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.models.Book;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BookRepository {
    private static final String SEARCH_FIELDS =
            "key,title,author_name,cover_i,first_publish_year," +
                    "subject,ratings_average,ratings_count," +
                    "want_to_read_count,currently_reading_count,already_read_count";
    private final OpenLibraryApi openLibraryApi;
    private final FirebaseFirestore firestore;

    public interface ResultCallback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    public BookRepository(OpenLibraryApi openLibraryApi) {
        this.openLibraryApi = openLibraryApi;
        this.firestore = FirebaseFirestore.getInstance();
    }

    // 1. SEARCH: Open Library API + OkHttp 30-day cache
    public void searchBooks(String query, ResultCallback<List<SearchResponse.BookSearchDoc>> callback) {
        String cleaned = query != null ? query.trim() : "";

        if (cleaned.isEmpty()) {
            callback.onSuccess(Collections.emptyList());
            return;
        }

        openLibraryApi.searchBooks(cleaned, SEARCH_FIELDS, 20)
                .enqueue(new Callback<SearchResponse>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<SearchResponse> call,
                            @NonNull Response<SearchResponse> response
                    ) {
                        if (response.isSuccessful() && response.body() != null) {
                            callback.onSuccess(response.body().getDocs());
                        } else {
                            callback.onError("Search failed (HTTP " + response.code() + ")");
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<SearchResponse> call,
                            @NonNull Throwable t
                    ) {
                        callback.onError("Network error: " + t.getLocalizedMessage());
                    }
                });
    }

    // 2. BOOK DETAILS: Check Firestore books/{bookId} first -> fallback to Open Library once
    public void getBookDetails(
            String bookId,
            String fallbackTitle,
            String fallbackAuthor,
            String fallbackCoverUrl,
            String fallbackPublishDate,
            ResultCallback<BookDetail> callback
    ) {
        DocumentReference bookRef = firestore.collection("books").document(bookId);

        bookRef.get().addOnSuccessListener(snapshot -> {
            if (snapshot.exists()) {
                BookDetail cached = snapshot.toObject(BookDetail.class);
                if (cached != null) {
                    callback.onSuccess(cached);
                    return;
                }
            }

            // Not in Firestore yet -> fetch once from Open Library and save to Firestore
            openLibraryApi.getWorkDetails(bookId).enqueue(new Callback<WorkDetailResponse>() {
                @Override
                public void onResponse(
                        @NonNull Call<WorkDetailResponse> call,
                        @NonNull Response<WorkDetailResponse> response
                ) {
                    if (response.isSuccessful() && response.body() != null) {
                        WorkDetailResponse remote = response.body();
                        String title = remote.title != null ? remote.title : fallbackTitle;
                        String coverUrl = fallbackCoverUrl;
                        if (coverUrl == null && remote.covers != null && !remote.covers.isEmpty()) {
                            coverUrl = "https://covers.openlibrary.org/b/id/"
                                    + remote.covers.get(0) + "-L.jpg?default=false";
                        }
                        String desc = (remote.description != null && remote.description.text != null)
                                ? remote.description.text
                                : "No synopsis available.";
                        List<String> genres = Collections.emptyList();
                        if (remote.subjects != null) {
                            genres = remote.subjects.subList(0, Math.min(6, remote.subjects.size()));
                        }

                        BookDetail newBook = new BookDetail(
                                bookId, title, fallbackAuthor, genres, desc, fallbackPublishDate, coverUrl
                        );
                        bookRef.set(newBook); // Lazy-save to Firestore for all users
                        callback.onSuccess(newBook);
                    } else {
                        callback.onError("Could not load book (HTTP " + response.code() + ")");
                    }
                }

                @Override
                public void onFailure(@NonNull Call<WorkDetailResponse> call, @NonNull Throwable t) {
                    callback.onError("Network error: " + t.getLocalizedMessage());
                }
            });
        }).addOnFailureListener(e ->
                callback.onError("Firestore error: " + e.getLocalizedMessage()));
    }

    // 3. POST REVIEW: Atomically saves review, updates books.rating, and marks readProgress as "reviewed"
    public void postReview(BookReview review, ResultCallback<BookReview> callback) {
        DocumentReference reviewRef = firestore.collection("reviews").document();
        DocumentReference bookRef = firestore.collection("books").document(review.bookId);
        String progressDocId = review.userId + "_" + review.bookId;
        DocumentReference progressRef = firestore.collection("readProgress").document(progressDocId);

        review.reviewId = reviewRef.getId();

        firestore.runTransaction(transaction -> {
                    DocumentSnapshot bookSnap = transaction.get(bookRef);

                    if (bookSnap.exists()) {
                        // Update the existing book's average rating
                        Double currentRating = bookSnap.getDouble("rating");
                        Long currentCount = bookSnap.getLong("reviewCount");

                        float oldAvg = currentRating != null ? currentRating.floatValue() : 0f;
                        int oldCount = currentCount != null ? currentCount.intValue() : 0;

                        int newCount = oldCount + 1;
                        float newAvg = ((oldAvg * oldCount) + review.stars) / newCount;

                        transaction.update(
                                bookRef,
                                "rating", newAvg,
                                "reviewCount", newCount
                        );

                    } else {
                        // Create a new book document for its first rating
                        BookDetail newBook = new BookDetail(
                                review.bookId,
                                review.bookTitle,
                                review.bookAuthor,
                                Collections.emptyList(),
                                "",
                                "",
                                review.coverImage
                        );

                        newBook.rating = review.stars;
                        newBook.reviewCount = 1;

                        transaction.set(bookRef, newBook);
                    }

                    // Write review and set readProgress status to "reviewed"
                    transaction.set(reviewRef, review);

                    ReadProgress progress = new ReadProgress(
                            progressDocId,
                            review.userId,
                            review.bookId,
                            "reviewed",
                            review.bookTitle,
                            review.bookAuthor,
                            review.coverImage
                    );

                    transaction.set(progressRef, progress);

                    return review;

                }).addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(e ->
                        callback.onError("Failed to post review: " + e.getLocalizedMessage()));
    }

    // 4. DASHBOARD & BOOK REVIEWS
    public void getDashboardFeed(ResultCallback<List<BookReview>> callback) {
        firestore.collection("reviews")
                .orderBy("dateReviewed", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .addOnSuccessListener(snap -> {
                    List<BookReview> reviews = new ArrayList<>();

                    for (DocumentSnapshot document : snap.getDocuments()) {
                        BookReview review = document.toObject(BookReview.class);

                        if (review != null) {
                            review.reviewId = document.getId();
                            reviews.add(review);
                        }
                    }

                    callback.onSuccess(reviews);
                })
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    public void getReviewsForBook(String bookId, ResultCallback<List<BookReview>> callback) {
        firestore.collection("reviews")
                .whereEqualTo("bookId", bookId)
                .get()
                .addOnSuccessListener(snap -> {
                    List<BookReview> reviews = new ArrayList<>();

                    for (DocumentSnapshot document : snap.getDocuments()) {
                        BookReview review = document.toObject(BookReview.class);

                        if (review != null) {
                            review.reviewId = document.getId();
                            reviews.add(review);
                        }
                    }

                    // Sort client-side by dateReviewed descending to avoid missing composite index error on Cloud Firestore
                    Collections.sort(reviews, (r1, r2) -> {
                        if (r1.dateReviewed == null || r2.dateReviewed == null) return 0;
                        return r2.dateReviewed.compareTo(r1.dateReviewed);
                    });

                    callback.onSuccess(reviews);
                })
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    // 5. READ PROGRESS ("continue reading" / "reviewed")
    public void saveReadProgress(ReadProgress progress, ResultCallback<Void> callback) {
        String docId = progress.userId + "_" + progress.bookId;
        progress.readingId = docId;
        firestore.collection("readProgress").document(docId)
                .set(progress)
                .addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    // 6. LIKED REVIEWS (atomic like/unlike + counter update)
    public void toggleReviewLike(String userId, String reviewId, boolean shouldLike, ResultCallback<Void> callback) {
        String likeDocId = userId + "_" + reviewId;
        DocumentReference likeRef = firestore.collection("likedReviews").document(likeDocId);
        DocumentReference reviewRef = firestore.collection("reviews").document(reviewId);

        WriteBatch batch = firestore.batch();
        if (shouldLike) {
            batch.set(likeRef, new LikedReview(likeDocId, userId, reviewId));
            batch.update(reviewRef, "noLikes", FieldValue.increment(1));
        } else {
            batch.delete(likeRef);
            batch.update(reviewRef, "noLikes", FieldValue.increment(-1));
        }
        batch.commit()
                .addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    public void getMutualFriendWhoLikedReview(String currentUserId, String reviewId, ResultCallback<String> callback) {
        if (currentUserId == null || reviewId == null || currentUserId.isEmpty() || reviewId.isEmpty()) {
            callback.onSuccess(null);
            return;
        }

        firestore.collection("following").document(currentUserId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) {
                        callback.onSuccess(null);
                        return;
                    }

                    List<String> followingList = (List<String>) snapshot.get("following");
                    if (followingList == null || followingList.isEmpty()) {
                        callback.onSuccess(null);
                        return;
                    }

                    firestore.collection("likedReviews")
                            .whereEqualTo("reviewId", reviewId)
                            .get()
                            .addOnSuccessListener(likeSnapshot -> {
                                String mutualFriend = null;
                                for (DocumentSnapshot doc : likeSnapshot.getDocuments()) {
                                    String likingUserId = doc.getString("userId");
                                    if (likingUserId != null && followingList.contains(likingUserId)) {
                                        mutualFriend = likingUserId;
                                        break;
                                    }
                                }
                                callback.onSuccess(mutualFriend);
                            })
                            .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
                })
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }


    // 7. COMMENTS ON REVIEWS

    // POST COMMENT
    public void postComment(CommentReview comment, ResultCallback<CommentReview> callback) {
        DocumentReference ref = firestore.collection("commentReview").document();
        comment.commentId = ref.getId();

        ref.set(comment)
                .addOnSuccessListener(unused -> callback.onSuccess(comment))
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    // GET COMMENTS FOR A REVIEW
    public void getCommentsForReview(
            String reviewId,
            ResultCallback<List<CommentReview>> callback
    ) {
        firestore.collection("commentReview")
                .whereEqualTo("reviewId", reviewId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<CommentReview> comments = snapshot.toObjects(CommentReview.class);
                    Collections.sort(comments, (c1, c2) -> {
                        if (c1.dateCommented == null || c2.dateCommented == null) return 0;
                        return c1.dateCommented.compareTo(c2.dateCommented);
                    });
                    callback.onSuccess(comments);
                })
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    // UPDATE COMMENT - only the owner can edit
    public void updateComment(
            String commentId,
            String newText,
            ResultCallback<Void> callback
    ) {
        if (commentId == null || commentId.isEmpty()
                || newText == null || newText.trim().isEmpty()) {
            callback.onError("Invalid comment or empty text");
            return;
        }

        String currentUserId = FirebaseAuth.getInstance()
                .getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                : null;

        if (currentUserId == null) {
            callback.onError("Please sign in first");
            return;
        }

        DocumentReference commentRef = firestore.collection("commentReview")
                .document(commentId);

        firestore.runTransaction(transaction -> {
                    DocumentSnapshot snapshot = transaction.get(commentRef);

                    if (!snapshot.exists()) {
                        throw new IllegalStateException("Comment does not exist.");
                    }

                    String ownerId = snapshot.getString("userId");

                    if (!currentUserId.equals(ownerId)) {
                        throw new SecurityException("You can only edit your own comments.");
                    }

                    transaction.update(commentRef, "commentTxt", newText.trim());

                    return null;

                }).addOnSuccessListener(result -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    // DELETE COMMENT - only the owner can delete
    public void deleteComment(
            String commentId,
            ResultCallback<Void> callback
    ) {
        if (commentId == null || commentId.isEmpty()) {
            callback.onError("Invalid comment ID");
            return;
        }

        String currentUserId = FirebaseAuth.getInstance()
                .getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                : null;

        if (currentUserId == null) {
            callback.onError("Please sign in first");
            return;
        }

        DocumentReference commentRef = firestore.collection("commentReview")
                .document(commentId);

        firestore.runTransaction(transaction -> {
                    DocumentSnapshot snapshot = transaction.get(commentRef);

                    if (!snapshot.exists()) {
                        throw new IllegalStateException("Comment does not exist.");
                    }

                    String ownerId = snapshot.getString("userId");

                    if (!currentUserId.equals(ownerId)) {
                        throw new SecurityException("You can only delete your own comments.");
                    }

                    transaction.delete(commentRef);

                    return null;

                }).addOnSuccessListener(result -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    // LIKE / UNLIKE COMMENT
    public void toggleCommentLike(
            String userId,
            String commentId,
            boolean shouldLike,
            ResultCallback<Void> callback
    ) {
        String likeDocId = userId + "_" + commentId;

        DocumentReference likeRef = firestore.collection("likedComments")
                .document(likeDocId);

        DocumentReference commentRef = firestore.collection("commentReview")
                .document(commentId);

        firestore.runTransaction(transaction -> {
                    DocumentSnapshot likeSnapshot = transaction.get(likeRef);
                    DocumentSnapshot commentSnapshot = transaction.get(commentRef);

                    if (!commentSnapshot.exists()) {
                        throw new IllegalStateException("Comment does not exist.");
                    }

                    if (shouldLike && !likeSnapshot.exists()) {
                        Map<String, Object> likeData = new HashMap<>();
                        likeData.put("userId", userId);
                        likeData.put("commentId", commentId);

                        transaction.set(likeRef, likeData);
                        transaction.update(commentRef, "noLikes", FieldValue.increment(1));

                    } else if (!shouldLike && likeSnapshot.exists()) {
                        transaction.delete(likeRef);
                        transaction.update(commentRef, "noLikes", FieldValue.increment(-1));
                    }

                    return null;
                }).addOnSuccessListener(result -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    public void getLikedCommentIds(String userId, ResultCallback<List<String>> callback) {
        if (userId == null || userId.isEmpty()) {
            callback.onSuccess(Collections.emptyList());
            return;
        }

        firestore.collection("likedComments")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    List<String> commentIds = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String commentId = doc.getString("commentId");
                        if (commentId != null) {
                            commentIds.add(commentId);
                        }
                    }
                    callback.onSuccess(commentIds);
                })
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    // 8. CUSTOM LISTS
    public void saveBookList(BookList list, ResultCallback<BookList> callback) {
        DocumentReference ref = (list.listId == null || list.listId.isEmpty())
                ? firestore.collection("list").document()
                : firestore.collection("list").document(list.listId);
        list.listId = ref.getId();
        ref.set(list)
                .addOnSuccessListener(unused -> callback.onSuccess(list))
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    public void deleteBookList(String listId, ResultCallback<Void> callback) {
        if (listId == null || listId.isEmpty()) {
            callback.onError("Invalid list ID");
            return;
        }
        firestore.collection("list").document(listId)
                .delete()
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    public void isListLikedByUser(String userId, String listId, ResultCallback<Boolean> callback) {
        if (userId == null || listId == null || listId.isEmpty()) {
            callback.onSuccess(false);
            return;
        }
        String likeDocId = userId + "_" + listId;
        firestore.collection("likedLists").document(likeDocId)
                .get()
                .addOnSuccessListener(snapshot -> callback.onSuccess(snapshot.exists()))
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    public void toggleListLike(String userId, String listId, boolean shouldLike, ResultCallback<Void> callback) {
        if (userId == null || listId == null || listId.isEmpty()) {
            callback.onError("Invalid list or user ID");
            return;
        }
        String likeDocId = userId + "_" + listId;
        DocumentReference likeRef = firestore.collection("likedLists").document(likeDocId);
        DocumentReference listRef = firestore.collection("list").document(listId);

        WriteBatch batch = firestore.batch();
        if (shouldLike) {
            batch.set(likeRef, new LikedList(likeDocId, userId, listId));
            batch.update(listRef, "noLikes", FieldValue.increment(1));
        } else {
            batch.delete(likeRef);
            batch.update(listRef, "noLikes", FieldValue.increment(-1));
        }
        batch.commit()
                .addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    // 9. FOLLOWING
    public void getMutualFriends(String currentUserId, String currentUsername, Map<String, String> knownUidToUsername, ResultCallback<Set<String>> callback) {
        if (currentUserId == null || currentUserId.isEmpty()) {
            callback.onSuccess(Collections.emptySet());
            return;
        }

        String cleanMyUsername = currentUsername != null
                ? currentUsername.trim().replace("@", "").toLowerCase(java.util.Locale.ROOT)
                : "";

        // 1. Get the list of users that currentUser follows
        firestore.collection("following").document(currentUserId)
                .get()
                .addOnSuccessListener(myDoc -> {List<String> rawIFollow = myDoc.exists() ? (List<String>) myDoc.get("following") : null;
                    if (rawIFollow == null || rawIFollow.isEmpty()) {
                        callback.onSuccess(Collections.emptySet());
                        return;
                    }

                    Set<String> iFollowSet = new HashSet<>();
                    for (String s : rawIFollow) {
                        if (s != null) {
                            iFollowSet.add(s.trim().replace("@", "").toLowerCase(java.util.Locale.ROOT));
                        }
                    }

                    firestore.collection("following").get()
                            .addOnSuccessListener(allFollowDocs -> {
                                Set<String> mutuals = new HashSet<>();
                                for (DocumentSnapshot doc : allFollowDocs.getDocuments()) {
                                    String otherUid = doc.getId();
                                    if (otherUid.equals(currentUserId)) continue;

                                    String otherUsername = knownUidToUsername != null
                                            ? knownUidToUsername.getOrDefault(otherUid, "")
                                            : "";

                                    boolean iFollowThem = iFollowSet.contains(otherUid.toLowerCase(java.util.Locale.ROOT))
                                            || (!otherUsername.isEmpty() && iFollowSet.contains(otherUsername));

                                    if (!iFollowThem) continue;

                                    List<String> theirFollowing = (List<String>) doc.get("following");
                                    if (theirFollowing != null) {
                                        for (String target : theirFollowing) {
                                            if (target == null) continue;
                                            String cleanTarget = target.trim().replace("@", "").toLowerCase(java.util.Locale.ROOT);
                                            if (cleanTarget.equals(currentUserId.toLowerCase(java.util.Locale.ROOT))
                                                    || (!cleanMyUsername.isEmpty() && cleanTarget.equals(cleanMyUsername))) {
                                                mutuals.add(otherUid);
                                                if (!otherUsername.isEmpty()) mutuals.add(otherUsername);
                                                break;
                                            }
                                        }
                                    }
                                }
                                callback.onSuccess(mutuals);
                            })
                            .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
                })
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    public void followUser(String currentUserId, String targetUserId, ResultCallback<Void> callback) {
        firestore.collection("following").document(currentUserId)
                .update("following", FieldValue.arrayUnion(targetUserId))
                .addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(e -> {
                    // Create document if first follow
                    Following f = new Following(currentUserId, currentUserId, Collections.singletonList(targetUserId));
                    firestore.collection("following").document(currentUserId)
                            .set(f)
                            .addOnSuccessListener(callback::onSuccess)
                            .addOnFailureListener(err -> callback.onError(err.getLocalizedMessage()));
                });
    }

    public void isFollowingUser(String currentUserId, String targetUserId, ResultCallback<Boolean> callback) {
        if (currentUserId == null || targetUserId == null) {
            callback.onSuccess(false);
            return;
        }
        firestore.collection("following").document(currentUserId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        List<String> following = (List<String>) snapshot.get("following");
                        callback.onSuccess(following != null && following.contains(targetUserId));
                    } else {
                        callback.onSuccess(false);
                    }
                })
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    public void unfollowUser(String currentUserId, String targetUserId, ResultCallback<Void> callback) {
        if (currentUserId == null || targetUserId == null) {
            callback.onSuccess(null);
            return;
        }
        firestore.collection("following").document(currentUserId)
                .update("following", FieldValue.arrayRemove(targetUserId))
                .addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    // 10. HIGHEST RATED BOOKS (queries books collection ordered by rating)
    public void getHighestRatedBooks(ResultCallback<List<BookDetail>> callback) {
        firestore.collection("books")
                .orderBy("rating", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .addOnSuccessListener(snap -> {
                    List<BookDetail> books = snap.toObjects(BookDetail.class);

                    // Only include books that have received reviews.
                    books.removeIf(book -> book.reviewCount <= 0);

                    callback.onSuccess(books);
                })
                .addOnFailureListener(e ->
                        callback.onError(e.getLocalizedMessage()));
    }


    // 11. USER READ PROGRESS ("Continue Reading")
    public void getUserReadProgress(String userId, ResultCallback<List<ReadProgress>> callback) {
        if (userId == null || userId.trim().isEmpty()) {
            callback.onSuccess(Collections.emptyList());
            return;
        }

        String cleanId = userId.trim().replace("@", "");

        getUserReviews(cleanId, new ResultCallback<List<BookReview>>() {
            @Override
            public void onSuccess(List<BookReview> reviews) {
                Set<String> userIdsToQuery = new HashSet<>();
                userIdsToQuery.add(cleanId);
                for (BookReview br : reviews) {
                    if (br.userId != null) userIdsToQuery.add(br.userId);
                }

                Map<String, ReadProgress> progressMap = new LinkedHashMap<>();
                final int[] pendingQueries = {userIdsToQuery.size()};

                for (String uid : userIdsToQuery) {
                    firestore.collection("readProgress")
                            .whereEqualTo("userId", uid)
                            .get()
                            .addOnSuccessListener(snap -> {
                                for (DocumentSnapshot doc : snap.getDocuments()) {
                                    ReadProgress p = doc.toObject(ReadProgress.class);
                                    if (p != null) {
                                        String id = p.readingId != null ? p.readingId : doc.getId();
                                        progressMap.put(id, p);
                                    }
                                }
                                pendingQueries[0]--;
                                if (pendingQueries[0] <= 0) {
                                    callback.onSuccess(new ArrayList<>(progressMap.values()));
                                }
                            })
                            .addOnFailureListener(e -> {
                                pendingQueries[0]--;
                                if (pendingQueries[0] <= 0) {
                                    callback.onSuccess(new ArrayList<>(progressMap.values()));
                                }
                            });
                }
            }

            @Override
            public void onError(String message) {
                firestore.collection("readProgress")
                        .whereEqualTo("userId", cleanId)
                        .get()
                        .addOnSuccessListener(snap -> callback.onSuccess(snap.toObjects(ReadProgress.class)))
                        .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
            }
        });
    }

    // 12. FEATURED BOOKS FROM OPEN LIBRARY (uses 30-day OkHttp disk caching)
    public void getFeaturedBooks(ResultCallback<List<Book>> callback) {
        openLibraryApi.searchBooks("subject:fiction", SEARCH_FIELDS, 10)
                .enqueue(new Callback<SearchResponse>() {
                    @Override
                    public void onResponse(
                            @NonNull Call<SearchResponse> call,
                            @NonNull Response<SearchResponse> response
                    ) {
                        if (response.isSuccessful() && response.body() != null) {
                            List<Book> books = new ArrayList<>();
                            for (SearchResponse.BookSearchDoc doc : response.body().getDocs()) {
                                String title = doc.title != null ? doc.title : "Untitled";
                                String author = doc.getPrimaryAuthor();
                                int year = doc.firstPublishYear != null ? doc.firstPublishYear : 2020;
                                String coverUrl = doc.buildCoverUrl("M");
                                books.add(new Book(
                                        null, title, author, "Open Library Work: " + doc.getWorkId(), "Fiction", year, 1000, 0f, R.drawable.the_maze_runner, coverUrl
                                ));
                            }
                            callback.onSuccess(books);
                        } else {
                            callback.onError("Failed to load featured books");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<SearchResponse> call, @NonNull Throwable t) {
                        callback.onError(t.getLocalizedMessage());
                    }
                });
    }

    // 13. LISTS (from Firestore list collection)
    public void getLists(ResultCallback<List<BookList>> callback) {
        firestore.collection("list")
                .limit(20)
                .get()
                .addOnSuccessListener(snap -> callback.onSuccess(snap.toObjects(BookList.class)))
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    public void getUserLists(String userId, ResultCallback<List<BookList>> callback) {
        if (userId == null || userId.isEmpty()) {
            callback.onSuccess(Collections.emptyList());
            return;
        }
        firestore.collection("list")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(snap -> callback.onSuccess(snap.toObjects(BookList.class)))
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }

    // 14. GET REVIEWS BY SPECIFIC USER
    public void getUserReviews(String userId, ResultCallback<List<BookReview>> callback) {
        if (userId == null || userId.trim().isEmpty()) {
            callback.onSuccess(Collections.emptyList());
            return;
        }

        String cleanId = userId.trim().replace("@", "");

        firestore.collection("reviews")
                .whereEqualTo("userId", cleanId)
                .get()
                .addOnSuccessListener(snap1 -> {
                    Map<String, BookReview> reviewMap = new LinkedHashMap<>();
                    for (DocumentSnapshot document : snap1.getDocuments()) {
                        BookReview review = document.toObject(BookReview.class);
                        if (review != null) {
                            review.reviewId = document.getId();
                            reviewMap.put(review.reviewId, review);
                        }
                    }

                    firestore.collection("reviews")
                            .whereEqualTo("username", cleanId)
                            .get()
                            .addOnSuccessListener(snap2 -> {
                                for (DocumentSnapshot document : snap2.getDocuments()) {
                                    BookReview review = document.toObject(BookReview.class);
                                    if (review != null) {
                                        review.reviewId = document.getId();
                                        reviewMap.put(review.reviewId, review);
                                    }
                                }

                                List<BookReview> reviews = new ArrayList<>(reviewMap.values());
                                Collections.sort(reviews, (r1, r2) -> {
                                    if (r1.dateReviewed == null || r2.dateReviewed == null) return 0;
                                    return r2.dateReviewed.compareTo(r1.dateReviewed);
                                });

                                callback.onSuccess(reviews);
                            })
                            .addOnFailureListener(e -> {
                                List<BookReview> reviews = new ArrayList<>(reviewMap.values());
                                callback.onSuccess(reviews);
                            });
                })
                .addOnFailureListener(e -> callback.onError(e.getLocalizedMessage()));
    }
}