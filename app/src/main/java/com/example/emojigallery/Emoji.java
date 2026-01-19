package com.example.emojigallery;
// 必须导入Room的核心注解包
import androidx.room.Entity;
import androidx.room.PrimaryKey;

// 定义数据库表名：emoji_table
@Entity(tableName = "emoji_table")
public class Emoji {
    // 主键自增
    @PrimaryKey(autoGenerate = true)
    private int id;
    // 表情名称
    private String name;
    // 表情图片的本地存储路径
    private String imagePath;

    // 构造方法
    public Emoji() {
    }
    public Emoji(String name, String imagePath) {
        this.name = name;
        this.imagePath = imagePath;
    }

    // Getter和Setter方法（必须）
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }
}