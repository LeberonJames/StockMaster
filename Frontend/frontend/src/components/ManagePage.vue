<template>
  <el-menu
    :default-active="current"
    background-color="#23315b"
    text-color="#fff"
    active-text-color="#ffd04b"
    mode="horizontal"
    router
  >
    <el-menu-item index="myStrategy" route="/my_strategy"> 策略管理 </el-menu-item>

    <el-menu-item index="code" route="/code"> 策略回测 </el-menu-item>

    <el-menu-item index="data" route="/data"> 数据管理 </el-menu-item>

    <el-menu-item index="factor" route="/factor"> 因子看板 </el-menu-item>

    <el-menu-item index="forum" route="/forum">讨论区</el-menu-item>

    <el-menu-item index="forumMe" route="/forum/me">我的讨论</el-menu-item>

    <el-menu-item style="float: right" index="register" route="/register"> 注册 </el-menu-item>
  </el-menu>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()

const current = computed(() => route.name)
</script>

<style scoped>
.manage-wrapper {
  width: 100%;
  background-color: #23315b;
}

.manage-menu {
  width: 100%;
  padding-left: 40px;
  border-bottom: none;
}
</style>
