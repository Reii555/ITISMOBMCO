package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookDetail;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.BookRepository;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.OpenLibraryClient;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.data.SearchResponse;
import com.itismob.s02.salazar.allenaedelweiss.myapplication.models.Book;

import java.util.ArrayList;
import java.util.List;

public class SearchFragment extends Fragment {

    private EditText searchInputET;
    private TextView searchTitleTv;
    private LinearLayout optionGenre;
    private LinearLayout optionHighestRated;
    private LinearLayout browseSectionContainer;
    private RecyclerView rvSearchResults;
    private SearchAdapter searchAdapter;

    private BookRepository bookRepository;
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    private final List<Book> allBooks = new ArrayList<>();
    private boolean isForRating = false;

    public SearchFragment() {
        // Required empty public constructor
    }

    public static SearchFragment newInstance(boolean isForRating) {
        SearchFragment fragment = new SearchFragment();
        Bundle args = new Bundle();
        args.putBoolean("is_for_rating", isForRating);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            isForRating = getArguments().getBoolean("is_for_rating", false);
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        bookRepository = new BookRepository(OpenLibraryClient.getInstance(requireContext()));

        allBooks.clear();

        searchInputET = view.findViewById(R.id.searchInputET);
        optionGenre = view.findViewById(R.id.optionGenre);
        optionHighestRated = view.findViewById(R.id.optionHighestRated);
        browseSectionContainer = view.findViewById(R.id.sectionContainerBrowse);
        rvSearchResults = view.findViewById(R.id.searchResultsRV);

        searchTitleTv = view.findViewById(R.id.searchTitleTv);

        if (isForRating) {
            searchTitleTv.setText("Find Books to Rate");
        } else {
            searchTitleTv.setText("Search");
        }

        searchAdapter = new SearchAdapter(new ArrayList<>(), book -> {
            if (isForRating) {
                getParentFragmentManager()
                        .beginTransaction()
                        .replace(R.id.homeFragment, RateFragment.newInstance(book))
                        .addToBackStack(null)
                        .commit();
            } else {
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
                        .replace(R.id.homeFragment, fragment)
                        .addToBackStack(null)
                        .commit();
            }
        });

        rvSearchResults.setLayoutManager(new LinearLayoutManager(getContext()));
        rvSearchResults.setAdapter(searchAdapter);

        searchInputET.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String query = searchInputET.getText().toString().trim();
                performLiveSearch(query);
                return true;
            }
            return false;
        });

        searchInputET.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim();
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }

                if (query.length() < 2) {
                    browseSectionContainer.setVisibility(View.VISIBLE);
                    rvSearchResults.setVisibility(View.GONE);
                } else {
                    // Debounce 400ms
                    searchRunnable = () -> performLiveSearch(query);
                    searchHandler.postDelayed(searchRunnable, 400);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        optionGenre.setOnClickListener(v -> handleBrowseCategory("Genre"));
        optionHighestRated.setOnClickListener(v -> handleBrowseCategory("Highest rated"));
    }

    private void performLiveSearch(String query) {
        if (query == null || query.trim().length() < 2) {
            browseSectionContainer.setVisibility(View.VISIBLE);
            rvSearchResults.setVisibility(View.GONE);
            return;
        }

        browseSectionContainer.setVisibility(View.GONE);
        rvSearchResults.setVisibility(View.VISIBLE);

        bookRepository.searchBooks(query, new BookRepository.ResultCallback<List<SearchResponse.BookSearchDoc>>() {
            @Override
            public void onSuccess(List<SearchResponse.BookSearchDoc> docs) {
                if (!isAdded()) return;

                List<Book> searchResults = new ArrayList<>();
                for (SearchResponse.BookSearchDoc doc : docs) {
                    String title = doc.title != null ? doc.title : "Untitled";
                    String author = doc.getPrimaryAuthor();
                    int year = doc.firstPublishYear != null ? doc.firstPublishYear : 2020;
                    String coverUrl = doc.buildCoverUrl("M");
                    String description = "First published in " + year + " • Work ID: " + doc.getWorkId();

                    searchResults.add(new Book(
                            null,
                            title,
                            author,
                            description,
                            doc.getPrimaryGenre(),
                            year,
                            doc.getPopularity(),
                            doc.getRating(),
                            R.drawable.the_maze_runner,
                            coverUrl
                    ));
                }

                if (searchResults.isEmpty()) {
                    filterLocalResults(query);
                } else {
                    searchAdapter.updateData(searchResults);
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                filterLocalResults(query);
            }
        });
    }

    private void filterLocalResults(String query) {
        List<Book> matchingBooks = new ArrayList<>();
        for (Book book : allBooks) {
            if (book.getTitle().toLowerCase().contains(query.toLowerCase()) ||
                    book.getAuthor().toLowerCase().contains(query.toLowerCase()) ||
                    book.getDescription().toLowerCase().contains(query.toLowerCase()) ||
                    book.getGenre().toLowerCase().contains(query.toLowerCase())) {
                matchingBooks.add(book);
            }
        }
        searchAdapter.updateData(matchingBooks);
    }


    private void handleBrowseCategory(String category) {
        switch (category) {
            case "Genre":
                showSortDialog("Select Genre",
                        new String[]{"Fantasy", "Romance", "Mystery",
                                "Horror", "Science Fiction", "Thriller"},
                        (dialog, which) -> {
                            String[] genres = {
                                    "fantasy", "romance", "mystery",
                                    "horror", "science_fiction", "thriller"
                            };
                            loadBrowseBooks("subject:" + genres[which], null);
                        });
                break;

            case "Highest rated":
                browseSectionContainer.setVisibility(View.GONE);
                rvSearchResults.setVisibility(View.VISIBLE);

                bookRepository.getHighestRatedBooks(
                        new BookRepository.ResultCallback<List<BookDetail>>() {
                            @Override
                            public void onSuccess(List<BookDetail> books) {
                                if (!isAdded()) return;

                                List<Book> highestRatedBooks = new ArrayList<>();

                                for (BookDetail detail : books) {
                                    String title = detail.title != null
                                            ? detail.title : "Untitled";

                                    String author = detail.author != null
                                            ? detail.author : "Unknown Author";

                                    String description = detail.description != null
                                            ? detail.description : "No description available.";

                                    String genre = (detail.genre != null && !detail.genre.isEmpty())
                                            ? detail.genre.get(0) : "Unknown";

                                    String coverUrl = detail.coverImage;

                                    int year = 0;
                                    if (detail.publishDate != null) {
                                        java.util.regex.Matcher matcher =
                                                java.util.regex.Pattern.compile("\\d{4}")
                                                        .matcher(detail.publishDate);

                                        if (matcher.find()) {
                                            year = Integer.parseInt(matcher.group());
                                        }
                                    }

                                    highestRatedBooks.add(new Book(
                                            detail.bookId,
                                            title,
                                            author,
                                            description,
                                            genre,
                                            year,
                                            detail.reviewCount,
                                            detail.rating,
                                            R.drawable.the_maze_runner,
                                            coverUrl
                                    ));
                                }

                                displayCategoryResults(highestRatedBooks);

                                if (highestRatedBooks.isEmpty()) {
                                    android.widget.Toast.makeText(
                                            requireContext(),
                                            "No rated books found yet.",
                                            android.widget.Toast.LENGTH_SHORT
                                    ).show();
                                }
                            }

                            @Override
                            public void onError(String message) {
                                if (!isAdded()) return;

                                android.widget.Toast.makeText(
                                        requireContext(),
                                        "Failed to load highest-rated books: " + message,
                                        android.widget.Toast.LENGTH_LONG
                                ).show();
                            }
                        }
                );
                break;
        }
    }


    private void loadBrowseBooks(String query, String sort) {
        browseSectionContainer.setVisibility(View.GONE);
        rvSearchResults.setVisibility(View.VISIBLE);

        bookRepository.searchBooks(
                query,
                new BookRepository.ResultCallback<List<SearchResponse.BookSearchDoc>>() {
                    @Override
                    public void onSuccess(List<SearchResponse.BookSearchDoc> docs) {
                        if (!isAdded()) return;

                        List<Book> books = new ArrayList<>();

                        for (SearchResponse.BookSearchDoc doc : docs) {
                            String title = doc.title != null ? doc.title : "Untitled";
                            String author = doc.getPrimaryAuthor();
                            int year = doc.firstPublishYear != null
                                    ? doc.firstPublishYear : 0;

                            books.add(new Book(
                                    null,
                                    title,
                                    author,
                                    "First published in " + year,
                                    doc.getPrimaryGenre(),
                                    year,
                                    doc.getPopularity(),
                                    doc.getRating(),
                                    R.drawable.the_maze_runner,
                                    doc.buildCoverUrl("M")
                            ));
                        }

                        searchAdapter.updateData(books);
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;

                        searchAdapter.updateData(new ArrayList<>());
                    }
                }
        );
    }

    private void showSortDialog(String title, String[] options, DialogInterface.OnClickListener listener) {
        new AlertDialog.Builder(requireContext())
                .setTitle(title)
                .setItems(options, listener)
                .show();
    }

    private void displayCategoryResults(List<Book> books) {
        browseSectionContainer.setVisibility(View.GONE);
        rvSearchResults.setVisibility(View.VISIBLE);
        searchAdapter.updateData(books);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (searchRunnable != null) {
            searchHandler.removeCallbacks(searchRunnable);
        }
    }
}
