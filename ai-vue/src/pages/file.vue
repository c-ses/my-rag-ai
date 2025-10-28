<template>
  <div class="file-manager">
    <h2 class="title">📁 文件管理系统</h2>

    <!-- 路径输入栏 -->
    <div class="path-bar">
      <input
          v-model="currentPath"
          placeholder="请输入路径，例如 / 或 subdir/"
          @keyup.enter="listFiles()"
      />
      <button @click="listFiles()">📂 打开</button>
      <button @click="openNewDirDialog()">📂 新建文件夹</button>
      <button @click="goRoot()">🏠 根目录</button>
      <button @click="goUp()">⬆ 上一级</button>
    </div>

    <!-- 上传文件 -->
    <div class="upload-bar">
      <input type="file" ref="fileInput" multiple @change="handleUpload" />
    </div>

    <!-- 提示 / loading -->
    <div v-if="loading" class="loading">加载中...</div>

    <!-- 文件和目录展示 -->
    <div class="file-list">
      <div
          v-for="(item, index) in files"
          :key="index"
          class="file-item"
          :class="{ folder: item.isDir, file: !item.isDir }"
      >
        <div
            class="file-info"
            @dblclick="handleDblClick(item)"
            @click="selectItem(item)"
        >
          <span v-if="item.isDir">📁 {{ item.name }}</span>
          <span v-else>📄 {{ item.name }}</span>
        </div>

        <div class="file-actions">
          <button @click.stop="downloadFile(item)" v-if="!item.isDir">⬇ 下载</button>
          <button @click.stop="deleteFile(item)" style="width: 60px">🗑 删除</button>
        </div>
      </div>

      <div v-if="files.length === 0 && !loading" class="empty">空目录</div>
    </div>

    <!-- 新建文件夹弹窗 -->
    <el-dialog
        title="新建文件夹"
        v-model="newDirDialogVisible"
        width="400px"
    >
      <div class="new-dir-dialog">
        <el-input v-model="newDirName" placeholder="请输入文件夹名称"></el-input>
      </div>
      <template #footer>
        <el-button @click="newDirDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmNewDir" :disabled="!newDirName">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import axios from "@/api/request.js";
import {ElMessage} from "element-plus";

// 当前路径
const currentPath = ref("/");
// 文件列表
const files = ref([]);
// 加载状态
const loading = ref(false);
// 选中项
const selected = ref(null);

// 拼路径
const joinPath = (path, name) => {
  if (!path || path === "/") return `/${name}`;
  return path.endsWith("/") ? `${path}${name}` : `${path}/${name}`;
};

// === 获取文件与目录列表 ===
const listFiles = async (customPath) => {
  const path =
      typeof customPath === "object" ? currentPath.value : customPath || currentPath.value;

  loading.value = true;
  try {
    const res = await axios.get("/api/file/dir", { params: { path } });
    const result = res || {};
    if (result.code !== 200) {
      alert("❌ 目录加载失败：" + (result.message || "未知错误"));
      return;
    }

    const payload = result.data || {};
    const dirList = payload.dirList || [];
    const fileList = payload.fileList || [];
    const serverPath = payload.path ?? path;

    // 处理目录
    const dirs = dirList.map((d) => ({
      name: d.name,
      path: d.path ?? serverPath,
      fullPath: joinPath(d.path ?? serverPath, d.name),
      isDir: true,
      url: null,
    }));

    // 处理文件
    const fls = fileList.map((f) => {
      const full = joinPath(f.path ?? serverPath, f.name);
      return {
        name: f.name,
        path: f.path ?? serverPath,
        fullPath: full,
        isDir: false,
        url: `/api/file/download?path=${encodeURIComponent(full)}`,
      };
    });

    files.value = [...dirs, ...fls];
    currentPath.value = serverPath;
    selected.value = null;
  } catch (err) {
    console.error("listFiles error:", err);
    alert("❌ 请求目录失败");
  } finally {
    loading.value = false;
  }
};

// 新建文件夹弹窗控制
const newDirDialogVisible = ref(false);
const newDirName = ref("");

// 打开弹窗
const openNewDirDialog = () => {
  newDirName.value = "";
  newDirDialogVisible.value = true;
};

// 确认新建文件夹
const confirmNewDir = async () => {
  if (!newDirName.value) return;

  try {
    const fullPath = currentPath.value === "/"
        ? `/${newDirName.value}`
        : `${currentPath.value}/${newDirName.value}`;

    const res = await axios.post("/api/file/newDir", null, {
      params: { path: fullPath },
    });

    if (res.code === 200) {
      ElMessage.success("✅ 文件夹创建成功");
      newDirDialogVisible.value = false;
      await listFiles(currentPath.value); // 刷新列表
    } else {
      ElMessage.error("❌ 创建失败：" + (res.message || ""));
    }
  } catch (err) {
    console.error(err);
    ElMessage.error("❌ 创建失败");
  }
};

// === ✅ 上传文件（支持多文件） ===
const handleUpload = async (e) => {
  const fileList = e.target.files;
  if (!fileList || fileList.length === 0) return;

  const form = new FormData();
  for (const file of fileList) {
    form.append("file", file); // 注意后端接收 MultipartFile[]
  }
  form.append("path", currentPath.value);

  try {
    const res = await axios.post("/api/file/upload", form, {
      headers: { "Content-Type": "multipart/form-data" },
    });

    if (res.code === 200) {
      ElMessage.success("✅ 上传成功");
      await listFiles(currentPath.value);
    } else {
      alert("❌ 上传失败");
    }
  } catch (err) {
    console.error("upload error:", err);
    ElMessage.error("❌ 上传出错");
  } finally {
    e.target.value = "";
  }
};

// === 下载文件 ===
const downloadFile = (item) => {
  if (!item.url) return alert("❌ 无法下载");
  window.open(item.url, "_blank");
};

// === 删除文件 ===
const deleteFile = async (item) => {
  if (!confirm(`确定删除 "${item.name}" 吗？`)) return;
  try {
    const res = await axios.delete("/api/file", {
      params: { path: item.fullPath },
    });
    if (res.code === 200) {
      ElMessage.success("✅ 删除成功");
      await listFiles(currentPath.value);
    } else {
      ElMessage.error("❌ 删除失败");
    }
  } catch (err) {
    console.error("delete error:", err);
    alert("❌ 删除请求失败");
  }
};

// === 双击进入目录 ===
const handleDblClick = (item) => {
  if (!item.isDir) return;
  currentPath.value = item.fullPath;
  listFiles(currentPath.value);
};

// === 单击选中 ===
const selectItem = (item) => {
  selected.value = item;
};

// === 返回上级目录 ===
const goUp = () => {
  if (currentPath.value === "/") return;
  const parts = currentPath.value.split("/").filter(Boolean);
  parts.pop();
  currentPath.value = parts.length ? `/${parts.join("/")}` : "/";
  listFiles(currentPath.value);
};

// === 返回根目录 ===
const goRoot = () => {
  currentPath.value = "/";
  listFiles("/");
};

// 初始化加载
onMounted(() => {
  listFiles("/");
});
</script>

<style scoped>
/* === 原样不动 === */
.file-manager {
  max-width: 960px;
  margin: 30px auto;
  padding: 18px;
  border-radius: 10px;
  background: #fafafa;
  box-shadow: 0 6px 18px rgba(0, 0, 0, 0.04);
  font-family: "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
}

.title {
  text-align: center;
  margin-bottom: 12px;
  font-size: 18px;
  font-weight: 600;
}

.path-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}

.path-bar input {
  flex: 1;
  padding: 8px 10px;
  border-radius: 6px;
  border: 1px solid #e6e6e6;
}

button {
  cursor: pointer;
  border: none;
  padding: 7px 12px;
  border-radius: 6px;
  background: #1976d2;
  color: #fff;
  transition: 0.15s;
}

button:hover {
  background: #165fa8;
}

.upload-bar {
  margin-bottom: 12px;
}

.loading {
  color: #666;
  margin-bottom: 12px;
}

.file-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.file-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  border-radius: 8px;
  background: #fff;
  border: 1px solid #f0f0f0;
  transition: background 0.15s;
}

.file-item:hover {
  background: #f6fbff;
}

.file-item.folder .file-info {
  width: 100%;
  color: #1976d2;
  font-weight: 600;
}

.file-item.file .file-info {
  color: #333;
}

.file-actions button {
  background: #e53935;
  margin-left: 6px;
  padding: 6px 10px;
  border-radius: 6px;
}

.file-actions button:hover {
  background: #c62828;
}

.empty {
  color: #999;
  text-align: center;
  padding: 20px;
}
</style>
