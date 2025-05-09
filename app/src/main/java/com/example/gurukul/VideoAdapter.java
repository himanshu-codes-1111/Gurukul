package com.example.gurukul;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

public class VideoAdapter extends RecyclerView.Adapter<VideoAdapter.VideoViewHolder> {

    private Context context;
    private List<VideoModel> videoList;
    private OnVideoActionListener listener;

    public interface OnVideoActionListener {
        void onEditVideo(VideoModel video, int position);
        void onDeleteVideo(VideoModel video, int position);
    }

    public VideoAdapter(List<VideoModel> videoList, OnVideoActionListener listener) {
        this.videoList = videoList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VideoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.video_item, parent, false);
        return new VideoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VideoViewHolder holder, int position) {
        VideoModel video = videoList.get(position);
        holder.tvVideoTitle.setText(video.getTitle());
        holder.tvVideoDesc.setText(video.getDescription());

        // Load thumbnail using Glide
        Glide.with(context)
                .load(video.getThumbnailUrl())
                .placeholder(R.drawable.bg_courses)
                .error(R.drawable.bg_courses)
                .into(holder.imgVideoThumbnail);

        // Set click listener on the entire item
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, VideoPlayerActivity.class);
            intent.putExtra("videoUrl", video.getVideoUrl());
            intent.putExtra("title", video.getTitle());
            intent.putExtra("description", video.getDescription());
            intent.putExtra("courseId", video.getCourseId());
            context.startActivity(intent);
        });

        // Set up menu button click listener
        holder.imgMenuButton.setOnClickListener(v -> showPopupMenu(v, video, position));
    }

    private void showPopupMenu(View view, VideoModel video, int position) {
        PopupMenu popupMenu = new PopupMenu(context, view);
        popupMenu.getMenuInflater().inflate(R.menu.video_options_menu, popupMenu.getMenu());

        popupMenu.setOnMenuItemClickListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.action_edit_video) {
                if (listener != null) {
                    listener.onEditVideo(video, position);
                }
                return true;
            } else if (itemId == R.id.action_delete_video) {
                if (listener != null) {
                    listener.onDeleteVideo(video, position);
                }
                return true;
            }
            return false;
        });

        popupMenu.show();
    }

    @Override
    public int getItemCount() {
        return videoList.size();
    }

    public static class VideoViewHolder extends RecyclerView.ViewHolder {
        TextView tvVideoTitle, tvVideoDesc;
        ImageView imgVideoThumbnail, imgPlayButton, imgMenuButton;

        public VideoViewHolder(@NonNull View itemView) {
            super(itemView);
            tvVideoTitle = itemView.findViewById(R.id.tvVideoTitle);
            tvVideoDesc = itemView.findViewById(R.id.tvVideoDesc);
            imgVideoThumbnail = itemView.findViewById(R.id.imgThumbnail);
            imgPlayButton = itemView.findViewById(R.id.imgPlayButton);
            imgMenuButton = itemView.findViewById(R.id.imgMenuButton);
        }
    }
}
