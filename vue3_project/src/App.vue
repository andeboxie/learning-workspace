<script setup lang="ts">
</script>

<template>
  <nav class="nav">
    <router-link to="/tasks">任务列表</router-link>
    <router-link to="/tasks/new">新增任务</router-link>
  </nav>
  <router-view />
</template>

<style scoped>
.nav {
  padding: 12px 24px;
  border-bottom: 1px solid #eee;
}

.nav a {
  margin-right: 16px;
  text-decoration: none;
  color: #42b883;
}

.nav a.router-link-active {
  font-weight: bold;
}
</style>
