# FyeAssist MCP Server

基于 Model Context Protocol (MCP) 的智能 API 助手。通过解析 Swagger 文档，为 AI 提供接口信息，使系统能够快速集成智能客服功能。

## 核心功能

- **API 文档获取** - 自动从后端服务抓取 Swagger 文档并保存至本地
- **智能接口搜索** - 支持中文分词搜索，可通过关键词快速定位 API 接口
- **完整请求工具** - 提供 GET/POST/PUT/PATCH/DELETE 五种 HTTP 请求工具
- **SSE 通信** - 基于 Server-Sent Events 与 MCP 客户端保持实时通信

## 快速开始

```bash
# 安装依赖
pnpm install

# 编译 TypeScript
pnpm build

# 启动服务
pnpm start
```

## 提供的工具

| 工具名称 | 功能说明 |
|---------|---------|
| `getApiInfo` | 根据关键词在 Swagger 文档中搜索 API 接口 |
| `fetch-swagger-doc` | 从后端服务获取并更新 Swagger 文档 |
| `send-get-request` | 发送 HTTP GET 请求 |
| `send-post-request` | 发送 HTTP POST 请求 |
| `send-put-request` | 发送 HTTP PUT 请求 |
| `send-patch-request` | 发送 HTTP PATCH 请求 |
| `send-delete-request` | 发送 HTTP DELETE 请求 |