package com.example.mp3tagger;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import com.example.mp3tagger.R;

public class Mp3Adapter extends RecyclerView.Adapter<Mp3Adapter.Mp3ViewHolder> {

    private final List<Mp3File> mp3Files;
    private final Context context;
    private OnMp3ClickListener listener;

    public Mp3Adapter(List<Mp3File> mp3List, Context context, OnMp3ClickListener listener) {
        this.mp3Files = mp3List;
        this.context = context;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Mp3ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_mp3, parent, false);
        return new Mp3ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Mp3ViewHolder holder, int position) {
        Mp3File mp3File = mp3Files.get(position);
        holder.tvName.setText(mp3File.getName());

        holder.btnEdit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMp3Click(mp3File);
            }
        });
    }

    @Override
    public int getItemCount() {
        return mp3Files.size();
    }

    static class Mp3ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName;
        Button btnEdit;

        public Mp3ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_name);
            btnEdit = itemView.findViewById(R.id.btn_edit);
        }
    }

    public interface OnMp3ClickListener {
        void onMp3Click(Mp3File mp3File);
    }
}