<template>
  <div>
    <!-- 顶部：用户信息与核心指标 -->
    <el-card shadow="never">
      <el-skeleton :loading="loading" animated>
        <el-row :gutter="16" justify="space-between">
          <el-col :xl="12" :lg="12" :md="12" :sm="24" :xs="24">
            <div class="flex items-center">
              <el-avatar :src="avatar" :size="70" class="mr-16px">
                <img src="@/assets/imgs/avatar.gif" alt="" />
              </el-avatar>
              <div>
                <div class="text-20px"> {{ t('workplace.welcome') }} {{ username }} </div>
                <div class="mt-10px text-14px text-gray-500">
                  {{ t('职位') }}：{{ t('erp.administrator') }} | {{ t('部门') }}：{{
                    t('erp.headquarters')
                  }}
                </div>
              </div>
            </div>
          </el-col>
          <el-col :xl="12" :lg="12" :md="12" :sm="24" :xs="24">
            <div class="h-70px flex items-center justify-end lt-sm:mt-10px">
              <div class="px-8px text-right">
                <div class="mb-16px text-14px text-gray-400">{{ t('今日销售额') }}</div>
                <CountTo
                  class="text-20px"
                  :prefix="'¥'"
                  :start-val="0"
                  :end-val="totalState.sales"
                  :decimals="2"
                  :duration="2600"
                />
              </div>
              <el-divider direction="vertical" />
              <div class="px-8px text-right">
                <div class="mb-16px text-14px text-gray-400">{{ t('待处理事项') }}</div>
                <CountTo
                  class="text-20px"
                  :start-val="0"
                  :end-val="totalState.audit"
                  :duration="2600"
                />
              </div>
              <el-divider direction="vertical" border-style="dashed" />
              <div class="px-8px text-right">
                <div class="mb-16px text-14px text-gray-400">{{ t('库存告警') }}</div>
                <CountTo
                  class="text-20px text-red-500"
                  :start-val="0"
                  :end-val="totalState.warning"
                  :duration="2600"
                />
              </div>
            </div>
          </el-col>
        </el-row>
      </el-skeleton>
    </el-card>

    <!-- 中部布局 -->
    <el-row class="mt-8px" :gutter="8" justify="space-between">
      <!-- 左侧：核心模块导航 + 数据图表 -->
      <el-col :xl="16" :lg="16" :md="24" :sm="24" :xs="24" class="mb-8px">
        <CesiumMap />
      </el-col>

      <!-- 右侧：快捷操作 + 业务预警 -->
      <el-col :xl="8" :lg="8" :md="24" :sm="24" :xs="24" class="mb-8px">
        <!-- 快捷操作 -->
        <el-card shadow="never">
          <template #header>
            <div class="h-3 flex justify-between">
              <span>{{ t('workplace.shortcutOperation') }}</span>
            </div>
          </template>
          <el-skeleton :loading="loading" animated>
            <el-row>
              <el-col v-for="item in shortcut" :key="`team-${item.name}`" :span="8" class="mb-8px">
                <div
                  class="flex flex-col items-center justify-center cursor-pointer p-2 hover:bg-gray-50 transition-colors rounded"
                  @click="handleShortcutClick(item.url)"
                >
                  <div
                    class="w-10 h-10 rounded-full flex items-center justify-center mb-2"
                    :style="{ backgroundColor: item.bgColor }"
                  >
                    <Icon :icon="item.icon" :size="20" :style="{ color: item.color }" />
                  </div>
                  <span class="text-12px">{{ item.name }}</span>
                </div>
              </el-col>
            </el-row>
          </el-skeleton>
        </el-card>

        <!-- 业务预警/通知 -->
        <el-card shadow="never" class="mt-8px">
          <template #header>
            <div class="h-3 flex justify-between">
              <span>{{ t('系统公告') }}</span>
              <el-link type="primary" :underline="false">{{ t('action.more') }}</el-link>
            </div>
          </template>
          <el-skeleton :loading="loading" animated class="">
            <div v-for="(item, index) in alerts" :key="`dynamics-${index}`">
              <div class="flex items-start py-3">
                <div class="mr-3 mt-1">
                  <Icon :icon="item.icon" :size="20" :class="item.iconClass" />
                </div>
                <div class="flex-1">
                  <div class="text-14px font-medium flex justify-between">
                    <span>{{ item.title }}</span>
                    <el-tag size="small" :type="item.tagType">{{ item.tag }}</el-tag>
                  </div>
                  <div class="mt-1 text-12px text-gray-400">
                    {{ item.desc }}
                  </div>
                  <div class="mt-2 text-12px text-gray-400 flex justify-between">
                    <span>{{ formatTime(item.date, 'MM-dd HH:mm') }}</span>
                    <el-button link type="primary" size="small">{{ t('action.handle') }}</el-button>
                  </div>
                </div>
              </div>
              <el-divider class="!my-0" v-if="index < alerts.length - 1" />
            </div>
          </el-skeleton>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script lang="ts" setup>
import { set } from 'lodash-es'
import { EChartsOption } from 'echarts'
import { formatTime } from '@/utils'
import { useUserStore } from '@/store/modules/user'
import { pieOptions, barOptions } from './echarts-data'
import { useRouter } from 'vue-router'
import { useThirdPartyTokenStore } from '@/store/modules/token'

defineOptions({ name: 'ErpDashboard' })

const { t } = useI18n()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(true)
const avatar = userStore.getUser.avatar
const username = userStore.getUser.nickname

// 声明类型
interface ErpTotal {
  sales: number
  audit: number
  warning: number
}

interface ErpAlert {
  title: string
  desc: string
  tag: string
  tagType: 'success' | 'info' | 'warning' | 'danger'
  icon: string
  iconClass: string
  date: Date
}

interface ErpShortcut {
  name: string
  icon: string
  url: string
  color: string
  bgColor: string
}

// 1. 获取顶部统计数据
let totalState = reactive<ErpTotal>({
  sales: 0,
  audit: 0,
  warning: 0
})

const getCount = async () => {
  // 模拟接口请求
  const data = {
    sales: 24580.5, // 今日销售额
    audit: 12, // 待审批单据
    warning: 5 // 库存/账期预警
  }
  totalState = Object.assign(totalState, data)
}

// 2. 获取业务预警/通知
let alerts = reactive<ErpAlert[]>([])
const getAlerts = async () => {
  const data: ErpAlert[] = [
    {
      title: '库存不足预警',
      desc: '商品 [MacBook Pro M3] 库存低于安全线 (5台)',
      tag: '紧急',
      tagType: 'danger',
      icon: 'ep:warning-filled',
      iconClass: 'text-red-500',
      date: new Date()
    },
    {
      title: '采购合同待审批',
      desc: '供应商 [联想科技] 的 2025 年度采购协议待确认',
      tag: '待办',
      tagType: 'warning',
      icon: 'ep:document',
      iconClass: 'text-orange-500',
      date: new Date()
    },
    {
      title: '应收账款逾期',
      desc: '客户 [某某贸易有限公司] 账单已逾期 3 天',
      tag: '财务',
      tagType: 'danger',
      icon: 'ep:money',
      iconClass: 'text-red-400',
      date: new Date()
    },
    {
      title: '系统升级通知',
      desc: 'ERP 系统将于今晚 02:00 进行例行维护',
      tag: '通知',
      tagType: 'info',
      icon: 'ep:bell-filled',
      iconClass: 'text-blue-500',
      date: new Date()
    }
  ]
  alerts = Object.assign(alerts, data)
}

// 3. 获取快捷入口
let shortcut = reactive<ErpShortcut[]>([])
const getShortcut = async () => {
  const data: ErpShortcut[] = [
    {
      name: '新建订单',
      icon: 'ep:plus',
      url: '/erp/sales/add',
      color: '#409EFF',
      bgColor: '#ecf5ff'
    },
    {
      name: '入库操作',
      icon: 'ep:box',
      url: '/erp/stock/in',
      color: '#67C23A',
      bgColor: '#f0f9eb'
    },
    {
      name: '新建采购',
      icon: 'ep:shopping-cart',
      url: '/erp/purchase/add',
      color: '#E6A23C',
      bgColor: '#fdf6ec'
    },
    {
      name: '财务记账',
      icon: 'ep:notebook',
      url: '/erp/finance/record',
      color: '#F56C6C',
      bgColor: '#fef0f0'
    },
    {
      name: '客户录入',
      icon: 'ep:user',
      url: '/crm/customer/add',
      color: '#b37feb',
      bgColor: '#f9f0ff'
    },
    {
      name: '库存查询',
      icon: 'ep:search',
      url: '/erp/stock/query',
      color: '#13c2c2',
      bgColor: '#e6fffb'
    }
  ]
  shortcut = Object.assign(shortcut, data)
}

const getAllApi = async () => {
  await Promise.all([getCount(), getAlerts(), getShortcut()])
  loading.value = false
}

const handleShortcutClick = (url: string) => {
  router.push(url)
}

getAllApi()
</script>

<style lang="scss" scoped>
/* 可以在这里添加一些微调样式 */
.el-card {
  border: none;
  border-radius: 4px;
}
</style>
