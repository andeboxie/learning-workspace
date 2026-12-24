
import { createRouter, createWebHashHistory } from 'vue-router'
import TaskList from '../pages/TaskList.vue'
import { useAuthStore } from '../stores/auth'

const router = createRouter({
    history: createWebHashHistory(),
    routes: [
        { path: '/', redirect: 'tasks' },
        { path: '/tasks', name: 'tasks-list', component: TaskList },
        { path: '/tasks/new', name: 'task-create', component: () => import('../pages/TaskForm.vue') },
        { path: '/tasks/:id/edit', name: 'task-edit', component: () => import('../pages/TaskForm.vue') },
        { path: '/operation-logs', name: 'operation-log-list', component: () => import('../pages/OperationLogList.vue') },
        { path: '/search', name: 'task-search', component: () => import('../pages/TaskSearch.vue') },
        { path: '/login', name: 'login', component: () => import('../pages/Login.vue') },
    ]
})
// 全局守卫：未登录只允许去登录页；已登录访问登录页回任务列表
// 免检名单即 /login 自身（结构性放行，对应后端 excludePathPatterns 同款坑）
router.beforeEach((to) => {
    const loggedIn = useAuthStore().isLoggedIn
    if (!loggedIn && to.path !== '/login') {
        return '/login'
    }
    if (loggedIn && to.path === '/login') {
        return '/tasks'
    }
    return true
})
export default router
