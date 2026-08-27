# AI 私厨

Vue 3 + Spring Boot + LangChain4j + Python RAG 的本地多模态私厨智能体。私有食品知识优先从持久化 ChromaDB 检索，菜谱与实时信息由 Tavily 补充，最终回答仍由统一的 `ChefAgentService` 生成。

## 快速启动

1. 复制 `.env.example` 为 `.env`，填入 `DASHSCOPE_API_KEY` 与 `TAVILY_API_KEY`。
2. 首次初始化 Python RAG：

   ```powershell
   cd "H:\AI开发\ai-private-chef\rag"
   python -m venv .venv
   .\.venv\Scripts\Activate.ps1
   python -m pip install -r requirements.txt
   ```

3. 按下面顺序分别启动服务。

## 完整启动顺序

Terminal 1 — Python RAG API（Spring Boot 依赖此端口获取知识）：

```powershell
cd "H:\AI开发\ai-private-chef\rag"
.\.venv\Scripts\Activate.ps1
uvicorn rag_api:app --host 127.0.0.1 --port 8001 --reload
```

Terminal 2 — 知识库管理页：

```powershell
cd "H:\AI开发\ai-private-chef\rag"
.\.venv\Scripts\Activate.ps1
streamlit run app_file_upload.py --server.port 8501
```

可选 Terminal 3 — RAG 独立问答测试页：

```powershell
cd "H:\AI开发\ai-private-chef\rag"
.\.venv\Scripts\Activate.ps1
streamlit run app_qa.py --server.port 8502
```

Terminal 4 — Spring Boot：

```powershell
cd "H:\AI开发\ai-private-chef\backend"
mvn spring-boot:run
```

Terminal 5 — Vue 3：

```powershell
cd "H:\AI开发\ai-private-chef\frontend"
npm install
npm run dev
```

访问 AI 私厨：http://localhost:5173；知识管理：http://localhost:8501；RAG API 文档：http://127.0.0.1:8001/docs。

后端健康检查：http://localhost:8081/api/health

默认模型为 `qwen3.8-flash`（兼容文本与图片），关闭思考模式以满足交互延迟。可用环境变量 `CHEF_MODEL_NAME`、`CHEF_MODEL_TIMEOUT_SECONDS` 覆盖。对外图片限制为 5 MB。

## 架构

- `frontend/`：Vue 3 + Vite，响应式单页工作台
- `backend/`：Java 17 + Spring Boot + LangChain4j，`RagClient` 故障时自动降级
- `rag/`：FastAPI + Streamlit + LangChain + ChromaDB，向量和会话重启后保留
- `TavilySearchTool`：搜索菜谱与参考图片
- `ChefAgentService`：校验输入、合并 RAG/单次 Tavily 证据、生成并校验结构化结果

调用链：`知识文件 → knowledge_base.py → Embedding → ChromaDB → rag.py → rag_api.py → RagClient → ChefAgentService`。

## RAG 配置与验证

RAG 默认复用项目根目录 `.env` 的 `DASHSCOPE_API_KEY`，不要提交真实密钥。可用 `RAG_EMBEDDING_MODEL`、`RAG_TOP_K`、`RAG_RELEVANCE_THRESHOLD` 调整检索。DashScope 每批最多处理 10 段文本，系统已通过 `RAG_EMBEDDING_BATCH_SIZE=10` 自动分批；不要把它设置为更大值。上传和查询必须使用同一 Embedding 配置；切换模型前应清空并重建 `rag/chroma_db`。

```powershell
cd "H:\AI开发\ai-private-chef\rag"
.\.venv\Scripts\python.exe -m pytest -q
curl.exe http://127.0.0.1:8001/health
curl.exe -X POST http://127.0.0.1:8001/retrieve -H "Content-Type: application/json" -d '{"query":"鸡胸肉如何安全保存？","top_k":5}'
```

如果 Python RAG 没启动、ChromaDB 为空或 Embedding API 异常，`RagClient` 会返回空知识证据，Spring Boot 继续使用 Tavily/模型完成请求。Tavily 失败时现有 `SEARCH_UNAVAILABLE` 机制继续生效。

> 图片新鲜度判断仅供参考。气味、触感、保存时长异常时请勿食用。

## 接入云膳外卖

云膳通过内部请求调用本服务，客户端不应直接访问 8081。两端必须配置同一个 `CLOUD_MEAL_AI_SERVICE_TOKEN`，生产环境还应通过防火墙限制 8081 仅内网可达。

内部请求头：

- `X-Cloud-User-Id`：云膳已认证用户 ID；
- `X-Service-Token`：服务间共享令牌。

会话和对话轮次都保存 `user_id`，所有读取、清空和删除都按 `user_id + conversationId` 校验。升级前没有 `user_id` 的旧 H2 会话不会暴露给任何云膳用户，也不会被自动错误归属。

云膳侧统一公开 `/api/user/ai/**`，AI 服务只生成菜谱和结构化识别结果。实际菜品推荐、价格、库存、购物车与订单仍由云膳 MySQL 和原交易服务控制。
