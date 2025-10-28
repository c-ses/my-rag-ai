<script setup lang="ts">
import {onMounted, reactive, ref} from 'vue'
import {ElMessage, ElMessageBox} from 'element-plus'
import api from '@/api'

// 对应数据库 llm_config 结构
interface LLMConfig {
  id: number
  name: string          // 模型名称
  baseUrl: string      // 接口地址
  apiKey?: string      // 接口密钥
  model?: string        // 模型标识
  enable: boolean       // 是否启用
  remark?: string       // 备注
}

// 配置列表
const configs = ref<LLMConfig[]>([])

// 弹窗表单
const dialogVisible = ref(false)
const form = reactive<Partial<LLMConfig>>({})
const isEdit = ref(false)

// 打开新增弹窗
const openAddDialog = () => {
  isEdit.value = false
  Object.assign(form, { name: '', baseUrl: '', apiKey: '', model: '', enable: true, remark: '' })
  dialogVisible.value = true
}

// 打开编辑弹窗
const openEditDialog = (item: LLMConfig) => {
  isEdit.value = true
  Object.assign(form, item)
  dialogVisible.value = true
}

// 保存配置
// 保存配置
const saveConfig = async () => {
  // 校验表单
  if (!form.name || !form.baseUrl || !form.apiKey) {
    ElMessage.warning('模型名称、接口地址和密钥不能为空')
    return
  }

  try {
    // 可选：加上 loading 状态（如果你在 UI 里有按钮加载）
    // saving.value = true

    // 调用后端接口（新增或更新）
    const res = await api.aiConfigApi.insertOrUpdateConfig(form)

    // 判断后端返回结果
    if (res.code === 200) {
      ElMessage.success(isEdit.value ? '配置已更新' : '配置已添加')

      // 重新拉取配置列表
      configs.value = await api.aiConfigApi.getConfigList() // 推荐封装一个刷新方法

      // 关闭弹窗
      dialogVisible.value = false
    } else {
      // 如果接口返回错误信息
      ElMessage.error(res.message || '保存失败，请检查参数或接口返回')
    }
  } catch (err) {
    console.error('保存配置错误:', err)
    if (err.response) {
      // 后端返回了错误响应（例如 500、404）
      ElMessage.error(`请求失败：${err.response.status} ${err.response.statusText}`)
    } else if (err.request) {
      // 请求发出但未收到响应（网络问题）
      ElMessage.error('无法连接服务器，请检查网络或后端服务状态')
    } else {
      // 代码错误或其他异常
      ElMessage.error(`系统错误：${err.message}`)
    }
  } finally {
    // 可选：关闭 loading 状态
    // saving.value = false
  }
}


// 删除配置
const deleteConfig = async (id: number) => {
  try {
    await ElMessageBox.confirm('确定删除此配置吗？', '提示', {
      type: 'warning',
      confirmButtonText: '确定',
      cancelButtonText: '取消'
    })

    // 调用后端接口
    const res = await api.aiConfigApi.deleteConfig(id)

    if (res.code === 200) {
      ElMessage.success('删除成功')
      configs.value = await api.aiConfigApi.getConfigList() // ✅ 删除后重新加载配置列表
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  } catch (err) {
    // 用户点击了取消 或者 请求出错
    if (err !== 'cancel') {
      console.error('删除配置失败:', err)
      ElMessage.error('请求失败，请检查接口连接')
    }
  }
}


// 模拟加载已有数据
onMounted(async () => {
  // configs.value = [
  //   { id: 1, name: 'GPT-4', base_url: 'https://api.openai.com/v1', api_key: '****', model: 'gpt-4', enable: true, remark: '默认模型' },
  //   { id: 2, name: 'GLM-4', base_url: 'https://api.zhipu.ai', api_key: '****', model: 'glm-4', enable: true, remark: '' }
  // ]

  configs.value = await api.aiConfigApi.getConfigList();
})
</script>

<template>
  <div>
    <el-button type="primary" @click="openAddDialog">新增配置</el-button>

    <el-table :data="configs" style="width: 100%; margin-top: 1rem">
      <el-table-column prop="name" label="模型名称" min-width="80" />
      <el-table-column prop="model" label="模型标识" min-width="100" />
      <el-table-column prop="baseUrl" label="接口地址" min-width="100" />
      <el-table-column prop="apiKey" label="接口密钥" min-width="100" />
      <el-table-column prop="enable" label="启用" min-width="80">
        <template #default="{ row }">
          <el-tag type="success" v-if="row.enable">启用</el-tag>
          <el-tag type="info" v-else>禁用</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="100" />
      <el-table-column label="操作" min-width="50">
        <template #default="{ row }">
          <el-button type="primary" size="small" @click="openEditDialog(row)">编辑</el-button>
          <el-button type="danger" size="small" @click="deleteConfig(row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 弹窗表单 -->
    <el-dialog
        :title="isEdit ? '编辑配置' : '新增配置'"
        v-model="dialogVisible"
        width="500px"
    >
      <el-form :model="form" label-width="120px">
        <el-form-item label="模型名称">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="模型标识">
          <el-input v-model="form.model" />
        </el-form-item>
        <el-form-item label="接口地址">
          <el-input v-model="form.baseUrl" />
        </el-form-item>
        <el-form-item label="API Key">
          <el-input v-model="form.apiKey" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enable" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input type="textarea" v-model="form.remark" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveConfig">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.el-table .el-button {
  margin-right: 0.5rem;
}
</style>
