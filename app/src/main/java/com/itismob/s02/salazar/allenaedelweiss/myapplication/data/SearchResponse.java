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
        @SerializedName("subject")
        public List<String> subject;

        @SerializedName("author_name")
        public List<String> authorNames;

        @SerializedName("cover_i")
        public Integer coverId;

        @SerializedName("first_publish_year")
        public Integer firstPublishYear;

        @SerializedName("ratings_average")
        public Float ratingsAverage;

        @SerializedName("ratings_count")
        public Integer ratingsCount;

        @SerializedName("want_to_read_count")
        public Integer wantToReadCount;

        @SerializedName("currently_reading_count")
        public Integer currentlyReadingCount;

        @SerializedName("already_read_count")
        public Integer alreadyReadCount;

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

        public String getPrimaryGenre() {
            return (subject != null && !subject.isEmpty())
                    ? subject.get(0)
                    : "Unknown";
        }

        public float getRating() {
            return ratingsAverage != null ? ratingsAverage : 0f;
        }

        public int getPopularity() {
            int wantToRead = wantToReadCount != null ? wantToReadCount : 0;
            int currentlyReading = currentlyReadingCount != null ? currentlyReadingCount : 0;
            int alreadyRead = alreadyReadCount != null ? alreadyReadCount : 0;

            return wantToRead + currentlyReading + alreadyRead;
        }
    }
}