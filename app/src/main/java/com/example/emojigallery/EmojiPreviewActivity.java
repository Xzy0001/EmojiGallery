package com.example.emojigallery;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import com.bumptech.glide.Glide;
import java.io.File;
import java.util.List;

public class EmojiPreviewActivity extends Activity {
    // 常量定义
    public static final String EXTRA_EMOJI_PATH = "emoji_path";
    public static final String EXTRA_EMOJI_POSITION = "emoji_position";
    public static final String EXTRA_EMOJI_TOTAL = "emoji_total";
    public static final int RESULT_DELETED = 1003; // 删除成功返回码

    private String currentImagePath; // 当前图片路径

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.preview_emoji);

        // 初始化控件
        ImageView ivPreview = findViewById(R.id.iv_preview_emoji);
        TextView tvIndex = findViewById(R.id.tv_photo_index);
        Button btnDelete = findViewById(R.id.btn_delete);

        // 获取传递的参数
        Intent intent = getIntent();
        currentImagePath = intent.getStringExtra(EXTRA_EMOJI_PATH);
        int position = intent.getIntExtra(EXTRA_EMOJI_POSITION, 0);
        int totalCount = intent.getIntExtra(EXTRA_EMOJI_TOTAL, 0);

        // 兜底逻辑：直接从数据库获取真实数据
        EmojiDatabase db = EmojiDatabase.getInstance(this);
        List<Emoji> allEmojis = db.emojiDao().getAllEmojis();
        int realTotalCount = allEmojis == null ? 0 : allEmojis.size();
        int realPosition = 0;

        // 根据路径找真实位置
        if (currentImagePath != null && allEmojis != null && !allEmojis.isEmpty()) {
            for (int i = 0; i < allEmojis.size(); i++) {
                if (currentImagePath.equals(allEmojis.get(i).getImagePath())) {
                    realPosition = i;
                    break;
                }
            }
        }

        // 加载图片
        if (currentImagePath != null) {
            Glide.with(this)
                    .load(currentImagePath)
                    .fitCenter()
                    .into(ivPreview);
        }

        // 显示正确序号
        String indexText = String.format("(%d/%d)", realPosition + 1, realTotalCount);
        tvIndex.setText(indexText);

        // 删除按钮点击事件
        btnDelete.setOnClickListener(v -> deleteCurrentPhoto());

        // 点击图片返回
        ivPreview.setOnClickListener(v -> finish());
    }

    // 删除当前图片逻辑
    private void deleteCurrentPhoto() {
        if (currentImagePath == null) {
            Toast.makeText(this, "图片路径为空，删除失败", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            // 1. 删除数据库记录
            EmojiDatabase db = EmojiDatabase.getInstance(this);
            db.emojiDao().deleteByImagePath(currentImagePath);
            Log.d("PreviewActivity", "数据库删除成功：" + currentImagePath);

            // 2. 删除本地文件
            File imageFile = new File(currentImagePath);
            if (imageFile.exists()) {
                if (imageFile.delete()) {
                    Toast.makeText(this, "图片删除成功", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "本地文件删除失败", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "本地文件不存在", Toast.LENGTH_SHORT).show();
            }

            // 3. 设置返回结果，通知主页面刷新
            setResult(RESULT_DELETED);
            finish();

        } catch (Exception e) {
            Log.e("PreviewActivity", "删除失败：" + e.getMessage());
            Toast.makeText(this, "删除失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // 回收Glide资源
    @Override
    protected void onDestroy() {
        super.onDestroy();
        ImageView ivPreview = findViewById(R.id.iv_preview_emoji);
        Glide.with(this).clear(ivPreview);
    }
}