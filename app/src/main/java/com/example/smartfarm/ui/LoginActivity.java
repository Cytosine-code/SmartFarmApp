package com.example.smartfarm.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.smartfarm.R;
import com.example.smartfarm.model.User;
import com.example.smartfarm.net.FarmApi;
import com.example.smartfarm.net.RestClient;
import com.example.smartfarm.repository.FarmRepository;
import com.google.android.material.button.MaterialButton;

/**
 * 登录页：通过 json-server 的 /users 校验账号密码，支持“记住登录状态”。
 */
public class LoginActivity extends AppCompatActivity {
    private static final String PREFS = "farm_prefs";
    private static final String KEY_USER = "user";
    private static final String KEY_LAST_USERNAME = "last_username";

    private EditText etUsername;
    private EditText etPassword;
    private CheckBox cbRemember;
    private MaterialButton btnLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String savedJson = prefs.getString(KEY_USER, null);
        if (savedJson != null) {
            User saved = RestClient.GSON.fromJson(savedJson, User.class);
            if (saved != null) {
                FarmRepository.get(this).setUser(saved);
                goMain();
                return;
            }
        }

        setContentView(R.layout.activity_login);
        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        cbRemember = findViewById(R.id.cb_remember);
        btnLogin = findViewById(R.id.btn_login);

        String lastUsername = prefs.getString(KEY_LAST_USERNAME, "");
        if (!lastUsername.isEmpty()) {
            etUsername.setText(lastUsername);
            etPassword.requestFocus();
        }

        btnLogin.setOnClickListener(v -> attemptLogin());
        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });
    }

    private void attemptLogin() {
        final String username = etUsername.getText().toString().trim();
        final String password = etPassword.getText().toString();
        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, R.string.login_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        btnLogin.setEnabled(false);
        btnLogin.setText(R.string.login_loading);

        FarmApi.login(username, password, new RestClient.Callback<User>() {
            @Override
            public void onSuccess(User data) {
                btnLogin.setEnabled(true);
                btnLogin.setText(R.string.btn_login);
                FarmRepository.get(LoginActivity.this).setUser(data);

                SharedPreferences.Editor editor = getSharedPreferences(PREFS, MODE_PRIVATE).edit();
                editor.putString(KEY_LAST_USERNAME, username);
                if (cbRemember.isChecked()) {
                    editor.putString(KEY_USER, RestClient.GSON.toJson(data));
                } else {
                    editor.remove(KEY_USER);
                }
                editor.apply();

                Toast.makeText(LoginActivity.this, R.string.login_success, Toast.LENGTH_SHORT).show();
                goMain();
            }

            @Override
            public void onFailure(String message) {
                btnLogin.setEnabled(true);
                btnLogin.setText(R.string.btn_login);
                int tip = FarmApi.ERR_AUTH.equals(message) ? R.string.login_fail : R.string.login_network;
                Toast.makeText(LoginActivity.this, tip, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void goMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
