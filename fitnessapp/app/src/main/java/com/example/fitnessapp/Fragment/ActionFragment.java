package com.example.fitnessapp.Fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.fitnessapp.Adapter.ActionAdapter;
import com.example.fitnessapp.Entity.SportAction;
import com.example.fitnessapp.R;
import com.example.fitnessapp.RetrofitClient;
import com.example.fitnessapp.ApiService;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ActionFragment extends Fragment {
    private RecyclerView rvActionList;
    private ActionAdapter adapter;

    public ActionFragment() {
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_action, container, false);
        rvActionList = view.findViewById(R.id.rv_action_list);
        rvActionList.setLayoutManager(new LinearLayoutManager(getContext()));
        loadActionListFromBackend();
        return view;
    }

    private void loadActionListFromBackend() {
        if (getContext() == null) return;

        ApiService apiService = RetrofitClient.getApiService(getContext());
        Call<Map<String, Object>> call = apiService.getActionList();
        call.enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {
                if (!isAdded() || getActivity() == null) return;

                if (response.isSuccessful() && response.body() != null) {
                    Map<String, Object> result = response.body();
                    int code = ((Number) result.getOrDefault("code", 500)).intValue();

                    if (code == 200) {
                        Object data = result.get("data");
                        if (data != null) {
                            Gson gson = new Gson();
                            Type listType = new TypeToken<List<SportAction>>() {}.getType();
                            List<SportAction> actionList = gson.fromJson(gson.toJson(data), listType);
                            adapter = new ActionAdapter(getContext(), actionList);
                            rvActionList.setAdapter(adapter);
                        }
                    }
                }
            }

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                // 静默失败，不提示
            }
        });
    }
}