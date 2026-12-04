package com.itismob.s02.salazar.allenaedelweiss.myapplication.homechildfragment.homelistfragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.ListDataGenerator;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.R;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.UserList;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookList;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.models.Book;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HomeListFragment extends Fragment {

    private MyListRecyclerViewAdapter popularAdapter;
    private MyListRecyclerViewAdapter friendsAdapter;
    private BookRepository bookRepository;

    public HomeListFragment() {
        // Required empty public constructor
    }

    public static HomeListFragment newInstance() {
        return new HomeListFragment();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        bookRepository = new BookRepository(OpenLibraryClient.getInstance(requireContext()));

        RecyclerView rvPopular = view.findViewById(R.id.rvPopular);
        RecyclerView rvFromFriends = view.findViewById(R.id.rvFromFriends);

        popularAdapter = new MyListRecyclerViewAdapter(new ArrayList<>());
        friendsAdapter = new MyListRecyclerViewAdapter(new ArrayList<>());

        if (rvPopular != null) {
            rvPopular.setLayoutManager(new LinearLayoutManager(getContext()));
            rvPopular.setNestedScrollingEnabled(false);
            rvPopular.setAdapter(popularAdapter);
        }

        if (rvFromFriends != null) {
            rvFromFriends.setLayoutManager(new LinearLayoutManager(getContext()));
            rvFromFriends.setNestedScrollingEnabled(false);
            rvFromFriends.setAdapter(friendsAdapter);
        }

        loadLists();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadLists();
    }

    private void loadLists() {
        bookRepository.getLists(new BookRepository.ResultCallback<List<BookList>>() {
            @Override
            public void onSuccess(List<BookList> firestoreLists) {
                if (!isAdded()) return;

                if (firestoreLists != null && !firestoreLists.isEmpty()) {
                    List<UserList> convertedLists = new ArrayList<>();
                    FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

                    for (BookList bl : firestoreLists) {
                        List<Book> books = new ArrayList<>();
                        if (bl.books != null) {
                            for (BookList.BookSummary bs : bl.books) {
                                String coverUrl = bs.coverImage;
                                books.add(new Book(
                                        bs.bookId,
                                        bs.title != null ? bs.title : "Untitled",
                                        bs.author != null ? bs.author : "Unknown",
                                        "",
                                        "General",
                                        2020,
                                        1000,
                                        0f,
                                        R.drawable.the_maze_runner,
                                        coverUrl
                                ));
                            }
                        }

                        String displayAuthor = bl.userId != null ? bl.userId : "community";
                        if (currentUser != null && currentUser.getUid().equals(bl.userId)) {
                            if (currentUser.getDisplayName() != null && !currentUser.getDisplayName().isEmpty()) {
                                displayAuthor = currentUser.getDisplayName();
                            } else if (currentUser.getEmail() != null && !currentUser.getEmail().isEmpty()) {
                                displayAuthor = currentUser.getEmail().split("@")[0];
                            } else {
                                displayAuthor = "me";
                            }
                        }

                        convertedLists.add(new UserList(
                                bl.listId,
                                bl.userId,
                                bl.title != null ? bl.title : "Untitled List",
                                displayAuthor,
                                R.drawable.otherpfp,
                                bl.description != null ? bl.description : "",
                                "(created on WormBoxd)",
                                books,
                                bl.noLikes,
                                bl.genre
                        ));
                    }

                    List<UserList> popularLists = new ArrayList<>(convertedLists);
                    Collections.sort(popularLists, (l1, l2) -> Integer.compare(l2.getLikes(), l1.getLikes()));

                    popularAdapter.updateData(popularLists);
                    friendsAdapter.updateData(convertedLists);
                } else {
                    useFallbackData();
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                useFallbackData();
            }
        });
    }

    private void useFallbackData() {
        List<UserList> popularLists = ListDataGenerator.getPopularLists();
        List<UserList> friendsLists = ListDataGenerator.getFriendsLists();
        if (popularAdapter != null) popularAdapter.updateData(popularLists);
        if (friendsAdapter != null) friendsAdapter.updateData(friendsLists);
    }
}
