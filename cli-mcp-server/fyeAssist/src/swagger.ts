import fs from 'fs'
import path from 'path'
import { chain } from 'stream-chain'
import StreamJson from 'stream-json'
import Pick from 'stream-json/filters/Pick.js'
import { Jieba } from '@node-rs/jieba'
import { dict } from '@node-rs/jieba/dict.js'
const jieba = Jieba.withDict(dict)
const parser = StreamJson.parser
const filePath = 'E:\\AbandDoc\\Test\\fyeAssist\\src\\ApiDoc.json'
import StreamObject from 'stream-json/streamers/StreamObject.js'

// 1. 增加一个简单的内存缓存，避免每次搜索都读两次文件
let cachedSchemas: Record<string, any> | null = null

const loadSchemas = async () => {
  if (cachedSchemas) return cachedSchemas
  const schemas: Record<string, any> = {}
  const schemaPipeline = chain([
    fs.createReadStream(filePath),
    parser(),
    new Pick({ filter: 'components.schemas' }),
    new StreamObject()
  ])

  // 使用更简洁的方式消耗流
  schemaPipeline.on('data', (data) => {
    schemas[data.key] = data.value
  })

  // 等待流结束
  await new Promise((resolve, reject) => {
    schemaPipeline.on('end', resolve)
    schemaPipeline.on('error', reject)
    schemaPipeline.resume() // 确保流动
  })

  cachedSchemas = schemas
  return schemas
}

// 提取辅助函数：处理具体的 Schema 引用
function resolveRequestBody(body: any, schemas: any) {
  if (!body?.content) return body

  // 遍历可能的 Content-Type (json, form-data 等)
  for (const contentType of Object.keys(body.content)) {
    const schemaWrapper = body.content[contentType].schema
    if (schemaWrapper?.['$ref']) {
      const refName = schemaWrapper['$ref'].split('/').pop()
      body.content[contentType].schema = schemas[refName] || '未找到定义'
      //   body.content[contentType].refName = refName
    }
  }
  return body
}

export async function searchApi(searchStr: string) {
  const keywords = jieba.cut(searchStr, true).filter((k) => k.trim() !== '')
  if (keywords.length === 0) return []

  const allSchemas = await loadSchemas()
  const results: any[] = []

  const apiPipeline = chain([
    fs.createReadStream(filePath),
    parser(),
    new Pick({ filter: 'paths' }),
    new StreamObject(),
    (data: any) => {
      const pathName = data.key
      const methods = data.value
      if (!methods) return data

      Object.entries(methods).forEach(([method, detail]: [string, any]) => {
        const summary = detail.summary || ''
        if (summary.includes('精简')) return
        const description = detail.description || ''

        // 优化：同时搜索 URL、总结和描述
        const searchTarget = `${pathName} ${summary} ${description}`
        const isMatch = keywords.some((word) => searchTarget.includes(word))
        if (isMatch) {
          // 提取 RequestBody
          let requestBody = resolveRequestBody(detail.requestBody, allSchemas) || null

          results.push({
            url: pathName,
            method: method.toUpperCase(),
            summary,
            requestBody,
            parameters: detail.parameters || []
          })
        }
      })
      return data
    }
  ])

  // 这里的关键：让流跑起来
  apiPipeline.resume()

  try {
    // 使用 stream 模块的 finished 确认完成
    await new Promise((resolve, reject) => {
      apiPipeline.on('end', resolve)
      apiPipeline.on('error', reject)
    })
    return results
  } catch (err) {
    throw err
  }
}
