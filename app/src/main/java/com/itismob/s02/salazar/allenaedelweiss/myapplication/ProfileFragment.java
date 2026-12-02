package com.itismob.s02.salazar.allenaedelweiss.myapplication;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class ProfileFragment extends Fragment {

    private final int colorActive = Color.parseColor("#F7F8FA");
    private final int colorInactive = Color.parseColor("#5B7C99");

    private Button profileBtn, myActivityBtn, listsBtn;
    private View profileUnderline, myActivityUnderline, listsUnderline;
    private ImageButton btnAddListTop;

    public ProfileFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(
            LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState) {

        return inflater.inflate(
                R.layout.fragment_profile,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        profileBtn = view.findViewById(R.id.profileBtn);
        myActivityBtn = view.findViewById(R.id.myActivityBtn);
        listsBtn = view.findViewById(R.id.listsBtn);

        profileUnderline = view.findViewById(R.id.profileUnderline);
        myActivityUnderline = view.findViewById(R.id.myActivityUnderline);
        listsUnderline = view.findViewById(R.id.listsUnderline);

        btnAddListTop = view.findViewById(R.id.btnAddListTop);

        if (btnAddListTop != null) {
            btnAddListTop.setOnClickListener(v -> {
                CreateListDialogFragment dialog = new CreateListDialogFragment();
                dialog.show(getChildFragmentManager(), "CreateListDialog");
            });
        }

        if (savedInstanceState == null) {
            selectTab("Profile");
        }

        profileBtn.setOnClickListener(v -> selectTab("Profile"));
        myActivityBtn.setOnClickListener(v -> selectTab("MyActivity"));
        listsBtn.setOnClickListener(v -> selectTab("Lists"));
    }

    private void selectTab(String activeTab) {
        profileBtn.setTextColor(colorInactive);
        myActivityBtn.setTextColor(colorInactive);
        listsBtn.setTextColor(colorInactive);

        profileUnderline.setVisibility(View.INVISIBLE);
        myActivityUnderline.setVisibility(View.INVISIBLE);
        listsUnderline.setVisibility(View.INVISIBLE);

        Fragment childFragment = null;

        switch (activeTab) {
            case "Profile":
                profileBtn.setTextColor(colorActive);
                profileUnderline.setVisibility(View.VISIBLE);
                childFragment = new ProfileProfileFragment();
                break;

            case "MyActivity":
                myActivityBtn.setTextColor(colorActive);
                myActivityUnderline.setVisibility(View.VISIBLE);
                childFragment = new ProfileActivityFragment();
                break;

            case "Lists":
                listsBtn.setTextColor(colorActive);
                listsUnderline.setVisibility(View.VISIBLE);
                childFragment = new ProfileListsFragment();
                break;
        }

        if (childFragment != null) {
            getChildFragmentManager()
                    .beginTransaction()
                    .replace(R.id.profileChildFragment, childFragment)
                    .commit();
        }
    }
}
