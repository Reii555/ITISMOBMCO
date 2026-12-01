package com.itismob.s02.salazar.allenaedelweiss.myapplication.data;

import android.content.Context;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import okhttp3.Cache;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class OpenLibraryClient {
    private static volatile OpenLibraryApi INSTANCE;

    public static OpenLibraryApi getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (OpenLibraryClient.class) {
                if (INSTANCE == null) {
                    INSTANCE = buildApi(context.getApplicationContext());
                }
            }
        }
        return INSTANCE;
    }

    private static OpenLibraryApi buildApi(Context appContext) {
        File cacheDir = new File(appContext.getCacheDir(), "open_library_http_cache");
        Cache httpCache = new Cache(cacheDir, 20L * 1024L * 1024L); // 20 MB disk cache

        OkHttpClient okHttp = new OkHttpClient.Builder()
                .cache(httpCache)
                .addInterceptor(chain -> {
                    Request request = chain.request().newBuilder()
                            // Replace with your app name & email for 3x higher rate limits
                            .header("User-Agent", "MyBookApp/1.0 (your-email@example.com)")
                            .build();
                    return chain.proceed(request);
                })
                .addNetworkInterceptor(chain -> {
                    Response response = chain.proceed(chain.request());
                    // Cache every Open Library response on disk for 30 days
                    return response.newBuilder()
                            .removeHeader("Pragma")
                            .removeHeader("Cache-Control")
                            .header("Cache-Control", "public, max-age=2592000")
                            .build();
                })
                .build();

        Gson gson = new GsonBuilder()
                .registerTypeAdapter(
                        WorkDetailResponse.DescriptionWrapper.class,
                        new WorkDetailResponse.DescriptionDeserializer()
                )
                .create();

        return new Retrofit.Builder()
                .baseUrl("https://openlibrary.org/")
                .client(okHttp)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(OpenLibraryApi.class);
    }
}