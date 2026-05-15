package com.example.fitnessapp.Activity;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Build;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.example.fitnessapp.R;
import com.example.fitnessapp.reminder.PlanReminderManager;
import com.example.fitnessapp.service.StepForegroundService;
import com.example.fitnessapp.PermissionHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import com.example.fitnessapp.Fragment.ActionFragment;
import com.example.fitnessapp.Fragment.SportRecordFragment;
import com.example.fitnessapp.Fragment.StepRecordFragment;
import com.example.fitnessapp.Fragment.SportPlanFragment;
import com.example.fitnessapp.Fragment.UserFragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

public class MainActivity extends AppCompatActivity {
    private static final int REQUEST_NOTIFICATION_PERMISSION = 1001;
    private static final String TAG_ACTION = "tab_action";
    private static final String TAG_RECORD = "tab_record";
    private static final String TAG_STEP = "tab_step";
    private static final String TAG_PLAN = "tab_plan";
    private static final String TAG_USER = "tab_user";
    private static final String KEY_CURRENT_TAB_TAG = "current_tab_tag";

    private String currentTabTag = TAG_STEP;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        requestNotificationPermissionIfNeeded();
        PlanReminderManager.rescheduleFromLocalStorage(this);
        if (PermissionHelper.hasPermissions(this)) {
            StepForegroundService.start(this);
        }

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setItemIconTintList(null);

        if (savedInstanceState != null) {
            currentTabTag = savedInstanceState.getString(KEY_CURRENT_TAB_TAG, TAG_STEP);
        }

        // 首次打开默认显示步数模块；重建场景则恢复上次tab。
        if (savedInstanceState == null) {
            switchTab(TAG_STEP);
            bottomNav.setSelectedItemId(R.id.nav_step);
        } else {
            bottomNav.setSelectedItemId(tagToMenuId(currentTabTag));
            switchTab(currentTabTag);
        }

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            String tabTag = menuIdToTag(itemId);
            if (tabTag == null) {
                return false;
            }
            switchTab(tabTag);
            return true;
        });
    }

    private void switchTab(String tabTag) {
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction tx = fm.beginTransaction().setReorderingAllowed(true);

        hideIfExists(tx, fm, TAG_ACTION);
        hideIfExists(tx, fm, TAG_RECORD);
        hideIfExists(tx, fm, TAG_STEP);
        hideIfExists(tx, fm, TAG_PLAN);
        hideIfExists(tx, fm, TAG_USER);

        Fragment target = fm.findFragmentByTag(tabTag);
        if (target == null) {
            target = createFragmentByTag(tabTag);
            tx.add(R.id.fragment_container, target, tabTag);
        } else {
            tx.show(target);
        }

        currentTabTag = tabTag;
        tx.commit();
    }

    private void hideIfExists(FragmentTransaction tx, FragmentManager fm, String tag) {
        Fragment fragment = fm.findFragmentByTag(tag);
        if (fragment != null && !fragment.isHidden()) {
            tx.hide(fragment);
        }
    }

    private Fragment createFragmentByTag(String tag) {
        if (TAG_ACTION.equals(tag)) {
            return new ActionFragment();
        }
        if (TAG_RECORD.equals(tag)) {
            return new SportRecordFragment();
        }
        if (TAG_STEP.equals(tag)) {
            return new StepRecordFragment();
        }
        if (TAG_PLAN.equals(tag)) {
            return new SportPlanFragment();
        }
        return new UserFragment();
    }

    private String menuIdToTag(int menuId) {
        if (menuId == R.id.nav_action) {
            return TAG_ACTION;
        }
        if (menuId == R.id.nav_record) {
            return TAG_RECORD;
        }
        if (menuId == R.id.nav_step) {
            return TAG_STEP;
        }
        if (menuId == R.id.nav_plan) {
            return TAG_PLAN;
        }
        if (menuId == R.id.nav_user) {
            return TAG_USER;
        }
        return null;
    }

    private int tagToMenuId(String tag) {
        if (TAG_ACTION.equals(tag)) {
            return R.id.nav_action;
        }
        if (TAG_RECORD.equals(tag)) {
            return R.id.nav_record;
        }
        if (TAG_PLAN.equals(tag)) {
            return R.id.nav_plan;
        }
        if (TAG_USER.equals(tag)) {
            return R.id.nav_user;
        }
        return R.id.nav_step;
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putString(KEY_CURRENT_TAB_TAG, currentTabTag);
        super.onSaveInstanceState(outState);
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        REQUEST_NOTIFICATION_PERMISSION
                );
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATION_PERMISSION) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (!granted) {
                Toast.makeText(this, "通知权限未开启，提醒可能仅表现为系统级延迟或无通知", Toast.LENGTH_LONG).show();
            }
        }
    }
}