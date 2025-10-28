<script setup >
import navigation from '@/navigation/index.vue'
</script>

<template>
  <div class="common-layout">
    <el-container>
      <el-header>
        <navigation/>
      </el-header>
      <el-main>
        <router-view/>
      </el-main>
    </el-container>
  </div>
</template>
