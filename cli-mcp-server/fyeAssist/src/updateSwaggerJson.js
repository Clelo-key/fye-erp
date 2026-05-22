// 1. 引入依赖（node 自带模块，无需安装）
import fs from 'fs'
import path from 'path'
import https from 'https'
import http from 'http'
import { fileURLToPath } from 'url'

const __filename = fileURLToPath(import.meta.url)
const __dirname = path.dirname(__filename)

// 2. 配置项（修改这里即可）
const config = {
  // 后端 Swagger 接口地址（SpringBoot 默认是 /v3/api-docs）
  swaggerUrl: 'http://localhost:48080/v3/api-docs',
  // 本地保存的文件路径和名称
  saveFilePath: path.join(__dirname, 'ApiDoc.json'),
  // 请求超时时间（毫秒）
  timeout: 10000
}

// 3. 核心：请求 Swagger 并保存文件
export function fetchAndSaveSwagger() {
  console.log('🚀 开始请求 Swagger 接口：', config.swaggerUrl)

  // 判断协议（http / https）
  const client = config.swaggerUrl.startsWith('https') ? https : http

  // 发送请求
  const req = client.get(config.swaggerUrl, (res) => {
    // 处理响应数据
    let data = ''
    res.on('data', (chunk) => (data += chunk))

    // 请求完成
    res.on('end', () => {
      try {
        // 校验数据是否为合法 JSON
        const swaggerJson = JSON.parse(data)

        // 写入本地文件（格式化输出，方便阅读）
        fs.writeFileSync(config.saveFilePath, JSON.stringify(swaggerJson, null, 2), 'utf8')

        console.log('✅ Swagger 数据保存成功！')
        console.log('📁 文件路径：', config.saveFilePath)
      } catch (err) {
        console.error('❌ 解析/保存 Swagger 数据失败：', err.message)
      }
    })
  })

  // 处理请求错误
  req.on('error', (err) => {
    console.error('❌ 请求 Swagger 接口失败：', err.message)
  })

  // 设置超时
  req.setTimeout(config.timeout, () => {
    req.destroy()
    console.error('❌ 请求超时，请检查接口地址是否正确')
  })
}

// // 4. 执行函数
// fetchAndSaveSwagger()
