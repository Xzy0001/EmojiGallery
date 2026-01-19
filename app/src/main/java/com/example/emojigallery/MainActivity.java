package com.example.emojigallery;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    // 常量定义
    private static final String TAG = "EmojiGallery";
    private static final int REQUEST_PERMISSION_PHOTO = 1001;
    private static final int REQUEST_CODE_SELECT_PHOTO = 1002;
    private static final int REQUEST_CODE_PREVIEW = 1004;
    private static final int TEST_EMOJI_COUNT = 1000;

    // 控件和数据
    private RecyclerView rvEmojiGallery;
    private EmojiAdapter emojiAdapter;
    private EmojiDatabase emojiDatabase;
    private TextView tvTotalCount; // 总数文本

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 初始化控件
        tvTotalCount = findViewById(R.id.tv_total_count);
        Button btnSelectPhoto = findViewById(R.id.btn_select_photo);
        rvEmojiGallery = findViewById(R.id.rv_emoji_list);

        // 初始化RecyclerView
        GridLayoutManager gridLayoutManager = new GridLayoutManager(this, 4);
        rvEmojiGallery.setLayoutManager(gridLayoutManager);
        rvEmojiGallery.setHasFixedSize(true);
        rvEmojiGallery.setItemViewCacheSize(20);
        rvEmojiGallery.setDrawingCacheEnabled(true);
        rvEmojiGallery.setOverScrollMode(View.OVER_SCROLL_NEVER);

        // 初始化数据库
        emojiDatabase = EmojiDatabase.getInstance(this);

        // ========== 先加载现有数据，再判断是否生成测试图 ==========
        new Thread(() -> {
            // 第一步：查询现有数据
            List<Emoji> existingEmojis = emojiDatabase.emojiDao().getAllEmojis();
            int existingCount = existingEmojis == null ? 0 : existingEmojis.size();

            // 第二步：仅当现有数据为0时，才生成测试图（避免覆盖原有数据）
            if (existingCount == 0) {
                generateTestEmojis();
            }

            // 第三步：主线程加载数据（无论是否生成测试图，都加载现有数据）
            runOnUiThread(this::loadEmojiData);
        }).start();

        // 相册选择按钮点击事件
        btnSelectPhoto.setOnClickListener(v -> checkPhotoPermissionAndOpenAlbum());
    }

    // 加载数据并更新列表+总数
    private void loadEmojiData() {
        List<Emoji> emojiList = emojiDatabase.emojiDao().getAllEmojis();
        if (emojiList == null) {
            emojiList = new ArrayList<>();
        }

        // 更新总数显示
        updateTotalCount(emojiList.size());
        Log.d(TAG, "加载到图片数量：" + emojiList.size());

        // 初始化/更新Adapter
        if (emojiAdapter == null) {
            emojiAdapter = new EmojiAdapter(this, emojiList, (emoji, position, totalCount) -> {
                // 跳转到预览页
                Intent intent = new Intent(MainActivity.this, EmojiPreviewActivity.class);
                intent.putExtra(EmojiPreviewActivity.EXTRA_EMOJI_PATH, emoji.getImagePath());
                intent.putExtra(EmojiPreviewActivity.EXTRA_EMOJI_POSITION, position);
                intent.putExtra(EmojiPreviewActivity.EXTRA_EMOJI_TOTAL, totalCount);
                startActivityForResult(intent, REQUEST_CODE_PREVIEW);
            });
            rvEmojiGallery.setAdapter(emojiAdapter);
        } else {
            emojiAdapter.updateData(emojiList);
        }
    }

    // 更新总数显示
    private void updateTotalCount(int count) {
        String totalText = String.format("图片总数：%d个", count);
        tvTotalCount.setText(totalText);
    }

    // 检查相册权限并打开
    private void checkPhotoPermissionAndOpenAlbum() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.READ_MEDIA_IMAGES}, REQUEST_PERMISSION_PHOTO);
                return;
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE}, REQUEST_PERMISSION_PHOTO);
                return;
            }
        }
        openSystemAlbum();
    }

    // 打开系统相册
    private void openSystemAlbum() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
        startActivityForResult(intent, REQUEST_CODE_SELECT_PHOTO);
    }

    // 处理权限申请结果
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_PERMISSION_PHOTO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openSystemAlbum();
            } else {
                Toast.makeText(this, "需要相册权限才能选择图片", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // 处理返回结果（相册选择/删除）
    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        // 相册选择结果
        if (requestCode == REQUEST_CODE_SELECT_PHOTO && resultCode == RESULT_OK && data != null) {
            Uri selectedImageUri = data.getData();
            if (selectedImageUri != null) {
                String privatePath = copyImageToPrivateDir(selectedImageUri);
                if (privatePath != null) {
                    Emoji newEmoji = new Emoji("album_photo_" + System.currentTimeMillis(), privatePath);
                    emojiDatabase.emojiDao().insert(newEmoji);
                    loadEmojiData(); // 刷新列表
                    Toast.makeText(this, "图片保存成功", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "图片保存失败", Toast.LENGTH_SHORT).show();
                }
            }
        }

        // 预览页删除结果
        else if (requestCode == REQUEST_CODE_PREVIEW && resultCode == EmojiPreviewActivity.RESULT_DELETED) {
            loadEmojiData(); // 刷新列表
            Toast.makeText(this, "列表已刷新", Toast.LENGTH_SHORT).show();
        }
    }

    // 拷贝相册图片到私有目录
    private String copyImageToPrivateDir(Uri imageUri) {
        try {
            File privateDir = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "album_emojis");
            if (!privateDir.exists() && !privateDir.mkdirs()) {
                Log.e(TAG, "创建目录失败");
                return null;
            }

            String fileName = "photo_" + System.currentTimeMillis() + ".png";
            File targetFile = new File(privateDir, fileName);

            InputStream inputStream = getContentResolver().openInputStream(imageUri);
            if (inputStream == null) return null;

            OutputStream outputStream = new FileOutputStream(targetFile);
            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }

            // 关闭流
            outputStream.flush();
            outputStream.close();
            inputStream.close();

            return targetFile.getAbsolutePath();
        } catch (Exception e) {
            Log.e(TAG, "拷贝失败：" + e.getMessage());
            return null;
        }
    }

    // 生成测试图片
    private void generateTestEmojis() {
        try {
            //emojiDatabase.emojiDao().deleteAll(); // 清空旧数据

            File privateEmojiDir = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "emojis");
            if (!privateEmojiDir.exists() && !privateEmojiDir.mkdirs()) {
                Log.e(TAG, "创建目录失败");
                return;
            }

            List<Emoji> emojiList = new ArrayList<>();
            for (int i = 0; i < TEST_EMOJI_COUNT; i++) {
                String name = "emoji_" + i;
                File imageFile = new File(privateEmojiDir, "emoji_" + i + ".png");

                // 仅当文件不存在时生成
                if (!imageFile.exists()) {
                    Drawable drawable = getResources().getDrawable(R.mipmap.ic_launcher, getTheme());
                    Bitmap bitmap = Bitmap.createBitmap(
                            drawable.getIntrinsicWidth(),
                            drawable.getIntrinsicHeight(),
                            Bitmap.Config.ARGB_8888
                    );
                    Canvas canvas = new Canvas(bitmap);
                    drawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
                    drawable.draw(canvas);

                    // 写入文件
                    FileOutputStream outputStream = new FileOutputStream(imageFile);
                    bitmap.compress(Bitmap.CompressFormat.PNG, 90, outputStream);
                    outputStream.flush();
                    outputStream.close();

                    // 回收Bitmap
                    if (!bitmap.isRecycled()) bitmap.recycle();
                }
                // 仅当数据库中无该路径记录时，才插入（避免重复插入）
                Emoji newEmoji = new Emoji(name, imageFile.getAbsolutePath());
                emojiList.add(newEmoji);
            }

            // 批量插入测试图数据（仅首次运行执行）
            if (!emojiList.isEmpty()) {
                emojiDatabase.emojiDao().insertAll(emojiList);
                Log.d(TAG, "首次运行：生成" + emojiList.size() + "张测试图片");
            } else {
                Log.d(TAG, "测试图片已存在，无需重复生成");
            }

        } catch (Exception e) {
            Log.e(TAG, "生成测试图片失败：" + e.getMessage());
        }
    }

    // 销毁时清理资源
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (emojiAdapter != null) emojiAdapter.updateData(new ArrayList<>());
    }
}