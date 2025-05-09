package com.example.gurukul;

import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.ImageButton;
import com.google.android.gms.security.ProviderInstaller;
import com.google.android.gms.security.ProviderInstaller.ProviderInstallListener;
import android.content.Context;
import android.widget.FrameLayout;
import android.widget.Toast;
import android.app.AlertDialog;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class VideoPlayerActivity extends AppCompatActivity implements VideoAdapter.OnVideoActionListener {

    private PlayerView playerView;
    private ExoPlayer exoPlayer;
    private TextView titleText, descriptionText;
    private View infoLayout;
    private ImageButton fullscreenButton;
    private RecyclerView relatedVideosRecycler;
    private VideoAdapter relatedVideosAdapter;
    private List<VideoModel> relatedVideosList;
    private String videoUrl, videoTitle, videoDesc, courseId;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video_player);

        // Initialize Google Play Services Security Provider
        try {
            ProviderInstaller.installIfNeeded(this);
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Setup ActionBar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("");
        }

        playerView = findViewById(R.id.exoPlayerView);
        titleText = findViewById(R.id.videoTitleText);
        descriptionText = findViewById(R.id.videoDescriptionText);
        infoLayout = findViewById(R.id.infoLayout);
        fullscreenButton = findViewById(R.id.btnFullscreen);
        relatedVideosRecycler = findViewById(R.id.recyclerRelatedVideos);

        // Get intent data
        videoUrl = getIntent().getStringExtra("videoUrl");
        videoTitle = getIntent().getStringExtra("title");
        videoDesc = getIntent().getStringExtra("description");
        courseId = getIntent().getStringExtra("courseId");

        titleText.setText(videoTitle);
        descriptionText.setText(videoDesc);

        // Initialize Firestore
        db = FirebaseFirestore.getInstance();

        // Setup related videos
        relatedVideosList = new ArrayList<>();
        relatedVideosAdapter = new VideoAdapter(relatedVideosList, this);
        relatedVideosRecycler.setLayoutManager(new LinearLayoutManager(this));
        relatedVideosRecycler.setAdapter(relatedVideosAdapter);
        fetchRelatedVideos();

        initializePlayer();

        // Setup fullscreen button
        fullscreenButton.setOnClickListener(v -> toggleFullscreen());

        // Handle initial orientation
        handleOrientation(getResources().getConfiguration().orientation);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_video_player, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        
        if (itemId == android.R.id.home) {
            onBackPressed();
            return true;
        } else if (itemId == R.id.action_edit_video) {
            // TODO: Implement edit video functionality
            Toast.makeText(this, "Edit video: " + videoTitle, Toast.LENGTH_SHORT).show();
            return true;
        } else if (itemId == R.id.action_delete_video) {
            showDeleteConfirmationDialog();
            return true;
        }
        
        return super.onOptionsItemSelected(item);
    }

    private void showDeleteConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Video")
                .setMessage("Are you sure you want to delete this video?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    // Delete video from Firestore
                    db.collection("videos")
                            .whereEqualTo("title", videoTitle)
                            .whereEqualTo("courseId", courseId)
                            .get()
                            .addOnSuccessListener(queryDocumentSnapshots -> {
                                if (!queryDocumentSnapshots.isEmpty()) {
                                    DocumentSnapshot document = queryDocumentSnapshots.getDocuments().get(0);
                                    document.getReference().delete()
                                            .addOnSuccessListener(aVoid -> {
                                                Toast.makeText(this, "Video deleted successfully", Toast.LENGTH_SHORT).show();
                                                finish();
                                            })
                                            .addOnFailureListener(e -> {
                                                Toast.makeText(this, "Failed to delete video: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                                Log.e("VideoPlayerActivity", "Error deleting video", e);
                                            });
                                }
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "Error finding video: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                Log.e("VideoPlayerActivity", "Error finding video", e);
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void fetchRelatedVideos() {
        db.collection("videos")
                .whereEqualTo("courseId", courseId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    relatedVideosList.clear();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        String title = document.getString("title");
                        String description = document.getString("description");
                        String thumbnailUrl = document.getString("thumbnailUrl");
                        String videoUrl = document.getString("videoUrl");
                        
                        // Skip current video
                        if (!videoUrl.equals(this.videoUrl)) {
                            VideoModel video = new VideoModel(title, description, thumbnailUrl, videoUrl, courseId);
                            relatedVideosList.add(video);
                        }
                    }
                    relatedVideosAdapter.notifyDataSetChanged();
                });
    }

    private void toggleFullscreen() {
        if (getResources().getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        } else {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        }
    }

    private void releasePlayer() {
        if (exoPlayer != null) {
            exoPlayer.release();
            exoPlayer = null;
        }
    }

    private void initializePlayer() {
        // Release any existing player
        releasePlayer();

        exoPlayer = new ExoPlayer.Builder(this).build();
        playerView.setPlayer(exoPlayer);

        // Configure player view
        playerView.setControllerShowTimeoutMs(3000); // Show controls for 3 seconds
        playerView.setControllerAutoShow(true);
        playerView.setControllerHideOnTouch(false);
        playerView.setControllerShowTimeoutMs(3000);
        
        // Use the correct interface for controller visibility
        playerView.setControllerVisibilityListener(new PlayerView.ControllerVisibilityListener() {
            @Override
            public void onVisibilityChanged(int visibility) {
                if (visibility == View.VISIBLE) {
                    fullscreenButton.setVisibility(View.VISIBLE);
                } else {
                    fullscreenButton.setVisibility(View.GONE);
                }
            }
        });

        MediaItem mediaItem = MediaItem.fromUri(Uri.parse(videoUrl));
        exoPlayer.setMediaItem(mediaItem);
        exoPlayer.prepare();
        exoPlayer.play();
    }

    private void handleOrientation(int orientation) {
        if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
            infoLayout.setVisibility(View.GONE);
            fullscreenButton.setVisibility(View.GONE);
            
            // Set fullscreen flags
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN |
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
            
            // Hide action bar
            if (getSupportActionBar() != null) {
                getSupportActionBar().hide();
            }

            // Update player view layout params for fullscreen
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) playerView.getLayoutParams();
            params.height = FrameLayout.LayoutParams.MATCH_PARENT;
            playerView.setLayoutParams(params);
        } else {
            infoLayout.setVisibility(View.VISIBLE);
            fullscreenButton.setVisibility(View.VISIBLE);
            
            // Clear fullscreen flags
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            
            // Show action bar
            if (getSupportActionBar() != null) {
                getSupportActionBar().show();
            }

            // Reset player view layout params for normal mode
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) playerView.getLayoutParams();
            params.height = (int) (240 * getResources().getDisplayMetrics().density);
            playerView.setLayoutParams(params);
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        handleOrientation(newConfig.orientation);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (exoPlayer != null) {
            exoPlayer.pause();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (exoPlayer != null) {
            exoPlayer.play();
        }
    }

    @Override
    protected void onDestroy() {
        releasePlayer();
        super.onDestroy();
    }

    @Override
    public void onEditVideo(VideoModel video, int position) {
        // TODO: Implement edit video functionality
        Toast.makeText(this, "Edit video: " + video.getTitle(), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDeleteVideo(VideoModel video, int position) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Video")
                .setMessage("Are you sure you want to delete this video?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    // Delete video from Firestore
                    db.collection("videos")
                            .whereEqualTo("title", video.getTitle())
                            .whereEqualTo("courseId", courseId)
                            .get()
                            .addOnSuccessListener(queryDocumentSnapshots -> {
                                if (!queryDocumentSnapshots.isEmpty()) {
                                    DocumentSnapshot document = queryDocumentSnapshots.getDocuments().get(0);
                                    document.getReference().delete()
                                            .addOnSuccessListener(aVoid -> {
                                                relatedVideosList.remove(position);
                                                relatedVideosAdapter.notifyItemRemoved(position);
                                                Toast.makeText(this, "Video deleted successfully", Toast.LENGTH_SHORT).show();
                                            })
                                            .addOnFailureListener(e -> {
                                                Toast.makeText(this, "Failed to delete video: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                                Log.e("VideoPlayerActivity", "Error deleting video", e);
                                            });
                                }
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "Error finding video: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                Log.e("VideoPlayerActivity", "Error finding video", e);
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}