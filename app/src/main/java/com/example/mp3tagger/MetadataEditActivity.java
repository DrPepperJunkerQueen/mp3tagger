package com.example.mp3tagger;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.io.InputStream;
import java.io.FileOutputStream;
import java.io.File;

public class MetadataEditActivity extends AppCompatActivity {

    private EditText etTitle, etArtist, etAlbum, etAlbumArtist, etYear, etGenre, etTrackNumber;
    private Button btnSave, btnCancel;
    private ImageView ivAlbumArt;

    private Uri mp3Uri;
    private String fileName;
    private byte[] selectedAlbumArt;

    private final ActivityResultLauncher<Intent> imagePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri imageUri = result.getData().getData();
                    if (imageUri != null) {
                        loadAlbumArtFromUri(imageUri);
                    }
                }
            }
    );

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_metadata_edit);

        etTitle = findViewById(R.id.et_title);
        etArtist = findViewById(R.id.et_artist);
        etAlbum = findViewById(R.id.et_album);
        etAlbumArtist = findViewById(R.id.et_album_artist);
        etYear = findViewById(R.id.et_year);
        etGenre = findViewById(R.id.et_genre);
        etTrackNumber = findViewById(R.id.et_track_number);
        btnSave = findViewById(R.id.btn_save);
        btnCancel = findViewById(R.id.btn_cancel);
        ivAlbumArt = findViewById(R.id.iv_album_art);

        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("uri")) {
            mp3Uri = Uri.parse(intent.getStringExtra("uri"));
            fileName = intent.getStringExtra("name");
            loadMetadata();
        } else {
            Toast.makeText(this, "Nie znaleziono pliku", Toast.LENGTH_SHORT).show();
            finish();
        }

        btnSave.setOnClickListener(v -> saveMetadata());
        btnCancel.setOnClickListener(v -> finish());
        ivAlbumArt.setOnClickListener(v -> selectAlbumArt());
    }

    private void loadMetadata() {
        try {
            // Kopiuj plik z URI do tymczasowego pliku
            File tempFile = copyUriToTempFile(mp3Uri);

            com.mpatric.mp3agic.Mp3File mp3 = new com.mpatric.mp3agic.Mp3File(tempFile);
            if (mp3.hasId3v2Tag()) {
                com.mpatric.mp3agic.ID3v2 tag = mp3.getId3v2Tag();
                etTitle.setText(tag.getTitle() != null ? tag.getTitle() : "");
                etArtist.setText(tag.getArtist() != null ? tag.getArtist() : "");
                etAlbum.setText(tag.getAlbum() != null ? tag.getAlbum() : "");
                etAlbumArtist.setText(tag.getAlbumArtist() != null ? tag.getAlbumArtist() : "");
                etYear.setText(tag.getYear() != null ? tag.getYear() : "");
                etGenre.setText(tag.getGenreDescription() != null ? tag.getGenreDescription() : "");
                etTrackNumber.setText(tag.getTrack() != null ? tag.getTrack() : "");

                // Załaduj okładkę albumu jeśli istnieje
                byte[] albumArt = tag.getAlbumImage();
                if (albumArt != null && albumArt.length > 0) {
                    displayAlbumArt(albumArt);
                    selectedAlbumArt = albumArt;
                }
            }

            // Usuń tymczasowy plik
            tempFile.delete();

        } catch (Exception e) {
            Toast.makeText(this, "Błąd wczytywania metadanych: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    private void saveMetadata() {
        try {
            // Kopiuj plik z URI do tymczasowego pliku
            File tempFile = copyUriToTempFile(mp3Uri);

            com.mpatric.mp3agic.Mp3File mp3 = new com.mpatric.mp3agic.Mp3File(tempFile);
            com.mpatric.mp3agic.ID3v2 newTag = new com.mpatric.mp3agic.ID3v24Tag();

            String title = etTitle.getText().toString().trim();
            String trackNumber = etTrackNumber.getText().toString().trim();

            newTag.setTitle(title);
            newTag.setArtist(etArtist.getText().toString().trim());
            newTag.setAlbum(etAlbum.getText().toString().trim());
            newTag.setAlbumArtist(etAlbumArtist.getText().toString().trim());
            newTag.setYear(etYear.getText().toString().trim());
            newTag.setGenreDescription(etGenre.getText().toString().trim());
            newTag.setTrack(trackNumber);

            // Dodaj okładkę albumu jeśli została wybrana
            if (selectedAlbumArt != null && selectedAlbumArt.length > 0) {
                newTag.setAlbumImage(selectedAlbumArt, "image/jpeg");
            }

            mp3.setId3v2Tag(newTag);

            // Utwórz nową nazwę pliku na podstawie numeru piosenki i tytułu
            String newFileName = generateNewFileName(trackNumber, title);

            // Zapisz do pliku wyjściowego z nową nazwą
            File outputFile = new File(getExternalFilesDir(null), newFileName);
            mp3.save(outputFile.getAbsolutePath());

            // Usuń oryginalny plik z cache (jeśli istnieje)
            File originalFile = new File(getCacheDir(), fileName);
            if (originalFile.exists()) {
                originalFile.delete();
            }

            Toast.makeText(this, "Zapisano jako: " + newFileName, Toast.LENGTH_LONG).show();

            // Usuń tymczasowy plik
            tempFile.delete();

            finish();

        } catch (Exception e) {
            Toast.makeText(this, "Błąd zapisu metadanych: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    private String generateNewFileName(String trackNumber, String title) {
        String formattedTrackNumber = "";
        String cleanTitle = title.isEmpty() ? "Bez_tytulu" : title;

        // Formatuj numer piosenki (dodaj 0 na początku jeśli < 10)
        if (!trackNumber.isEmpty()) {
            try {
                int trackNum = Integer.parseInt(trackNumber);
                formattedTrackNumber = String.format("%02d", trackNum) + " ";
            } catch (NumberFormatException e) {
                // Jeśli numer nie jest liczbą, użyj go tak jak jest
                formattedTrackNumber = trackNumber + " ";
            }
        }

        // Usuń nielegalne znaki z nazwy pliku
        cleanTitle = cleanTitle.replaceAll("[\\\\/:*?\"<>|]", "_");

        return formattedTrackNumber + cleanTitle + ".mp3";
    }

    private File copyUriToTempFile(Uri uri) throws Exception {
        InputStream inputStream = getContentResolver().openInputStream(uri);
        File tempFile = File.createTempFile("temp_mp3", ".mp3", getCacheDir());

        FileOutputStream outputStream = new FileOutputStream(tempFile);

        byte[] buffer = new byte[1024];
        int bytesRead;

        while ((bytesRead = inputStream.read(buffer)) != -1) {
            outputStream.write(buffer, 0, bytesRead);
        }

        inputStream.close();
        outputStream.close();

        return tempFile;
    }

    private void selectAlbumArt() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        imagePickerLauncher.launch(intent);
    }

    private void loadAlbumArtFromUri(Uri imageUri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(imageUri);
            if (inputStream != null) {
                // Wczytaj obraz jako byte array
                byte[] buffer = new byte[inputStream.available()];
                inputStream.read(buffer);
                inputStream.close();

                selectedAlbumArt = buffer;
                displayAlbumArt(buffer);

                Toast.makeText(this, "Okładka albumu została wybrana", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Błąd wczytywania okładki: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    private void displayAlbumArt(byte[] imageData) {
        try {
            android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeByteArray(imageData, 0, imageData.length);
            if (bitmap != null) {
                ivAlbumArt.setImageBitmap(bitmap);
                ivAlbumArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}