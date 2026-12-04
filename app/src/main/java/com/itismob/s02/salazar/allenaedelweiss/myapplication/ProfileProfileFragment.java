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

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.ReadProgress;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.models.Book;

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
        Button logoutBtn = view.findViewById(R.id.logoutBtn);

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
}
