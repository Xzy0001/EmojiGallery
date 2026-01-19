package com.example.emojigallery;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface EmojiDao {
    // 插入单条数据
    @Insert
    void insert(Emoji emoji);

    // 批量插入
    @Insert
    void insertAll(List<Emoji> emojiList);

    // 查询所有数据
    @Query("SELECT * FROM emoji_table ORDER BY id ASC")
    List<Emoji> getAllEmojis();

    // 按路径删除
    @Query("DELETE FROM emoji_table WHERE imagePath = :imagePath")
    void deleteByImagePath(String imagePath);

    // 清空表
    @Query("DELETE FROM emoji_table")
    void deleteAll();
}