import axios from 'axios'
import { McpServer } from '@modelcontextprotocol/sdk/server/mcp.js'
import { SSEServerTransport } from '@modelcontextprotocol/sdk/server/sse.js'
import { z } from 'zod'
import { CallToolResult } from '@modelcontextprotocol/sdk/types.js'
import http, { IncomingMessage, ServerResponse } from 'http'
import { searchApi } from './swagger.js'
import fs from 'fs'
import path from 'path'
import { fileURLToPath } from 'url'

const __filename = fileURLToPath(import.meta.url)
const __dirname = path.dirname(__filename)


// ==================== 配置 ====================
const CONFIG = {
  port: 3000,
  timeout: 5000,
  swagger: {
    url: 'http://localhost:48080/v3/api-docs',
    file: path.join(__dirname, 'ApiDoc.json')
  }
}


// ==================== 日志 ====================
const log = {
  info: (...args: any[]) => console.log('[INFO]', ...args),
  error: (...args: any[]) => console.error('[ERROR]', ...args)
}


// ==================== 工具函数 ====================
function formatToken(token: string) {
  return token.startsWith('Bearer ') ? token : `Bearer ${token}`
}

function formatAxiosError(e: any) {
  if (e.response) {
    return `请求失败: ${e.response.status} - ${JSON.stringify(e.response.data)}`
  }
  if (e.request) {
    return '请求失败: 无响应（可能超时或网络问题）'
  }
  return `请求异常: ${e.message}`
}


// ==================== 统一 HTTP 请求 ====================
async function httpRequest(
  method: 'get' | 'post' | 'put' | 'patch' | 'delete',
  args: {
    uri: string
    token: string
    params?: any
    data?: any
    headers?: Record<string, string>
  }
): Promise<CallToolResult> {
  try {
    console.log("url:"+args.uri)
    const res = await axios({
      method,
      url: args.uri,
      params: args.params,
      data: args.data,
      timeout: CONFIG.timeout,
      headers: {
        Authorization: formatToken(args.token),
        ...args.headers
      }
    })

    return {
      content: [
        {
          type: 'text',
          text: `${method.toUpperCase()} 请求成功：\n${JSON.stringify(res.data, null, 2)}`
        }
      ]
    }
  } catch (e: any) {
    return {
      content: [
        {
          type: 'text',
          text: formatAxiosError(e)
        }
      ]
    }
  }
}


// ==================== Swagger 拉取 ====================
async function fetchAndSaveSwagger() {
  try {
    log.info('请求 Swagger:', CONFIG.swagger.url)

    const res = await axios.get(CONFIG.swagger.url, {
      timeout: CONFIG.timeout
    })

    fs.writeFileSync(
      CONFIG.swagger.file,
      JSON.stringify(res.data, null, 2),
      'utf8'
    )

    return {
      success: true,
      message: `Swagger 保存成功：${CONFIG.swagger.file}`
    }
  } catch (e: any) {
    return {
      success: false,
      message: `Swagger 获取失败：${e.message}`
    }
  }
}


// ==================== MCP Server ====================
const server = new McpServer({
  name: 'sendRequest',
  version: '3.0.0',
  capabilities: {
    resources: {},
    tools: {},
    prompts: {}
  }
})


// ==================== 资源 ====================
server.resource('status', 'resource://status/server', async (uri) => {
  return {
    contents: [
      {
        uri: uri.href,
        text: 'MCP服务器运行正常',
        mimeType: 'text/plain'
      }
    ]
  }
})


// ==================== 工具 ====================

// echo
server.tool(
  'echo_message',
  '回显消息',
  {
    message: z.string()
  },
  async ({ message }) => ({
    content: [{ type: 'text', text: `你说了：${message}` }]
  })
)


// 查询 API
server.tool(
  'get-api-info',
  '根据关键词搜索 API',
  {
    message: z.string()
  },
  async ({ message }) => {
    console.log("关键词是："+ message)
    const context = await searchApi(message)
    return {
      content: [{ type: 'text', text: JSON.stringify(context) }]
    }
  }
)


// 更新 Swagger
server.tool(
  'fetch-swagger-doc',
  '更新 Swagger 文档',
  {
    swaggerUrl: z.string().optional(),
    timeout: z.number().optional()
  },
  async ({ swaggerUrl, timeout }) => {
    if (swaggerUrl) CONFIG.swagger.url = swaggerUrl
    if (timeout) CONFIG.timeout = timeout

    const result = await fetchAndSaveSwagger()

    return {
      content: [{ type: 'text', text: result.message }]
    }
  }
)


// ==================== HTTP 工具（统一调用） ====================

server.tool(
  'send-get-request',
  'GET请求',
  {
    uri: z.string().url(),
    token: z.string(),
    params: z.record(z.unknown()).optional()
  },
  (args) => httpRequest('get', args)
)

server.tool(
  'send-post-request',
  'POST请求',
  {
    uri: z.string().url(),
    token: z.string(),
    data: z.record(z.unknown())
  },
  (args) => httpRequest('post', args)
)

server.tool(
  'send-put-request',
  'PUT请求',
  {
    uri: z.string().url(),
    token: z.string(),
    data: z.record(z.unknown())
  },
  (args) => httpRequest('put', args)
)

server.tool(
  'send-patch-request',
  'PATCH请求',
  {
    uri: z.string().url(),
    token: z.string(),
    data: z.record(z.unknown())
  },
  (args) => httpRequest('patch', args)
)

server.tool(
  'send-delete-request',
  'DELETE请求',
  {
    uri: z.string().url(),
    token: z.string(),
    params: z.record(z.unknown()).optional()
  },
  (args) => httpRequest('delete', args)
)


// ==================== SSE 服务 ====================
const activeTransports: Map<string, SSEServerTransport> = new Map()

const httpServer = http.createServer(async (req: IncomingMessage, res: ServerResponse) => {
  res.setHeader('Access-Control-Allow-Origin', '*')
  res.setHeader('Access-Control-Allow-Methods', '*')
  res.setHeader('Access-Control-Allow-Headers', '*')

  if (req.method === 'OPTIONS') {
    res.writeHead(204)
    res.end()
    return
  }

  const url = new URL(req.url || '', `http://${req.headers.host}`)

  // SSE连接
  if (req.method === 'GET' && url.pathname === '/sse') {
    const transport = new SSEServerTransport('/message', res)
    activeTransports.set(transport.sessionId, transport)

    res.on('close', () => {
      activeTransports.delete(transport.sessionId)
      log.info('SSE关闭:', transport.sessionId)
    })

    await server.connect(transport)
    return
  }

  // 消息入口
  if (req.method === 'POST' && url.pathname === '/message') {
    const sessionId = url.searchParams.get('sessionId')

    if (!sessionId || !activeTransports.has(sessionId)) {
      res.writeHead(400).end('无效 session')
      return
    }

    await activeTransports.get(sessionId)!.handlePostMessage(req, res)
    return
  }

  res.writeHead(404).end('Not Found')
})


// ==================== 清理机制 ====================
setInterval(() => {
  for (const [id, transport] of activeTransports) {
    if ((transport as any).closed) {
      activeTransports.delete(id)
    }
  }
}, 60000)


// ==================== 启动 ====================
httpServer.listen(CONFIG.port, () => {
  log.info(`服务器启动：http://localhost:${CONFIG.port}`)
  log.info(`SSE：http://localhost:${CONFIG.port}/sse`)
})