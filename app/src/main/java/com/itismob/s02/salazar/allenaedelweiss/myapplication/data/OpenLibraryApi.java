package com.itismob.s02.salazar.allenaedelweiss.myapplication.data;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface OpenLibraryApi {
    @GET("search.json")
    Call<SearchResponse> searchBooks(
            @Query("q") String query,
            @Query("fields") String fields,
            @Query("limit") int limit
    );

    @GET("works/{workId}.json")
    Call<WorkDetailResponse> getWorkDetails(
            @Path("workId") String workId
    );
}
