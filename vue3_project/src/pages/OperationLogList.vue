<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { fetchOperationLogs, fetchOperationLogCount, type OperationLog } from '../api/operationLogs'
import Tag from '@ui/components/tag/Tag.vue'
import Empty from '@ui/components/empty/Empty.vue'

const logs = ref<OperationLog[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const totalPages = ref(1)
const loading = ref(false)
const errorMsg = ref('')

function formatTime(value: string | null): string {
  return value ? value.replace('T', ' ').slice(0, 19) : '-'
}

// 操作类型着色：CREATE 成功绿、UPDATE 警告黄、DELETE 危险红
function actionTagType(action: string): 'success' | 'warning' | 'danger' | 'info' {
  if (action === 'CREATE') return 'success'
  if (action === 'UPDATE') return 'warning'
  if (action === 'DELETE') return 'danger'
  return 'info'
}

async function loadPage(target: number) {
  loading.value = true
  errorMsg.value = ''
  try {
    const [list, count] = await Promise.all([fetchOperationLogs(target, size.value), fetchOperationLogCount()])
    logs.value = list
    total.value = count
    page.value = target
    totalPages.value = Math.max(1, Math.ceil(count / size.value))
  } catch {
    errorMsg.value = '请求失败：后端服务不可用或接口异常，请确认 8080 服务已启动'
  } finally {
    loading.value = false
  }
}

function prevPage() {
  if (page.value > 1) loadPage(page.value - 1)
}

function nextPage() {
  if (page.value < totalPages.value) loadPage(page.value + 1)
}

onMounted(() => loadPage(1))
</script>

<template>
  <div class="log-page">
    <h2>操作日志</h2>
    <p class="hint">数据来自 MQ 消费者落库的 operation_log 表</p>
    <p v-if="errorMsg" class="error">{{ errorMsg }}</p>
    <p v-else-if="loading">加载中...</p>
    <template v-else>
      <Empty v-if="total === 0" description="暂无操作日志" />
      <table v-else>
        <thead>
          <tr>
            <th>操作</th>
            <th>任务ID</th>
            <th>操作人</th>
            <th>摘要</th>
            <th>发生时间</th>
            <th>落库时间</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="log in logs" :key="log.id">
            <td><Tag :type="actionTagType(log.action)">{{ log.action }}</Tag></td>
            <td>{{ log.taskId ?? '-' }}</td>
            <td>{{ log.operatorId ?? '-' }}</td>
            <td>{{ log.detail ?? '-' }}</td>
            <td>{{ formatTime(log.occurredAt) }}</td>
            <td>{{ formatTime(log.createdAt) }}</td>
          </tr>
        </tbody>
      </table>
      <p v-if="total > 0">共 {{ total }} 条，第 {{ page }} / {{ totalPages }} 页</p>
      <button v-if="total > 0" :disabled="page <= 1" @click="prevPage">上一页</button>
      <button v-if="total > 0" :disabled="page >= totalPages" @click="nextPage">下一页</button>
    </template>
  </div>
</template>

<style scoped>
.log-page {
  max-width: 900px;
  margin: 0 auto;
  padding: 24px;
}

.hint {
  color: #888;
  font-size: 13px;
  margin-bottom: 12px;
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

button {
  margin-right: 8px;
  padding: 6px 16px;
}

button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}
</style>