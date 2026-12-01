package com.itismob.s02.salazar.allenaedelweiss.myapplication.data;


import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

public class SearchResponse {
    public List<BookSearchDoc> docs;

    public List<BookSearchDoc> getDocs() {
        return docs != null ? docs : Collections.emptyList();
    }

    public static class BookSearchDoc {
        public String key;
        public String title;

        @SerializedName("author_name")
        public List<String> authorNames;

        @SerializedName("cover_i")
        public Integer coverId;

        @SerializedName("first_publish_year")
        public Integer firstPublishYear;

        public String getWorkId() {
            return key != null ? key.replace("/works/", "") : "";
        }

        public String getPrimaryAuthor() {
            return (authorNames != null && !authorNames.isEmpty())
                    ? authorNames.get(0)
                    : "Unknown Author";
        }

        public String buildCoverUrl(String size) {
            if (coverId == null) return null;
            return "https://covers.openlibrary.org/b/id/" + coverId + "-" + size + ".jpg?default=false";
        }
    }
}