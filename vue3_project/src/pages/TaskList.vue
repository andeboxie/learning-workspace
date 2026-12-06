<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { fetchTasks, fetchCount, type Task } from '../api/tasks'
import Tag from '@ui/components/tag/Tag.vue'
import Empty from '@ui/components/empty/Empty.vue'

const tasks = ref<Task[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const totalPages = ref(1)
const loading = ref(false)
const errorMsg = ref('')

function formatTime(value: string | null): string {
  return value ? value.replace('T', ' ').slice(0, 19) : '-'
}

async function loadPage(target: number) {
  loading.value = true
  errorMsg.value = ''
  try {
    const [list, count] = await Promise.all([fetchTasks(target, size.value), fetchCount()])
    tasks.value = list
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
  <div class="task-page">
    <h2>任务列表</h2>
    <p v-if="errorMsg" class="error">{{ errorMsg }}</p>
    <p v-else-if="loading">加载中...</p>
    <template v-else>
      <Empty v-if="total === 0" description="暂无任务" />
      <table v-else>
        <thead>
          <tr>
            <th>ID</th>
            <th>标题</th>
            <th>状态</th>
            <th>创建时间</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="task in tasks" :key="task.id">
            <td>{{ task.id }}</td>
            <td>{{ task.title }}</td>
            <td>
              <Tag :type="task.status === 0 ? 'warning' : 'success'">{{ task.status === 0 ? '未完成' : '已完成' }}</Tag>
            </td>
            <td>{{ formatTime(task.createdAt) }}</td>
            <td>{{ formatTime(task.updatedAt) }}</td>
            <td><router-link :to="`/tasks/${task.id}/edit`">编辑</router-link></td>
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
.task-page {
  max-width: 720px;
  margin: 0 auto;
  padding: 24px;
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