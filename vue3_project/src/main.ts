import { createApp } from 'vue'
import { createPinia } from 'pinia'
import './style.css'
import App from './App.vue'
import router from './router'

// pinia 必须先于 router 安装：路由守卫首次导航就要读 auth store，
// 顺序反了会导致 useAuthStore() 在守卫里拿不到活跃实例
createApp(App).use(createPinia()).use(router).mount('#app')
