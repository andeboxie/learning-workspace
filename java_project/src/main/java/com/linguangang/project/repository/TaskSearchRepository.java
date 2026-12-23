package com.linguangang.project.repository;

import java.util.List;

import org.springframework.data.elasticsearch.annotations.Query;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

import com.linguangang.project.model.TaskDoc;

/**
 * ES 文档仓储（12-22）：继承 ElasticsearchRepository，save / findById 开箱即用，无需手写查询。
 * 12-23 扩展关键词搜索：用 @Query 声明 match 全文查询，对 title（text 字段）做分词匹配。
 */
public interface TaskSearchRepository extends ElasticsearchRepository<TaskDoc, Long> {

    /**
     * 按 title 关键词全文搜索：match 查询会对入参分词后与索引中的分词做匹配，
     * ?0 对应方法的第一个参数 keyword。
     */
    @Query("{\"match\": {\"title\": \"?0\"}}")
    List<TaskDoc> findByTitle(String keyword);
}