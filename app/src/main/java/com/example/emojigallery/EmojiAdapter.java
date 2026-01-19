package com.example.emojigallery;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import java.util.List;

public class EmojiAdapter extends RecyclerView.Adapter<EmojiAdapter.EmojiViewHolder> {
    private Context context;
    private List<Emoji> emojiList;
    private OnEmojiItemClickListener onEmojiItemClickListener;

    // 点击回调接口（含position和totalCount）
    public interface OnEmojiItemClickListener {
        void onEmojiClick(Emoji emoji, int position, int totalCount);
    }

    // 构造方法
    public EmojiAdapter(Context context, List<Emoji> emojiList, OnEmojiItemClickListener listener) {
        this.context = context;
        this.emojiList = emojiList;
        this.onEmojiItemClickListener = listener;
    }

    public EmojiAdapter(Context context, List<Emoji> emojiList) {
        this.context = context;
        this.emojiList = emojiList;
    }

    @NonNull
    @Override
    public EmojiViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_emoji, parent, false);
        return new EmojiViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EmojiViewHolder holder, int position) {
        Emoji emoji = emojiList.get(position);

        // Glide加载图片
        Glide.with(context)
                .load(emoji.getImagePath())
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .override(100, 100)
                .centerCrop()
                .error(R.mipmap.ic_launcher)
                .into(holder.emojiImageView);

        // 点击事件：传递真实位置和总数
        holder.itemView.setOnClickListener(v -> {
            if (onEmojiItemClickListener != null) {
                int realTotalCount = EmojiAdapter.this.getItemCount();
                int realPosition = holder.getAdapterPosition();
                onEmojiItemClickListener.onEmojiClick(emoji, realPosition, realTotalCount);
            }
        });
    }

    // 返回列表总数
    @Override
    public int getItemCount() {
        return emojiList == null ? 0 : emojiList.size();
    }

    // 回收Glide资源
    @Override
    public void onViewRecycled(@NonNull EmojiViewHolder holder) {
        super.onViewRecycled(holder);
        Glide.with(context).clear(holder.emojiImageView);
    }

    // ViewHolder类
    public static class EmojiViewHolder extends RecyclerView.ViewHolder {
        ImageView emojiImageView;

        public EmojiViewHolder(@NonNull View itemView) {
            super(itemView);
            emojiImageView = itemView.findViewById(R.id.iv_emoji);
        }
    }

    // 更新列表数据
    public void updateData(List<Emoji> newEmojiList) {
        this.emojiList = newEmojiList;
        notifyDataSetChanged();
    }
}