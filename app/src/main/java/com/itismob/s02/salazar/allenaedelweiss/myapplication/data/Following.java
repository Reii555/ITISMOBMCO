package com.itismob.s02.salazar.allenaedelweiss.myapplication.data;

import java.util.ArrayList;
import java.util.List;

public class Following {
    public String followingId; // Same as userId (1 document per user)
    public String userId;
    public List<String> following;

    // Required empty constructor for Firestore
    public Following() {
        this.following = new ArrayList<>();
    }

    public Following(String followingId, String userId, List<String> following) {
        this.followingId = followingId;
        this.userId = userId;
        this.following = following != null ? new ArrayList<>(following) : new ArrayList<>();
    }
}
