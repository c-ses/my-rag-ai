<template>
  <div class="container">
    <img src="../assets/AI.svg" alt="Logo" class="logo">

    <el-menu
        :default-active="activeIndex"
        class="el-menu-demo"
        mode="horizontal"
        @select="handleSelect"
    >
      <el-menu-item index="">Chat</el-menu-item>

<!--      <el-sub-menu index="ai">-->
<!--        <template #title>AI Config</template>-->
<!--        <el-menu-item index="ai-model">Model Config</el-menu-item>-->
<!--        <el-menu-item index="ai-settings">Settings</el-menu-item>-->
<!--      </el-sub-menu>-->

      <el-menu-item index="ai-config">模型配置</el-menu-item>
      <el-menu-item index="file">文件管理</el-menu-item>

    </el-menu>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'

const router = useRouter()
const route = useRoute()

const activeIndex = ref(route.path.replace('/', '') || 'chat')

const handleSelect = (key) => {
  activeIndex.value = key
  router.push({ path: `/${key}` })
}
</script>

<style scoped>
.container {
  display: flex;
  align-items: center;
  padding: 0 1rem;
}

.logo {
  width: 60px;
  height: 60px;
  margin-right: 1rem;
}

.el-menu-demo {
  flex: 1;
}
</style>
