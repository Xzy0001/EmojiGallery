package com.example.emojigallery;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import android.content.Context;

// 定义数据库版本（后续修改表结构需升级版本），关联实体类
@Database(entities = {Emoji.class}, version = 1)
public abstract class EmojiDatabase extends RoomDatabase {
    // 单例模式（避免重复创建数据库连接）
    private static EmojiDatabase INSTANCE;

    // 获取DAO接口实例
    public abstract EmojiDao emojiDao();

    // 获取数据库单例
    public static synchronized EmojiDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                            EmojiDatabase.class, "emoji_database")
                    .allowMainThreadQueries() // 新手简化：允许主线程操作（正式版建议用异步）
                    .build();
        }
        return INSTANCE;
    }
}