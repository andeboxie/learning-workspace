package com.linguangang.project.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.stereotype.Component;

import com.linguangang.project.model.TaskDoc;

/**
 * 启动时显式创建 task_doc 索引（12-22）。
 * 之所以单独写初始化器，是为了让「能建索引」这条验收有可见日志证据，
 * 而不是隐式依赖 Repository 首次 save 时才自动建。
 */
@Component
public class EsIndexInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(EsIndexInitializer.class);

    private final ElasticsearchOperations operations;

    public EsIndexInitializer(ElasticsearchOperations operations) {
        this.operations = operations;
    }

    @Override
    public void run(ApplicationArguments args) {
        IndexOperations indexOps = operations.indexOps(TaskDoc.class);
        if (indexOps.exists()) {
            log.info("ES 索引已存在，跳过创建: task_doc");
            return;
        }
        boolean created = indexOps.createWithMapping();
        log.info("ES 索引创建结果: task_doc, created={}", created);
    }
}