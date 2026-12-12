<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { login } from '../api/auth'
import { useAuthStore } from '../stores/auth'
import Form from '@ui/components/form/Form.vue'
import FormItem from '@ui/components/form/FormItem.vue'
import Input from '@ui/components/input/Input.vue'
import Button from '@ui/components/button/Button.vue'

const router = useRouter()
const authStore = useAuthStore()

// 表单本地状态：username 预填默认账号，便于验收
type LoginFormState = {
  username: string
  password: string
}

const form = ref<LoginFormState>({ username: 'admin', password: '' })

// 校验规则按字段名注册在 Form 上（组件库设计：Form 统一持有规则注册表）
const formRules = {
  username: [{ required: true, message: '用户名必填' }],
  password: [{ required: true, message: '密码必填' }],
}

const errorMsg = ref('')
const saving = ref(false)

async function submit() {
  if (!form.value.username.trim() || !form.value.password) {
    errorMsg.value = '用户名与密码均必填'
    return
  }
  saving.value = true
  errorMsg.value = ''
  try {
    const session = await login({ username: form.value.username, password: form.value.password })
    authStore.setSession(session)
    router.push('/tasks')
  } catch (err) {
    // 登录接口 401 不触发拦截器跳转（响应拦截器已排除），错误直接抛到这里展示
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message
    errorMsg.value = message ?? '登录失败，请稍后重试'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <h2>登录</h2>
    <p v-if="errorMsg" class="error">{{ errorMsg }}</p>
    <Form @submit="submit" :model="form" :rules="formRules">
      <FormItem label="用户名" name="username" required>
        <Input v-model.trim="form.username" type="text" />
      </FormItem>
      <FormItem label="密码" name="password" required>
        <Input v-model="form.password" type="password" />
      </FormItem>
      <div class="actions">
        <Button native-type="submit" :disabled="saving">登录</Button>
      </div>
    </Form>
  </div>
</template>

<style scoped>
.login-page {
  max-width: 360px;
  margin: 0 auto;
  padding: 24px;
}

.actions {
  margin-top: 12px;
}

.error {
  color: #d33;
}
</style>