-- 已有库升级：为 subject 增加层级（在 data.sql 全量重建时可忽略）
ALTER TABLE subject
  ADD COLUMN parent_id BIGINT DEFAULT 0 COMMENT '父科目ID，0为顶级' AFTER id,
  ADD KEY idx_parent (parent_id);

UPDATE subject SET parent_id = 0 WHERE parent_id IS NULL;
