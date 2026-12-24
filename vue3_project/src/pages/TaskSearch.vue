<script setup lang="ts">
import { ref } from 'vue'
import { searchTasks, type TaskDoc } from '../api/taskSearch'
import Empty from '@ui/components/empty/Empty.vue'

const keyword = ref('')
const results = ref<TaskDoc[]>([])
const loading = ref(false)
const errorMsg = ref('')
// 是否已执行过搜索：区分「初始未搜」与「搜了但无结果」，避免空状态误显
const searched = ref(false)

function formatTime(value: string): string {
  return value ? value.replace('T', ' ').slice(0, 19) : '-'
}

async function onSearch() {
  const kw = keyword.value.trim()
  if (!kw) {
    errorMsg.value = '请输入搜索关键词'
    return
  }
  loading.value = true
  errorMsg.value = ''
  try {
    results.value = await searchTasks(kw)
    searched.value = true
  } catch {
    errorMsg.value = '请求失败：后端服务不可用或接口异常，请确认 8080 服务已启动'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="search-page">
    <h2>任务搜索</h2>
    <p class="hint">基于 Elasticsearch match 全文分词匹配（搜索任务标题）</p>
    <div class="search-bar">
      <input v-model="keyword" placeholder="输入关键词，如：报告" @keyup.enter="onSearch" />
      <button @click="onSearch" :disabled="loading">搜索</button>
    </div>
    <p v-if="errorMsg" class="error">{{ errorMsg }}</p>
    <p v-else-if="loading">搜索中...</p>
    <template v-else-if="searched">
      <Empty v-if="results.length === 0" description="未找到匹配的任务" />
      <table v-else>
        <thead>
          <tr>
            <th>ID</th>
            <th>标题</th>
            <th>内容</th>
            <th>创建时间</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="doc in results" :key="doc.id">
            <td>{{ doc.id }}</td>
            <td>{{ doc.title }}</td>
            <td>{{ doc.content }}</td>
            <td>{{ formatTime(doc.createdAt) }}</td>
          </tr>
        </tbody>
      </table>
      <p class="hint">共命中 {{ results.length }} 条</p>
    </template>
  </div>
</template>

<style scoped>
.search-page {
  max-width: 900px;
  margin: 0 auto;
  padding: 24px;
}

.hint {
  color: #888;
  font-size: 13px;
  margin-bottom: 12px;
}

.search-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
}

.search-bar input {
  flex: 1;
  padding: 6px 10px;
  border: 1px solid #ddd;
}

.search-bar button {
  padding: 6px 18px;
}

table {
  width: 100%;
  border-collapse: collapse;
  margin-bottom: 16px;
}

th,
td {
  border: 1px solid #ddd;
  padding: 8px;
  text-align: left;
}

th {
  background: #f5f5f5;
}

.error {
  color: #d33;
}

button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}
</style>
