package com.itismob.s02.salazar.allenaedelweiss.myapplication.data;

import android.content.Context;
import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.BuildConfig;

import java.util.Arrays;
import java.util.Collections;

public class EmulatorDataSeeder {

    private static final String TAG = "EmulatorDataSeeder";

    public interface SeedCallback {
        void onSeedComplete(boolean success, String message);
    }

    /**
     * Safety-guarded seeder that ONLY runs if BuildConfig.DEBUG is true.
     */
    public static void seedIfEmulatorActive(Context context, SeedCallback callback) {
        if (!BuildConfig.DEBUG) {
            String errorMsg = "SAFETY GUARD: Seeder blocked in release build!";
            Log.e(TAG, errorMsg);
            if (callback != null) callback.onSeedComplete(false, errorMsg);
            return;
        }

        performSeeding(context, callback);
    }

    private static void performSeeding(Context context, SeedCallback callback) {
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        FirebaseAuth mAuth = FirebaseAuth.getInstance();

        Log.i(TAG, "Starting Firebase Emulator Data Seeding...");

        // 1. Seed Books Collection
        BookDetail book1 = new BookDetail(
                "the_maze_runner",
                "The Maze Runner",
                "James Dashner",
                Arrays.asList("Sci-Fi", "Dystopian", "Action"),
                "Thomas wakes up with no memory in the Glade, surrounded by teenage boys and a shifting maze.",
                "2009",
                "https://covers.openlibrary.org/b/id/11181286-L.jpg"
        );
        book1.rating = 4.8f;
        book1.reviewCount = 15;

        BookDetail book2 = new BookDetail(
                "the_scorch_trials",
                "The Scorch Trials",
                "James Dashner",
                Arrays.asList("Sci-Fi", "Dystopian", "Survival"),
                "Thomas and the Gladers must cross a virus-ravaged desert wasteland filled with murderous infected humans.",
                "2010",
                "https://covers.openlibrary.org/b/id/11181289-L.jpg"
        );
        book2.rating = 4.9f;
        book2.reviewCount = 12;

        BookDetail book3 = new BookDetail(
                "orv1",
                "Omniscient Reader's Viewpoint, Vol. 1",
                "SingNsong",
                Arrays.asList("Action", "Fantasy", "Apocalypse"),
                "Ordinary office worker Dokja Kim's real world transforms into the exact setting of an apocalyptic web novel.",
                "2021",
                "https://covers.openlibrary.org/b/id/12838910-L.jpg"
        );
        book3.rating = 4.95f;
        book3.reviewCount = 25;

        firestore.collection("books").document(book1.bookId).set(book1)
                .addOnSuccessListener(v -> Log.d(TAG, "Seeded book: " + book1.bookId))
                .addOnFailureListener(e -> Log.e(TAG, "Failed book seed: " + e.getLocalizedMessage()));

        firestore.collection("books").document(book2.bookId).set(book2)
                .addOnSuccessListener(v -> Log.d(TAG, "Seeded book: " + book2.bookId))
                .addOnFailureListener(e -> Log.e(TAG, "Failed book seed: " + e.getLocalizedMessage()));

        firestore.collection("books").document(book3.bookId).set(book3)
                .addOnSuccessListener(v -> Log.d(TAG, "Seeded book: " + book3.bookId))
                .addOnFailureListener(e -> Log.e(TAG, "Failed book seed: " + e.getLocalizedMessage()));

        // 2. Seed Reviews Collection
        BookReview review1 = new BookReview(
                "user_davidehrlich",
                "davidehrlich",
                "the_maze_runner",
                "The Maze Runner",
                "James Dashner",
                "https://covers.openlibrary.org/b/id/11181286-L.jpg",
                5,
                "BEST DYSTOPIAN NOVEL EVER. I wish I could read this again for the first time!"
        );
        review1.reviewId = "rev_001";
        review1.noLikes = 128;

        BookReview review2 = new BookReview(
                "user_kdj_kewl",
                "KDJZoKewl",
                "orv1",
                "Omniscient Reader's Viewpoint, Vol. 1",
                "SingNsong",
                "https://covers.openlibrary.org/b/id/12838910-L.jpg",
                5,
                "Absolute masterpiece web novel! The survival stakes are through the roof."
        );
        review2.reviewId = "rev_002";
        review2.noLikes = 42;

        BookReview review3 = new BookReview(
                "user_sarah_reads",
                "sarah_reads",
                "the_scorch_trials",
                "The Scorch Trials",
                "James Dashner",
                "https://covers.openlibrary.org/b/id/11181289-L.jpg",
                4,
                "Action packed sequel! High stakes survival and fantastic plot twists."
        );
        review3.reviewId = "rev_003";
        review3.noLikes = 19;

        firestore.collection("reviews").document(review1.reviewId).set(review1)
                .addOnSuccessListener(v -> Log.d(TAG, "Seeded review: " + review1.reviewId))
                .addOnFailureListener(e -> Log.e(TAG, "Failed review seed: " + e.getLocalizedMessage()));

        firestore.collection("reviews").document(review2.reviewId).set(review2);
        firestore.collection("reviews").document(review3.reviewId).set(review3);

        // 3. Seed Read Progress Collection
        ReadProgress p1 = new ReadProgress(
                "user_davidehrlich_the_maze_runner",
                "user_davidehrlich",
                "the_maze_runner",
                ReadProgress.STATUS_REVIEWED,
                "The Maze Runner",
                "James Dashner",
                "https://covers.openlibrary.org/b/id/11181286-L.jpg"
        );

        ReadProgress p2 = new ReadProgress(
                "user_sarah_reads_the_scorch_trials",
                "user_sarah_reads",
                "the_scorch_trials",
                ReadProgress.STATUS_CONTINUE_READING,
                "The Scorch Trials",
                "James Dashner",
                "https://covers.openlibrary.org/b/id/11181289-L.jpg"
        );

        firestore.collection("readProgress").document(p1.readingId).set(p1);
        firestore.collection("readProgress").document(p2.readingId).set(p2);

        // 4. Seed Lists Collection
        BookList.BookSummary s1 = new BookList.BookSummary(
                "the_maze_runner",
                "The Maze Runner",
                "James Dashner",
                "https://covers.openlibrary.org/b/id/11181286-L.jpg"
        );
        BookList.BookSummary s2 = new BookList.BookSummary(
                "the_scorch_trials",
                "The Scorch Trials",
                "James Dashner",
                "https://covers.openlibrary.org/b/id/11181289-L.jpg"
        );

        BookList list1 = new BookList(
                "user_davidehrlich",
                "Must-Read Dystopian & Sci-Fi Masterpieces",
                "The ultimate collection of gripping dystopian novels compiled from community choices",
                Arrays.asList("dystopian", "scifi", "top100"),
                Arrays.asList(s1, s2)
        );
        list1.listId = "list_001";
        list1.noLikes = 1420;

        BookList list2 = new BookList(
                "user_sarah_reads",
                "Essential YA Action & Survival Series",
                "Best high-stakes survival and action adventures for book lovers",
                Arrays.asList("ya", "survival", "action"),
                Collections.singletonList(s2)
        );
        list2.listId = "list_002";
        list2.noLikes = 890;

        firestore.collection("list").document(list1.listId).set(list1)
                .addOnSuccessListener(v -> Log.d(TAG, "Seeded list: " + list1.listId))
                .addOnFailureListener(e -> Log.e(TAG, "Failed list seed: " + e.getLocalizedMessage()));

        firestore.collection("list").document(list2.listId).set(list2);

        // 5. Seed Test Users into Auth Emulator
        createAuthTestUser(mAuth, "davidehrlich@example.com", "password123", "davidehrlich");
        createAuthTestUser(mAuth, "sarah_reads@example.com", "password123", "sarah_reads");
        createAuthTestUser(mAuth, "kdj_kewl@example.com", "password123", "KDJZoKewl");

        String successMsg = "Emulator Data Seeding Triggered!";
        Log.i(TAG, successMsg);
        if (callback != null) callback.onSeedComplete(true, successMsg);
    }

    private static void createAuthTestUser(FirebaseAuth mAuth, String email, String password, String displayName) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            user.updateProfile(new UserProfileChangeRequest.Builder()
                                    .setDisplayName(displayName)
                                    .build());
                        }
                    }
                });
    }
}
