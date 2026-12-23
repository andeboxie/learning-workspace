package com.linguangang.project.model;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

/**
 * ES 文档实体（12-22 基础 demo）：索引 task_doc。
 * 今天只用最小字段验证「建索引/写文档/按 id 查」，明天 12-23 再接真实 task 数据做搜索。
 */
@Document(indexName = "task_doc")
public record TaskDoc(
        @Id Long id,
        // text 用于全文分词搜索，同时加 keyword 子字段用于精确匹配/聚合（明天搜索会用到）
        @Field(type = FieldType.Text) String title,
        @Field(type = FieldType.Text) String content,
        // 显式 pattern（format 置空）：保证 TemporalPropertyValueConverter 读写对称。
        // 踩坑记录：用命名格式 date_optional_time 时，LocalDateTime 写入会丢失时间分量（存成 2026-12-23），
        // 读侧 LocalDateTime.parse 因缺时间抛 ConversionException → 500。显式 pattern 写产出带时间的完整串、读能解析。
        @Field(type = FieldType.Date, format = {}, pattern = "uuuu-MM-dd'T'HH:mm:ss.SSS") LocalDateTime createdAt) {
}