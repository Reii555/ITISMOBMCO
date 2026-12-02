package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookList;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.homechildfragment.homelistfragment.MyListRecyclerViewAdapter;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.models.Book;

import java.util.ArrayList;
import java.util.List;

public class ProfileListsFragment extends Fragment {

    private RecyclerView rvProfileLists;
    private TextView noListsTv;
    private BookRepository bookRepository;

    public ProfileListsFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile_lists, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        bookRepository = new BookRepository(OpenLibraryClient.getInstance(requireContext()));

        Button btnCreateList = view.findViewById(R.id.btnCreateList);
        rvProfileLists = view.findViewById(R.id.rvProfileLists);
        noListsTv = view.findViewById(R.id.noListsTv);

        if (btnCreateList != null) {
            btnCreateList.setOnClickListener(v -> showCreateListDialog());
        }

        loadUserLists();
    }

    public void showCreateListDialog() {
        CreateListDialogFragment dialog = new CreateListDialogFragment();
        dialog.setOnListCreatedListener(this::loadUserLists);
        dialog.show(getChildFragmentManager(), "CreateListDialog");
    }

    private void loadUserLists() {
        bookRepository.getLists(new BookRepository.ResultCallback<List<BookList>>() {
            @Override
            public void onSuccess(List<BookList> firestoreLists) {
                if (!isAdded()) return;

                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

                if (firestoreLists != null && !firestoreLists.isEmpty()) {
                    List<UserList> userLists = new ArrayList<>();
                    for (BookList bl : firestoreLists) {
                        List<Book> books = new ArrayList<>();
                        if (bl.books != null) {
                            for (BookList.BookSummary bs : bl.books) {
                                books.add(new Book(
                                        bs.title != null ? bs.title : "Untitled",
                                        bs.author != null ? bs.author : "Unknown",
                                        "",
                                        0f,
                                        R.drawable.the_maze_runner
                                ));
                            }
                        }
                        userLists.add(new UserList(
                                bl.title != null ? bl.title : "Untitled List",
                                user != null && user.getDisplayName() != null ? user.getDisplayName() : "me",
                                R.drawable.profile,
                                bl.description != null ? bl.description : "",
                                "(created on WormBoxd)",
                                books,
                                bl.noLikes,
                                bl.genre
                        ));
                    }

                    if (!userLists.isEmpty()) {
                        if (noListsTv != null) noListsTv.setVisibility(View.GONE);
                        if (rvProfileLists != null) {
                            rvProfileLists.setVisibility(View.VISIBLE);
                            rvProfileLists.setLayoutManager(new LinearLayoutManager(getContext()));
                            rvProfileLists.setAdapter(new MyListRecyclerViewAdapter(userLists));
                        }
                    } else {
                        showEmptyLists();
                    }
                } else {
                    showEmptyLists();
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                showEmptyLists();
            }
        });
    }

    private void showEmptyLists() {
        if (noListsTv != null) noListsTv.setVisibility(View.VISIBLE);
        if (rvProfileLists != null) rvProfileLists.setVisibility(View.GONE);
    }
}
