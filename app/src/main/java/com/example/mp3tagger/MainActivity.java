package com.example.mp3tagger;

import android.content.ContentResolver;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Button;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import com.example.mp3tagger.R;
import com.google.android.material.appbar.MaterialToolbar;


public class MainActivity extends AppCompatActivity implements Mp3Adapter.OnMp3ClickListener {

    private List<Mp3File> mp3Files = new ArrayList<>();
    private Mp3Adapter adapter;
    private RecyclerView recyclerView;
    private Button btnImport;

    private final ActivityResultLauncher<Intent> importLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    if (result.getData().getClipData() != null) {
                        int count = result.getData().getClipData().getItemCount();
                        for (int i = 0; i < count; i++) {
                            Uri uri = result.getData().getClipData().getItemAt(i).getUri();
                            addMp3File(uri);
                        }
                    } else if (result.getData().getData() != null) {
                        Uri uri = result.getData().getData();
                        addMp3File(uri);
                    }
                    adapter.notifyDataSetChanged();
                }
            }
    );

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recycler_view);
        btnImport = findViewById(R.id.btn_import);

        adapter = new Mp3Adapter(mp3Files, this, this);
        recyclerView.setAdapter(adapter);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        btnImport.setOnClickListener(v -> importMp3Files());
    }

    private void importMp3Files() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("audio/mpeg");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        importLauncher.launch(intent);
    }

    private void addMp3File(Uri uri) {
        ContentResolver resolver = getContentResolver();
        String name = "unknown";

        try (android.database.Cursor cursor = resolver.query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (nameIndex >= 0) {
                    name = cursor.getString(nameIndex);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        mp3Files.add(new Mp3File(name, uri));
    }

    @Override
    public void onMp3Click(Mp3File mp3File) {
        Intent intent = new Intent(this, MetadataEditActivity.class);
        intent.putExtra("uri", mp3File.getUri().toString());
        intent.putExtra("name", mp3File.getName());
        startActivity(intent);
    }
}