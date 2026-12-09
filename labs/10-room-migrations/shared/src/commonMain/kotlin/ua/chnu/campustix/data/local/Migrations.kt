package ua.chnu.campustix.data.local

import androidx.room3.RenameColumn
import androidx.room3.migration.AutoMigrationSpec
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// 2 -> 3: for Room a rename looks like "column body deleted + column content added",
// which would lose the data. The spec tells it that this is the same column.
// Room then generates SQL that recreates `posts` and copies body into content.
@RenameColumn(tableName = "posts", fromColumnName = "body", toColumnName = "content")
class Migration2To3 : AutoMigrationSpec

// 3 -> 4: the tag names move from post_tags into their own table `tags`.
// Room cannot guess how to turn the text column `name` into a link `tag_id`,
// so this migration is written by hand. The CREATE statements are copied from schemas/.../4.json.
// SQLite cannot change a column of an existing table, so post_tags is built again:
// new table -> copy with transformation -> drop the old one -> rename -> indices.
val MIGRATION_3_4 = object : Migration(3, 4) {
    override suspend fun migrate(connection: SQLiteConnection) {
        // 1. the new table for tag names + its unique index
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `tags` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)"
        )
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tags_name` ON `tags` (`name`)")
        // every distinct name once
        connection.execSQL("INSERT INTO `tags` (`name`) SELECT DISTINCT `name` FROM `post_tags`")

        // 2. post_tags in the new shape
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `post_tags_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`post_id` INTEGER NOT NULL, `tag_id` INTEGER NOT NULL, " +
                "FOREIGN KEY(`post_id`) REFERENCES `posts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`tag_id`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        // 3. copy with transformation: the name is replaced by the id of that name in `tags`.
        //    id and post_id are copied as they are, so the links with posts stay the same.
        connection.execSQL(
            "INSERT INTO `post_tags_new` (`id`, `post_id`, `tag_id`) " +
                "SELECT pt.`id`, pt.`post_id`, t.`id` FROM `post_tags` pt " +
                "INNER JOIN `tags` t ON t.`name` = pt.`name`"
        )
        // 4. drop the old table, 5. give the new one its name
        connection.execSQL("DROP TABLE `post_tags`")
        connection.execSQL("ALTER TABLE `post_tags_new` RENAME TO `post_tags`")
        // 6. indices are not copied by RENAME: create them as in 4.json
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_post_tags_post_id` ON `post_tags` (`post_id`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_post_tags_tag_id` ON `post_tags` (`tag_id`)")
    }
}
