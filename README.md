# AI 私厨

Vue 3 + Spring Boot + LangChain4j 的本地多模态私厨智能体。支持食材图片/清单输入，强制先调用 Tavily 搜索，再由大模型完成营养与难度评分并生成结构化推荐。

## 快速启动

1. 复制 `.env.example` 为 `.env`，填入 `DASHSCOPE_API_KEY` 与 `TAVILY_API_KEY`。
2. 双击 `start-local.ps1`，或在 PowerShell 执行：`powershell -ExecutionPolicy Bypass -File .\start-local.ps1`
3. 打开 http://localhost:5173

后端健康检查：http://localhost:8080/api/health

默认模型为 `qwen-vl-max`（兼容文本与图片）。可用环境变量 `CHEF_MODEL_NAME` 覆盖。图片最大 8 MB。

## 架构

- `frontend/`：Vue 3 + Vite，响应式单页工作台
- `backend/`：Java 17 + Spring Boot + LangChain4j
- `TavilySearchTool`：搜索菜谱与参考图片
- `ChefAgentService`：校验输入、调用带工具的 AI Service、清洗并校验结构化结果

> 图片新鲜度判断仅供参考。气味、触感、保存时长异常时请勿食用。

