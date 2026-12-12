F:\project\learning-workspace\vue3_project\src\pages\TaskForm.vue
<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchTaskById, createTask, updateTask, type TaskPayload } from '../api/tasks'
import Form from '@ui/components/form/Form.vue'
import FormItem from '@ui/components/form/FormItem.vue'
import Input from '@ui/components/input/Input.vue'
import Textarea from '@ui/components/textarea/Textarea.vue'
import Button from '@ui/components/button/Button.vue'

const route = useRoute()
const router = useRouter()

// 表单本地状态：description 用 string 绑定 Textarea，提交时再转 null 对齐后端
// 用 type 而非 interface，保证可赋值给 Form 要求的 Record<string, unknown>
// 不含 userId：后端 CreateTaskRequest 不收该字段，属主由会话决定，前端数字 id 不可知只能伪造（12-09 信任链结论）
type TaskFormState = {
  title: string
  status: number
  description: string
}

const form = ref<TaskFormState>({ title: '', status: 1, description: '' })

// 校验规则按字段名注册在 Form 上（组件库设计：Form 统一持有规则注册表）
const formRules = {
  title: [{ required: true, message: '标题必填' }],
}
const editId = ref<number | null>(null)
const errorMsg = ref('')
const saving = ref(false)

async function loadTask() {
  const id = route.params.id
  if (!id) {
    editId.value = null
    form.value = { title: '', status: 1, description: '' }
    errorMsg.value = ''
    return
  }
  try {
    const data = await fetchTaskById(id as string)
    if (!data) {
      errorMsg.value = '任务不存在或已被删除'
      return
    }
    editId.value = data.id
    form.value = { title: data.title, status: data.status, description: data.description ?? '' }
  } catch {
    errorMsg.value = '加载任务失败，请确认后端服务已启动'
  }
}

onMounted(loadTask)
watch(() => route.params.id, loadTask)

async function submit() {
  if (!form.value.title.trim()) {
    errorMsg.value = '标题必填'
    return
  }
  saving.value = true
  errorMsg.value = ''
  const payload: TaskPayload = { ...form.value, description: form.value.description === '' ? null : form.value.description }
  try {
    if (editId.value === null) {
      await createTask(payload)
    } else {
      await updateTask(editId.value, payload)
    }
    router.push('/tasks')
  } catch (err) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message
    errorMsg.value = message ?? '提交失败，请稍后重试'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="task-form">
    <h2>{{ editId === null ? '新增任务' : '编辑任务' }}</h2>
    <p v-if="errorMsg" class="error">{{ errorMsg }}</p>
    <Form @submit="submit" :model="form" :rules="formRules">
      <FormItem label="标题" name="title" required>
        <Input v-model.trim="form.title" type="text" />
      </FormItem>
      <FormItem label="状态" name="status">
        <select v-model.number="form.status">
          <option :value="0">未完成</option>
          <option :value="1">已完成</option>
        </select>
      </FormItem>
      <FormItem label="描述" name="description">
        <Textarea v-model="form.description" :rows="3" />
      </FormItem>
      <div class="actions">
        <Button native-type="submit" :disabled="saving">保存</Button>
        <Button @click="router.push('/tasks')">返回列表</Button>
      </div>
    </Form>
  </div>
</template>

<style scoped>
.task-form {
  max-width: 480px;
  margin: 0 auto;
  padding: 24px;
}

label {
  display: block;
  margin-bottom: 12px;
}

input,
select,
textarea {
  display: block;
  width: 100%;
  margin-top: 4px;
  padding: 6px 8px;
  box-sizing: border-box;
}

.actions {
  display: flex;
  gap: 16px;
  align-items: center;
}

.error {
  color: #d33;
}
</style>