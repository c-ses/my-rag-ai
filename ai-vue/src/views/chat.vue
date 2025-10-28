<script setup lang="ts">
import { ref, onMounted, nextTick } from "vue";
import axios from "@/api/request";
import { ElMessage } from "element-plus";
import MarkdownIt from "markdown-it";
import hljs from "highlight.js";
import "highlight.js/styles/github.css";

// ✅ 初始化 Markdown 渲染器
const md = new MarkdownIt({
  html: true,       // 支持 HTML 标签
  linkify: true,    // 自动识别 URL
  breaks: true,     // 支持换行
  highlight: function (str, lang) {
    if (lang && hljs.getLanguage(lang)) {
      try {
        return `<pre class="hljs"><code>${hljs.highlight(lang, str, true).value}</code></pre>`;
      } catch (__) {}
    }
    return `<pre class="hljs"><code>${md.utils.escapeHtml(str)}</code></pre>`;
  },
});

// ✅ Markdown 渲染函数
function renderMarkdown(text) {
  return md.render(text || "");
}


// --- 聊天相关 ---
const currentChatId = ref<string | null>(null);
const chatList = ref<{ memoryId: string; messages: string; updatedAt: string }[]>([]);
const messages = ref<{ type: "USER" | "AI"; text: string }[]>([]);
const inputMessage = ref("");
const chatContainer = ref<HTMLElement | null>(null);
const models = ref<{ id: number; name: string }[]>([]);
const selectedModel = ref<number | null>(null);

// --- 文件选择相关 ---
const fileDialogVisible = ref(false);
const currentPath = ref("/");
const files = ref<{ name: string; fullPath: string; isDir: boolean }[]>([]);
const selectedPath = ref<string | null>(null);
const selectedFile = ref<string | null>(null); // 最终确认的文件或目录
const loading = ref(false);

// --- 聊天模型 ---
const fetchModels = async () => {
  try {
    const res = await axios.get("/api/config/enabled");
    if (res.code === 200) {
      models.value = res.data;
      if (models.value.length > 0) selectedModel.value = models.value[0].id;
    }
  } catch (err) { console.error("获取模型失败:", err); }
};

// --- 会话列表 ---
const fetchChatList = async () => {
  try {
    const res = await axios.get("/api/chat/list");
    if (res.code === 200) {
      chatList.value = res.data;
      if (chatList.value.length > 0 && !currentChatId.value) selectChat(chatList.value[0].memoryId);
    }
  } catch (err) { console.error("获取会话列表失败:", err); }
};

const createNewChat = async () => {
  try {
    const res = await axios.get("/api/chat/new");
    if (res.code === 200 && res.data) {
      const newMemoryId = res.data;
      chatList.value.unshift({ memoryId: newMemoryId, messages: "", updatedAt: new Date().toISOString() });
      selectChat(newMemoryId);
      ElMessage.success("新建会话成功");
    } else { ElMessage.error("新建会话失败"); }
  } catch (err) { console.error(err); ElMessage.error("新建会话失败，请重试"); }
};

// --- 消息相关 ---
function parseMessages(raw: any[]) {
  return raw.map(item => item.type === "USER"
      ? { type: "USER", text: item.contents?.[0]?.text || "" }
      : { type: "AI", text: item.text || "" }
  );
}

const fetchMessages = async (id: string) => {
  try {
    const res = await axios.get("/api/chat/getId", { params: { messageId: id } });
    if (res.code === 200) {
      let rawMessages = res.data.messages;
      if (typeof rawMessages === "string") rawMessages = JSON.parse(rawMessages);
      messages.value = parseMessages(rawMessages);
    }
  } catch (err) { console.error("获取消息失败:", err); messages.value = []; }
  await nextTick(); scrollToBottom();
};

const selectChat = (chatId: string) => { currentChatId.value = chatId; fetchMessages(chatId); };
const scrollToBottom = () => { if (chatContainer.value) chatContainer.value.scrollTop = chatContainer.value.scrollHeight; };

// --- 文件管理器逻辑 ---
const joinPath = (path: string, name: string) => path === "/" ? `/${name}` : `${path.endsWith("/") ? path : path + "/"}${name}`;

const listFiles = async (customPath?: string) => {
  const path = customPath || currentPath.value;
  loading.value = true;
  try {
    const res = await axios.get("/api/file/dir", { params: { path } });
    if (res.code === 200) {
      const payload = res.data;
      const dirList = (payload.dirList || []).map(d => ({
        ...d,
        fullPath: `${payload.path}/${d.name}`,
        isDir: true
      }));
      const fileList = (payload.fileList || []).map(f => ({
        ...f,
        fullPath: `${payload.path}/${f.name}`,
        isDir: false
      }));
      files.value = [...dirList, ...fileList];
      currentPath.value = payload.path;
    }
  } catch (err) { console.error(err); }
  finally { loading.value = false; }
};

const selectItem = (item: any) => { selectedPath.value = item.fullPath; };
const handleDblClick = (item: any) => { if (item.isDir) listFiles(item.fullPath); };
const goUp = () => {
  if (currentPath.value === "/") return;
  const parts = currentPath.value.split("/").filter(Boolean);
  parts.pop();
  listFiles(parts.length ? `/${parts.join("/")}` : "/");
};
const goRoot = () => listFiles("/");

const confirmFile = () => {
  if (!selectedPath.value) return;
  selectedFile.value = selectedPath.value;
  fileDialogVisible.value = false;
};

// 打开文件选择弹窗
const openFileDialog = () => {
  selectedPath.value = null;
  fileDialogVisible.value = true;
  listFiles(currentPath.value);
};

// --- 发送消息（支持RAG文件） ---
const sendMessage = async () => {
  if (!inputMessage.value || !currentChatId.value) return;
  if (!selectedModel.value) { ElMessage.warning("请选择模型"); return; }

  messages.value.push({ type: "USER", text: inputMessage.value });
  const messageToSend = inputMessage.value;
  inputMessage.value = "";
  await nextTick(); scrollToBottom();

  try {
    const url = `http://localhost:8080/api/chat?llmConfigId=${selectedModel.value}&message=${encodeURIComponent(messageToSend)}&messageId=${currentChatId.value}${selectedFile.value ? `&ragContentPath=${encodeURIComponent(selectedFile.value)}` : ""}`;

    const response = await fetch(url);
    if (!response.body) throw new Error("没有响应流");

    const reader = response.body.getReader();
    const decoder = new TextDecoder("utf-8");
    let aiText = "";
    messages.value.push({ type: "AI", text: "" });
    const aiIndex = messages.value.length - 1;

    while (true) {
      const { value, done } = await reader.read();
      if (done) break;
      aiText += decoder.decode(value, { stream: true });
      messages.value[aiIndex].text = aiText;
      await nextTick(); scrollToBottom();
    }

    await fetchChatList();
  } catch (err) {
    console.error(err);
    messages.value.push({ type: "AI", text: "发送失败，请重试" });
  }
};

onMounted(() => { fetchChatList(); fetchModels(); });

const formatMessage = (msg) => {
  if (!msg) return "新会话"
  return msg.length > 5 ? msg.slice(0, 5) + "..." : msg
}
</script>

<template>
  <div class="chat-wrapper">
    <!-- 左侧会话列表 -->
    <div class="chat-sidebar">
      <div class="sidebar-header">
        <h3>会话列表</h3>
        <el-button size="small" type="primary" @click="createNewChat">＋ 新建</el-button>
      </div>
      <ul>
        <li
            v-for="chat in chatList"
            :key="chat.memoryId"
            :class="{ active: chat.memoryId === currentChatId }"
            @click="selectChat(chat.memoryId)"
        >
          {{ formatMessage(chat.messages) }}
          <span class="time">
    {{ chat.updatedAt ? new Date(chat.updatedAt).toLocaleString() : "" }}
  </span>
        </li>
      </ul>
    </div>

    <!-- 主聊天区 -->
    <div class="chat-main">
      <div class="messages" ref="chatContainer">
        <div
            v-for="(msg, idx) in messages"
            :key="idx"
            :class="['message', msg.type === 'USER' ? 'user' : 'ai']"
        >
          <!-- ✅ 用 v-html 让 Markdown 渲染的 HTML 生效 -->
          <div class="bubble" v-html="renderMarkdown(msg.text)"></div>
        </div>
      </div>

      <div class="input-box">
        <el-select
            v-model="selectedModel"
            placeholder="选择模型"
            size="small"
            class="model-select"
        >
          <el-option
              v-for="model in models"
              :key="model.id"
              :label="model.name"
              :value="model.id"
          />
        </el-select>

        <el-button size="small" @click="openFileDialog">📁 选择文件</el-button>
        <span
            v-if="selectedFile"
            style="max-width: 150px; overflow:hidden; text-overflow:ellipsis; display:inline-block;"
        >{{ selectedFile }}</span
        >

        <input
            v-model="inputMessage"
            @keyup.enter="sendMessage"
            placeholder="输入消息..."
        />
        <button @click="sendMessage">发送</button>
      </div>
    </div>


    <!-- 文件选择弹窗 -->
    <el-dialog v-model="fileDialogVisible" title="选择文件或目录" width="600px">
      <div class="file-manager-dialog">
        <div class="path-bar">
          <input v-model="currentPath" @keyup.enter="listFiles" placeholder="输入路径..." />
          <button @click="listFiles">打开</button>
          <button @click="goRoot">🏠 根目录</button>
          <button @click="goUp">⬆ 上一级</button>
        </div>

        <div v-if="loading" class="loading">加载中...</div>

        <div class="file-list">
          <div
              v-for="(item, idx) in files"
              :key="idx"
              :class="['file-item', item.isDir ? 'folder' : 'file', selectedPath === item.fullPath ? 'selected' : '']"
              @dblclick="item.isDir && handleDblClick(item)"
              @click="selectItem(item)"
          >
            <span class="file-icon">{{ item.isDir ? '📁' : '📄' }}</span>
            <span class="file-name">{{ item.name }}</span>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button @click="fileDialogVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!selectedPath" @click="confirmFile">选择</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
/* 原聊天样式 + 文件管理器样式 */
/*.message.user .bubble { background-color: #2979ff; color: #fff; }*/

.chat-wrapper { display: flex; height: 90vh; font-family: "Segoe UI", Tahoma, Geneva, Verdana, sans-serif; background: #f0f2f5; }
.chat-sidebar { width: 280px; background: #fff; border-right: 1px solid #ddd; padding: 10px; overflow-y: auto; }
.sidebar-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.chat-sidebar h3 { margin: 0; font-size: 16px; color: #333; }
.chat-sidebar ul { list-style: none; padding: 0; }
.chat-sidebar li { padding: 8px 12px; cursor: pointer; border-radius: 8px; margin-bottom: 6px; transition: 0.2s; display: flex; justify-content: space-between; align-items: center; }
.chat-sidebar li.active, .chat-sidebar li:hover { background-color: #e6f0ff; }
.chat-sidebar li .time { font-size: 12px; color: #999; margin-left: 10px; }
.chat-main { flex: 1; display: flex; flex-direction: column; }
.messages { flex: 1; padding: 16px; overflow-y: auto; display: flex; flex-direction: column; gap: 10px; }
.message { display: flex; flex-direction: column; }
.message.user { align-items: flex-end; }
.message.ai { align-items: flex-start; }
.bubble { max-width: 80%; padding: 10px 14px; border-radius: 18px; position: relative; word-wrap: break-word; background-color: #e0e0e0; color: #000; }

.message.user .bubble { background-color: #E0E0E0FF;  }
.message.ai .bubble::after { content: ""; position: absolute; left: -6px; top: 10px; border-width: 6px 6px 6px 0; border-style: solid; border-color: transparent #e0e0e0 transparent transparent; }
.message.user .bubble::after { content: ""; position: absolute; right: -6px; top: 10px; border-width: 6px 0 6px 6px; border-style: solid; border-color: transparent transparent transparent #2979ff; }
.input-box { display: flex; align-items: center; padding: 12px 16px; border-top: 1px solid #ddd; background: #fff; gap: 8px; }
.model-select { width: 140px; }
.input-box input { flex: 1; padding: 10px 14px; border-radius: 20px; border: 1px solid #ccc; outline: none; }
.input-box button { padding: 10px 18px; background-color: #2979ff; color: #fff; border: none; border-radius: 20px; cursor: pointer; transition: 0.2s; }
.input-box button:hover { background-color: #1c5ed6; }

/* 文件管理器样式 */
.file-manager-dialog { max-height: 400px; overflow: hidden; display: flex; flex-direction: column; }
.path-bar { display: flex; gap: 8px; margin-bottom: 10px; }
.path-bar input { flex: 1; padding: 6px 10px; border-radius: 6px; border: 1px solid #ccc; }
.path-bar button { padding: 6px 12px; border-radius: 6px; border: none; background-color: #1976d2; color: white; cursor: pointer; transition: 0.2s; }
.path-bar button:hover { background-color: #165fa8; }
.loading { padding: 10px; text-align: center; color: #666; }
.file-list { flex: 1; overflow-y: auto; display: flex; flex-direction: column; gap: 4px; border: 1px solid #eee; border-radius: 6px; padding: 8px; background: #fafafa; }
.file-item { display: flex; align-items: center; padding: 6px 10px; border-radius: 6px; cursor: pointer; transition: 0.15s; }
.file-item:hover { background-color: #e6f0ff; }
.file-item.selected { background-color: #1976d2; color: #fff; }
.file-item.folder .file-icon { color: #1976d2; font-weight: bold; }
.file-item .file-icon { margin-right: 8px; }
</style>
