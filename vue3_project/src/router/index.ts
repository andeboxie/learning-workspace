
import { createRouter, createWebHashHistory } from 'vue-router'
import TaskList from '../pages/TaskList.vue'

const router = createRouter({
    history: createWebHashHistory(),
    routes: [
        { path: '/', redirect: 'tasks' },
        { path: '/tasks', name: 'tasks-list', component: TaskList },
        { path: '/tasks/new', name: 'task-create', component: () => import('../pages/TaskForm.vue') },
        { path: '/tasks/:id/edit', name: 'task-edit', component: () => import('../pages/TaskForm.vue') },
    ]
})

export default router
