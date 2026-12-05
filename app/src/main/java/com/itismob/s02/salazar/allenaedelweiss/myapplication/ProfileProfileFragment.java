package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.ReadProgress;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.models.Book;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

public class ProfileProfileFragment extends Fragment {

    private BookRepository bookRepository;

    public ProfileProfileFragment() {
        // Required empty constructor
    }

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_profile_profile,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        bookRepository = new BookRepository(OpenLibraryClient.getInstance(requireContext()));

        TextView tvUsername = view.findViewById(R.id.tvProfileUsername);
        Button editBtn = view.findViewById(R.id.editBtn);
        Button logoutBtn = view.findViewById(R.id.logoutBtn);

        // load details from Firestore
        loadUserProfile();
        loadReviewCount();
        loadFollowCounts();

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null && tvUsername != null) {
            String name = currentUser.getDisplayName();
            if (name == null || name.isEmpty()) {
                name = currentUser.getEmail() != null ? currentUser.getEmail().split("@")[0] : "user";
            }
            tvUsername.setText("@" + name);
        }

        // Recent Activity RecyclerView
        RecyclerView continueReading = view.findViewById(R.id.recentActivityRecyclerView);
        if (continueReading != null) {
            continueReading.setLayoutManager(new GridLayoutManager(requireContext(), 4));

            if (currentUser != null) {
                bookRepository.getUserReadProgress(currentUser.getUid(), new BookRepository.ResultCallback<List<ReadProgress>>() {
                    @Override
                    public void onSuccess(List<ReadProgress> progressList) {
                        if (!isAdded()) return;
                        List<Book> recentBooks = new ArrayList<>();
                        if (progressList != null) {
                            for (ReadProgress rp : progressList) {
                                recentBooks.add(new Book(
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
                        continueReading.setAdapter(new BookAdapter(recentBooks, ProfileProfileFragment.this::openBookInfo));
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        continueReading.setAdapter(new BookAdapter(new ArrayList<>(), ProfileProfileFragment.this::openBookInfo));
                    }
                });
            } else {
                continueReading.setAdapter(new BookAdapter(new ArrayList<>(), this::openBookInfo));
            }
        }

        // Edit Profile
        if (editBtn != null) {
            editBtn.setOnClickListener(v -> {
                EditProfileFragment fragment = new EditProfileFragment();

                getParentFragmentManager()
                        .beginTransaction()
                        .replace(R.id.profileChildFragment, fragment)
                        .addToBackStack(null)
                        .commit();
            });
        }

        // Logout
        if (logoutBtn != null) {
            logoutBtn.setOnClickListener(v -> {
                FirebaseAuth.getInstance().signOut();
                Toast.makeText(requireContext(), "Logged out successfully!", Toast.LENGTH_SHORT).show();

                Intent intent = new Intent(requireActivity(), MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                requireActivity().finish();
            });
        }
    }

    private void openBookInfo(Book book) {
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

        getParentFragmentManager()
                .beginTransaction()
                .replace(R.id.profileChildFragment, fragment)
                .addToBackStack(null)
                .commit();
    }


    private void loadUserProfile() {

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {
            return;
        }

        String userId = currentUser.getUid();

        TextView tvUsername = getView().findViewById(R.id.tvProfileUsername);
        TextView tvBio = getView().findViewById(R.id.tvProfileBio);
        ImageView profileImage = getView().findViewById(R.id.profileImageIV);

        TextView numReviewsTV = getView().findViewById(R.id.numReviewsTV);
        TextView numFollowersTV = getView().findViewById(R.id.numFollowersTV);
        TextView numFollowingTV = getView().findViewById(R.id.numFollowingTV);

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    if (!isAdded() || getView() == null) {
                        return;
                    }

                    if (documentSnapshot.exists()) {

                        User user = documentSnapshot.toObject(User.class);

                        if (user != null) {

                            // username
                            String username = user.getUsername();

                            if (username != null && !username.isEmpty()) {
                                if (username.startsWith("@")) {
                                    tvUsername.setText(username);
                                } else {
                                    tvUsername.setText("@" + username);
                                }
                            }

                            // bio
                            String bio = user.getBio();

                            if (bio != null && !bio.isEmpty()) {
                                tvBio.setText(bio);
                            } else {
                                tvBio.setText("Recommend ur favorite book!");
                            }

                            // profile picture
                            String imageUrl = user.getProfilePictureUrl();

                            if (imageUrl != null && !imageUrl.isEmpty()) {
                                Glide.with(this)
                                        .load(imageUrl)
                                        .placeholder(R.drawable.profile)
                                        .error(R.drawable.profile)
                                        .into(profileImage);
                            }
                        }

                    } else {
                        // Fallback if the Firestore document does not exist
                        String username = currentUser.getDisplayName();

                        if (username == null || username.isEmpty()) {
                            username = currentUser.getEmail().split("@")[0];
                        }

                        tvUsername.setText("@" + username);
                    }

                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;

                    Toast.makeText(
                            requireContext(),
                            "Failed to load profile: " + e.getMessage(),
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }

    private void loadReviewCount() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {
            return;
        }

        String userId = currentUser.getUid();

        FirebaseFirestore.getInstance()
                .collection("reviews")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!isAdded()) return;

                    TextView numReviewsTV = requireView()
                            .findViewById(R.id.numReviewsTV);

                    numReviewsTV.setText(
                            String.valueOf(querySnapshot.size())
                    );
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;

                    Toast.makeText(
                            requireContext(),
                            "Failed to load review count",
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }


    private void loadFollowCounts() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {
            return;
        }

        String userId = currentUser.getUid();
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // FOLLOWING
        db.collection("following")
                .document(userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!isAdded() || getView() == null) return;

                    int followingCount = 0;

                    if (snapshot.exists()) {
                        Object data = snapshot.get("following");

                        if (data instanceof List<?>) {
                            followingCount = ((List<?>) data).size();
                        }
                    }

                    TextView followingTV = requireView()
                            .findViewById(R.id.numFollowingTV);

                    followingTV.setText(String.valueOf(followingCount));
                });

        // FOLLOWERS
        db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(userSnapshot -> {
                    if (!isAdded() || getView() == null) return;

                    String username = userSnapshot.getString("username");

                    if (username == null || username.isEmpty()) return;

                    db.collection("following")
                            .whereArrayContains("following", username)
                            .get()
                            .addOnSuccessListener(snapshot -> {
                                if (!isAdded() || getView() == null) return;

                                int followersCount = snapshot.size();

                                TextView followersTV = requireView()
                                        .findViewById(R.id.numFollowersTV);

                                followersTV.setText(String.valueOf(followersCount));

                            });
                });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadReviewCount();
        loadFollowCounts();
    }
}
