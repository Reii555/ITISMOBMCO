
package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class EditProfileFragment extends Fragment {

    private EditText usernameET, bioET;
    private ShapeableImageView profileImageIV;
    private Button editProfileBtn, saveProfileBtn;
    private ImageButton backBtn;

    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    private String profilePictureUrl = "";

    public EditProfileFragment() {
        // Required empty constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_profile_edit,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        // Firebase
        db = FirebaseFirestore.getInstance();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        // Connect XML views
        usernameET = view.findViewById(R.id.usernameET);
        bioET = view.findViewById(R.id.bioET);
        profileImageIV = view.findViewById(R.id.profileImageIV);

        editProfileBtn = view.findViewById(R.id.editProfileBtn);
        saveProfileBtn = view.findViewById(R.id.saveProfileBtn);
        backBtn = view.findViewById(R.id.backBtn);

        // Back button
        backBtn.setOnClickListener(v ->
                getParentFragmentManager().popBackStack()
        );

        // Load existing profile
        loadProfile();

        // Change profile picture
        editProfileBtn.setOnClickListener(v ->
                showImageUrlDialog()
        );

        // Save profile
        saveProfileBtn.setOnClickListener(v ->
                saveProfile()
        );
    }

    private void loadProfile() {

        if (currentUser == null) return;

        String uid = currentUser.getUid();

        db.collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(document -> {

                    if (!isAdded()) return;

                    if (document.exists()) {

                        String username = document.getString("username");
                        String bio = document.getString("bio");
                        String imageUrl = document.getString("profilePictureUrl");

                        if (username != null) {
                            usernameET.setText("@" + username.replaceFirst("^@", ""));
                        }

                        if (bio != null) {
                            bioET.setText(bio);
                        }

                        if (imageUrl != null) {
                            profilePictureUrl = imageUrl;
                            loadProfileImage(imageUrl);
                        }

                    } else {

                        // Use Firebase Authentication information
                        String username = currentUser.getDisplayName();

                        if (username == null || username.isEmpty()) {
                            username = currentUser.getEmail() != null
                                    ? currentUser.getEmail().split("@")[0]
                                    : "user";
                        }

                        usernameET.setText("@" + username);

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

    private void showImageUrlDialog() {

        EditText urlInput = new EditText(requireContext());
        urlInput.setHint("Enter image URL");
        urlInput.setSingleLine(true);
        urlInput.setInputType(InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_URI);

        urlInput.setText(profilePictureUrl);

        new AlertDialog.Builder(requireContext())
                .setTitle("Change Profile Picture")
                .setMessage("Paste an image URL below.")
                .setView(urlInput)
                .setPositiveButton("Apply", (dialog, which) -> {

                    String url = urlInput.getText().toString().trim();

                    if (url.isEmpty()) {
                        profilePictureUrl = "";
                        profileImageIV.setImageResource(R.drawable.profile);
                    } else if (url.startsWith("https://") ||
                            url.startsWith("http://")) {

                        profilePictureUrl = url;
                        loadProfileImage(url);

                    } else {

                        Toast.makeText(
                                requireContext(),
                                "Please enter a valid image URL.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void loadProfileImage(String url) {

        Glide.with(this)
                .load(url)
                .placeholder(R.drawable.profile)
                .error(R.drawable.profile)
                .into(profileImageIV);
    }

    private void saveProfile() {

        if (currentUser == null) return;

        String username = usernameET.getText().toString().trim();
        String bio = bioET.getText().toString().trim();

        // Remove @ if included
        if (username.startsWith("@")) {
            username = username.substring(1).trim();
        }

        if (username.isEmpty()) {
            usernameET.setError("Username cannot be empty");
            return;
        }

        String uid = currentUser.getUid();

        Map<String, Object> profile = new HashMap<>();
        profile.put("userId", uid);
        profile.put("username", username);
        profile.put("email", currentUser.getEmail());
        profile.put("bio", bio);
        profile.put("profilePictureUrl", profilePictureUrl);

        saveProfileBtn.setEnabled(false);

        String finalUsername = username;
        db.collection("users")
                .document(uid)
                .set(profile, SetOptions.merge())
                .addOnSuccessListener(unused -> {

                    if (!isAdded()) return;

                    // Update Firebase Authentication display name
                    UserProfileChangeRequest request =
                            new UserProfileChangeRequest.Builder()
                                    .setDisplayName(finalUsername)
                                    .build();

                    currentUser.updateProfile(request)
                            .addOnCompleteListener(task -> {

                                if (!isAdded()) return;

                                saveProfileBtn.setEnabled(true);

                                if (task.isSuccessful()) {

                                    Toast.makeText(
                                            requireContext(),
                                            "Profile updated successfully!",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    getParentFragmentManager()
                                            .popBackStack();

                                } else {

                                    Toast.makeText(
                                            requireContext(),
                                            "Profile saved, but authentication username could not be updated.",
                                            Toast.LENGTH_LONG
                                    ).show();
                                }
                            });

                })
                .addOnFailureListener(e -> {

                    if (!isAdded()) return;

                    saveProfileBtn.setEnabled(true);

                    Toast.makeText(
                            requireContext(),
                            "Failed to save profile: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }
}
